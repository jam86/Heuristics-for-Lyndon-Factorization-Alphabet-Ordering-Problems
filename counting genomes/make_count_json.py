#!/usr/bin/python3

import glob
import sys
import os
import gzip
import json
import numpy as np
import re

fname_matcher = re.compile(r".*\/(.*)___\.txt\.gz")


def make_stats(in_data):
	out_data = {}
	
	for k, vs in in_data.items():
		out_data[k] = {}
		
		out_data[k]["min"] = min(vs)
		out_data[k]["max"] = max(vs)
		out_data[k]["mean"] = np.mean(vs)
		out_data[k]["std"] = np.std(vs)
		
	return out_data


if __name__ == "__main__":
	if len(sys.argv) < 3:
		raise Exception("Missing args")

	base_in_path = sys.argv[1]

	files = glob.glob(os.path.join(base_in_path, "*.gz"))
	char_counts_per_file = {}
	lens_per_file = {}
	all_counts = []
	all_lens = []
	for fname in files:
		with open(fname, "rb") as f:
			with gzip.open(f, "rt") as gz:
				for line in gz:
					index = line.rfind(":")
					part = line[:index]
					data = line[index+1:]
					data = data.split(",len=")
					
					fname_name = fname_matcher.match(fname).group(1)
					
					if fname_name not in char_counts_per_file.keys():
						char_counts_per_file[fname_name] = []
						lens_per_file[fname_name] = []
					
					char_counts_per_file[fname_name].append(int(data[0]))
					all_counts.append(int(data[0]))
					lens_per_file[fname_name].append(int(data[1]))
					all_lens.append(int(data[1]))

	with open(os.path.join(sys.argv[2], "char_counts.json"), "wt") as f:
		json.dump(make_stats(char_counts_per_file), f)
	
	with open(os.path.join(sys.argv[2], "lens.json"), "wt") as f:
		json.dump(make_stats(lens_per_file), f)
	
	with open(os.path.join(sys.argv[2], "all_counts.json"), "wt") as f:
		json.dump(make_stats({"all": all_counts}), f)
	
	with open(os.path.join(sys.argv[2], "all_lens.json"), "wt") as f:
		json.dump(make_stats({"all": all_lens}), f)
