#!/usr/bin/python3

import glob
import gzip
import json
import os
import re

import matplotlib.pyplot as plt

fname_matcher = re.compile(r"(GCF.*_protein)(.*)")


def plot_filled_region(_upper_bound, _lower_bound, _upper_bound_2, _lower_bound_2, plot_line_vals, label_bounds, label_bound_2, label_line):
	upper_bound = _upper_bound
	lower_bound = _lower_bound
	
	"""for i in range(len(plot_line_vals)):
		upper_bound.append(_upper_bound[i] if _upper_bound[i] <= plot_line_vals[-1] * 100 else plot_line_vals[i])
		lower_bound.append(_lower_bound[i] if _lower_bound[i] >= -plot_line_vals[-1] * 100 else plot_line_vals[i])"""
	
	plt.plot(range(len(plot_line_vals)), plot_line_vals, lw=2,
			label=label_line, color='green')
	plt.fill_between(range(len(plot_line_vals)), lower_bound, upper_bound, facecolor='lime', alpha=0.5,
			label=label_bounds) #label="__nolabel__")
	plt.fill_between(range(len(plot_line_vals)), _lower_bound_2, _upper_bound_2, facecolor='darkgreen', alpha=0.5,
			label=label_bound_2) #label="__nolabel__")

	"""
	plt.fill_between(range(len(plot_line_vals)), upper_bound, plot_line_vals,
					where=np.array(plot_line_vals) > np.array(upper_bound),
					facecolor='green',
					alpha=0.5)"""


def plot(fname, upper, lower, upper_2, lower_2, data, l1, l2, l3, out_path, subdir, y_label):
	out_dir = os.path.join(out_path, subdir)
	try:
		os.mkdir(out_dir)
	except IOError:
		pass

	plt.clf()
	plt.figure(figsize=(8, 6), dpi=300)
	
	plot_filled_region(upper, lower, upper_2, lower_2, data, l1, l3, l2)

	matches = fname_matcher.match(fname)
	fname_name = matches.group(1)
	experiment_part = matches.group(2)
	mutation = None
	if experiment_part.startswith("Swap1"):
		mutation = "Swap"
	elif experiment_part.startswith("Insert1"):
		mutation = "Insert"
	elif experiment_part.startswith("ModDuvals1"):
		mutation = "LF-inspired"
	elif experiment_part.startswith("Swap3"):
		mutation = "Swap (3)"
	elif experiment_part.startswith("Insert3"):
		mutation = "Insert (3)"
	elif experiment_part.startswith("ModDuvals3"):
		mutation = "LF-inspired (3)"
	elif experiment_part.startswith("Swapp"):
		mutation = "Swap Poisson"
	elif experiment_part.startswith("Insertp"):
		mutation = "Insert Poisson"
	elif experiment_part.startswith("ModDuvalsp"):
		mutation = "LF-inspired Poisson"
	else:
		raise Exception(experiment_part)
	fitness = None
	if "Stdev" in experiment_part:
		fitness = "Stdev of lengths"
	elif "MaxMin" in experiment_part:
		fitness = "Max min length difference"
	elif "MinFactor" in experiment_part:
		fitness = "Min number of factors"
	else:
		raise Exception(experiment_part)

	plt.title("{}\n{}, {}".format(fname_name, mutation, fitness), fontsize=20)
	plt.xlabel("Function evaluations", fontsize=20)
	plt.ylabel(y_label, fontsize=20)
	
	plt.legend()
	ax = plt.gca()
	ax.ticklabel_format(axis="x", style="plain")

	plt.tight_layout()
	
	plt.savefig(os.path.join(out_dir, "{}.png".format(fname)), dpi=300)
	plt.close()


def expand(data, expected_iters):
	prev_x = data["xs"][0]
	prev_y = data["ys"][0]
	xs = [prev_x]
	ys = [prev_y]

	for x, y in list(zip(data["xs"], data["ys"]))[1:]:
		x_range = range(prev_x + 1, x + 1)
		xs.extend(x_range)
		
		ys.extend([prev_y for _ in list(x_range)[:-1]])
		ys.append(y)
		
		prev_x = x
		prev_y = y

	if prev_x < expected_iters:
		x_range = range(prev_x + 1, expected_iters + 1)
		xs.extend(x_range)
		ys.extend([prev_y for _ in list(x_range)[:-1]])

	return {"xs": xs, "ys": ys}


def load_data_for_files(_files, base_out, y_label):
	for fpath in _files:
		fname = os.path.basename(fpath).replace(".json.gz", "")
		try:
			os.mkdir(base_out)
		except:
			pass
		
		with open(fpath, "rb") as f:
			with gzip.open(f, "rt") as gzf:
				print(fpath)
				data = json.load(gzf)
				all_seed_data = data["data"]
				
				all_seed_data["stdev"] = expand(all_seed_data["stdev"], data["expected_iters"])
				all_seed_data["mean"] = expand(all_seed_data["mean"], data["expected_iters"])
				
				#upper_ys = [m+s for s,m in zip(all_seed_data["stdev"]["ys"], all_seed_data["mean"]["ys"])]
				#lower_ys = [m-s for s,m in zip(all_seed_data["stdev"]["ys"], all_seed_data["mean"]["ys"])]
				# q1 data is smaller than q3, max and min is also in the dataset
				upper_ys = expand(all_seed_data["max"], data["expected_iters"])["ys"]
				lower_ys = expand(all_seed_data["min"], data["expected_iters"])["ys"]
				upper_ys2 = expand(all_seed_data["q3"], data["expected_iters"])["ys"]
				lower_ys2 = expand(all_seed_data["q1"], data["expected_iters"])["ys"]
				plot_data = all_seed_data["mean"]["ys"]
				l3 = "Interquartile range (q3-q1)"
				l1 = "Range"
				plot(fname, upper_ys, lower_ys, upper_ys2, lower_ys2, plot_data, l1, "Mean of values all seeds", l3, base_out, "plot", y_label)
				
				# cant see much on the plots, crop to the first 10k and check too
				plot(fname + " crop 10k", upper_ys[:10000], lower_ys[:10000], upper_ys2[:10000], lower_ys2[:10000], plot_data[:10000], l1, "Mean of values all seeds", l3, base_out, "crop 10k", y_label)
				plot(fname + " crop 1k", upper_ys[:1000], lower_ys[:1000], upper_ys2[:1000], lower_ys2[:1000], plot_data[:1000], l1, "Mean of values all seeds", l3, base_out, "crop 1k", y_label)

if __name__ == "__main__":
	files = glob.glob("../out_over_time_jar/fitness/*.gz")
	load_data_for_files(files, "fitness_out", "Fitness")
	
	files = glob.glob("../out_over_time_jar/factor/*.gz")
	load_data_for_files(files, "factors_out", "Number of factors")
