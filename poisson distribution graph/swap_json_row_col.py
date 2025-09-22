#!/usr/bin/python3

import os
import sys
import json
import glob

if __name__ == "__main__":
	if len(sys.argv) < 3:
		print("Usage: %s [input.json] [output.json]" % (sys.argv[0]))
		exit()
	
	data = None
	with open(sys.argv[1]) as f:
		data = json.load(f)
	
	new_data = {}
	for k, v in data.items():
		if isinstance(v, dict):
			for ki, vi in v.items():
				if ki not in new_data.keys():
					new_data[ki] = {}
				new_data[ki][k] = vi
		else:
			if v in new_data.keys():
				raise Exception("Data error")
			new_data[v] = k
	
	with open(sys.argv[2], "w") as f:
		f.write(json.dumps(new_data, indent=4, sort_keys=True))
