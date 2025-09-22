#!/usr/bin/python3

import gzip as gz
import sys
import os
import re
import glob
import gc
from multiprocessing import Pool as ThreadPool
from multiprocessing import Value


#Final M,T,D,A,C,Y,E,F,H,K,L,N,I,P,Q,S,G,V,W,R:1.000000,factors=2
final_matcher = re.compile(r"Final .*?:([0-9]+\.[0-9]+),factors=([0-9]+)")
#A,C,Y,D,E,F,G,H,I,K,L,M,N,P,Q,S,T,V,W,R:34.000000,factors=10
mut_matcher = re.compile(r".*?:([0-9]+\.[0-9]+),factors=([0-9]+)")
#GCF_000064305.2_ASM6430v2_protein_Insertp_MinFactor_0.txt
# (name)(mutation[k])(fitness)(seed)
fname_matcher = re.compile(r"(.*)_(.*)_(.*)_(.*).txt")
# #EA fitness=class ea.fitness.MaxMinDiffFitness,mutation=class ea.mutation.InsertionMutation,k=1,max_iter=50000
# (fitness)(mutation)(k)(max iters)
ea_begin_line_matcher = re.compile(r"#EA fitness=(.+?),mutation=(.+?),k=(.+?),max_iter=(.+?)$")
# Total 50000 steps, 3929336055ns
# (steps)(time ns)
total_line_matcher = re.compile(r"Total ([0-9]+) steps, ([0-9]+)ns")

def parse_ea_data(f, flname):
	# the over time factors and fitness for each part of the file
	fitness_over_time_per_part = {}
	factors_over_time_per_part = {}
	
	_max_iters = 0
	gc_counter = 0
	
	part_number_map = {}
	
	part_name = None
	in_run = False
	ea_max_iters = None
	fitness_over_time_xs = []
	fitness_over_time_ys = []
	factors_over_time_xs = []
	factors_over_time_ys = []
	current_iter_number = 0
	prev_fitness = None
	prev_factors = None
	for line in f:
		if gc_counter % 100_000 == 0:
			gc.collect()
		gc_counter += 1
		if line.startswith("Final"):
			if not in_run:
				raise Exception("Malformed file {}".format(flname))
			in_run = False
			
			matches = final_matcher.match(line)
			fitness = matches.group(1)
			factors = matches.group(2)
			if part_name is None:
				raise Exception("Part name is none")
			
			# don't include the final values, the line in the file indicates that it was the last order which was an improvement
			# but the line itself isn't an improvement, it happened before this
		elif line.startswith("#Part: "):
			# storing this as a string is intensive for copying later, replace with a number
			part_name = line[len("#Part: "):]
			if part_name in part_number_map:
				part_name = part_number_map[part_name]
			else:
				_new_name = len(part_number_map) + 1
				part_number_map[part_name] = _new_name
				part_name = _new_name
		elif line.startswith("*"):
			# repeat last value
			#fitness_over_time += [prev_fitness] * int(line[1:])
			#factors_over_time += [prev_factors] * int(line[1:])
			current_iter_number += int(line[1:])
		elif line.startswith("#*"):
			# these are the final times we did not improve the very last improvement. We can safely ignore these here
			# since the padding to match the total expected ea iters happens later
			# but these are actual times we tried to improve, not like the case where we stop early and have less data which needs to be padded
			
			# pad the remaining iters so that the over time is consistant
			
			missing_iters = int(line[2:])
			current_iter_number += missing_iters
			fitness_over_time_ys.append(prev_fitness)
			fitness_over_time_xs.append(ea_max_iters)
			factors_over_time_ys.append(prev_factors)
			factors_over_time_xs.append(ea_max_iters)
			#print("Final padded {} iters for {}, {}".format(missing_iters, flname, part_name))
			
			continue
		elif line.startswith("#EA"):
			if in_run:
				raise Exception("Malformed file {}".format(flname))
			in_run = True
			ea_line_matches = ea_begin_line_matcher.match(line)
			ea_max_iters = int(ea_line_matches.group(4))
			_max_iters = ea_max_iters
		elif line.startswith("#Note: "):
			continue
		elif line.startswith("#Sparse"):
			continue
		elif line.startswith("#"):
			print("Skipped line {}".format(line))
		elif line.startswith("Total"):
			total_line_matches = total_line_matcher.match(line)
			total_iters = int(total_line_matches.group(1))
			
			if ea_max_iters is None:
				raise Exception("Missing max iters in {}".format(flname))
			if total_iters > ea_max_iters:
				raise Exception("Malformed iters in {}, {} > {}".format(flname, total_iters, ea_max_iters))
			if total_iters != current_iter_number:
				# TODO: there is a mismatch in this in the data
				#print("Iter number mismatch {} / {}, file {}, part {}".format(current_iter_number, total_iters, flname, list(part_number_map.keys())[part_name - 1]))
				pass
			if current_iter_number < ea_max_iters:
				# pad the remaining iters so that the over time is consistant
				
				missing_iters = ea_max_iters - current_iter_number
				fitness_over_time_ys.append(prev_fitness)
				fitness_over_time_xs.append(ea_max_iters)
				factors_over_time_ys.append(prev_factors)
				factors_over_time_xs.append(ea_max_iters)
				#print("Padded {} iters for {}, {}".format(missing_iters, flname, part_name))
			
			# out to fitness_over_time_per_part here
			factors_over_time_per_part[part_name] = {"xs": factors_over_time_xs, "ys": factors_over_time_ys}
			fitness_over_time_per_part[part_name] = {"xs": fitness_over_time_xs, "ys": fitness_over_time_ys}
			
			fitness_over_time_xs = []
			fitness_over_time_ys = []
			factors_over_time_xs = []
			factors_over_time_ys = []
			prev_fitness = None
			prev_factors = None
			
			ea_max_iters = None
			part_name = None
			current_iter_number = 0
		else:
			# this is a line matching the format:
			# M,T,D,A,C,Y,E,F,H,K,L,N,I,P,Q,S,G,V,W,R:1.000000,factors=2
			matches = mut_matcher.match(line)
			fitness = float(matches.group(1))
			factors = int(matches.group(2))
			prev_fitness = fitness
			prev_factors = factors
			
			fitness_over_time_ys.append(fitness)
			factors_over_time_ys.append(factors)
			fitness_over_time_xs.append(current_iter_number)
			factors_over_time_xs.append(current_iter_number)
			
			current_iter_number += 1
	if in_run:
		raise Exception("File ended early")
	
	gc.collect()
	return factors_over_time_per_part, fitness_over_time_per_part, _max_iters


