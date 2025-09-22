#!/usr/bin/python3

import sys
import os
import gzip
import json
import numpy as np

def make_stats(vs):
	return {
		"q1": np.quantile(vs, 0.25),
		"q3": np.quantile(vs, 0.75),
		"median": np.median(vs),
		"mean": np.mean(vs),
		"std": np.std(vs)
	}

if __name__ == "__main__":
	if len(sys.argv) < 3:
		print("Missing args")
		exit()
	
	with open(sys.argv[1], "rb") as f:
		with gzip.open(f, "rt") as gzf:
			data = json.load(gzf)
	
	name = list(data.keys())[0]
	if isinstance(data[name], list):
		label = "final"
		vs = data[name]
		
		stats = make_stats(vs)
	
		with open(sys.argv[2], "wt") as f:
			json.dump({
				"{} / {}".format(name, label): stats
			}, f)
	else:
		out = {}
		print(data[name].keys())
		for label in data[name].keys():
			vs = data[name][label]
			# time to final is none in the data for some reason
			if vs[0] is None:
				continue
			
			out[name + label] = make_stats(vs)
		
		with open(sys.argv[2], "wt") as f:
			json.dump(out, f, indent=4)


