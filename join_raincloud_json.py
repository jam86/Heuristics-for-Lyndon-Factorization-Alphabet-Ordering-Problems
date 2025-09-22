#!/usr/bin/python3

import sys
import gzip
import json


if __name__ == "__main__":
	if len(sys.argv) < 3:
		raise Exception("Missing args")
	
	with open(sys.argv[1], "rb") as f:
		with gzip.open(f, "rt") as gzf:
			data = json.load(gzf)
	
	new_data = {}
	nk = None
	for k, vs in data.items():
		if nk is None:
			# GCF_000009085.1_ASM908v1_proteinSwap3MaxMinDiff
			i = k.find("_protein")
			nk = "90_" + k[i+len("_protein"):]
			if not isinstance(vs, list):
				new_data[nk] = {}
			else:
				new_data[nk] = []
		
		if not isinstance(vs, list):
			for k2, vs2 in vs.items():
				if k2 not in new_data[nk].keys():
					new_data[nk][k2] = []
				new_data[nk][k2].extend(vs2)
		else:
			new_data[nk].extend(vs)
	
	with open(sys.argv[2], "wb") as f:
		with gzip.open(f, "wt") as gzf:
			json.dump(new_data, gzf, indent=4)