def parse_faa(_faa):
	proteins = {}
	collecting = []
	in_protein = False
	protein_name = None
	for line in _faa:
		if line.startswith(">"):
			if in_protein:
				proteins[protein_name] = collecting
				collecting = []
			in_protein = True
			protein_name = line[1:]
		else:
			collecting.append(line)
	if in_protein:
		proteins[protein_name] = collecting
	
	return proteins


def check(ds):
	eafpath, faa_files = ds
	
	base = os.path.basename(eafpath)
	matches = fname_matcher.match(base)
	searching_faa = matches.group(1)
	faa_found = None
	for faa_fpath in faa_files:
		faa_base = os.path.basename(faa_fpath)
		if faa_base.startswith(searching_faa):
			faa_found = faa_fpath
			break
	if faa_found is None:
		print("Missing faa file for ea file {}".format(searching_faa))
		return
	
	gzf = None
	f = None
	try:
		f = open(eafpath, "rb")
		gzf = gz.open(f, "rt")
	except Exception as e:
		print("Failed to open gz for ea file {}".format(base))
		#raise e
		return
	
	try:
		factors_over_time_per_part, fitness_over_time_per_part, _max_iters = parse_ea_data(gzf, base)
		num_parts = len(factors_over_time_per_part)
	except (OSError, ValueError, Exception):
		print("Failed to read gz for ea file {}".format(base))
		return
	
	faa_data = None
	with open(faa_found, "rt") as faaf:
		faa_data = parse_faa(faaf)
	
	if len(faa_data) != num_parts:
		faa_base = os.path.basename(faa_found)
		print("Mismatched number of proteins for faa {} ({}) and ea {} ({})".format(faa_base, len(faa_data), base, num_parts))
	else:
		print("OK {}\t{}".format(base, number.value))
	number.value += 1
	
	gzf.close()
	f.close()


def init_process(i):
	global number
	number = i


if __name__ == "__main__":
	if len(sys.argv) < 3:
		raise Exception("Missing args, [90 genomes] [faa files]")
	
	ea_files = glob.glob(os.path.join(sys.argv[1], "*.txt.gz"))
	faa_files = glob.glob(os.path.join(sys.argv[2], "*.faa"))
	
	if len(ea_files) == 0 or len(faa_files) == 0:
		raise Exception("Missing input")
	
	threadCount = 12
	shared_number = Value('i', 0) 
	pool = ThreadPool(threadCount, initializer=init_process, initargs=(shared_number,))
	results = pool.map(check, zip(ea_files, [faa_files] * len(ea_files)))
	pool.close()
