#!/usr/bin/python3

import json
import gzip
import sys
import os

with open(sys.argv[1], "rb") as f:
	with gzip.open(f, "rt") as gzf:
		data = json.load(gzf)

ends = ["MinFactor","Stdev","MaxMinDiff"]
new_data = {}

for k, v in data.items():
	fitness = None
	for end in ends:
		if k.endswith(end):
			fitness = end
			break
	if end is None:
		raise Exception()
	
	if fitness not in new_data.keys():
		new_data[fitness] = {}
	k = k.replace("GCF_000064305.2_ASM6430v2_protein", "")
	k = k[:-len(fitness)]
	
	replaces = {
		"Insert1": "Insert",
		"Insert3": "Insert (3)",
		"Insertp": "Insert Poisson",
		"Swap1": "Swap",
		"Swap3": "Swap (3)",
		"Swapp": "Swap Poisson",
		"ModDuvals1": "LF-inspired",
		"ModDuvals3": "LF-inspired (3)",
		"ModDuvalsp": "LF-inspired Poisson",
	}
	k = replaces[k]
	
	new_data[fitness][k] = v

for k, vs in new_data.items():
	new_data[k] = {_k: _v for _k, _v in sorted(vs.items(), key=lambda x: x[0], reverse=False)}

for k, vs in new_data.items():
	with open(os.path.join(sys.argv[2], "{}.json.gz".format(k)), "wb") as f:
		with gzip.open(f, "wt") as gzf:
			json.dump(vs, gzf)

