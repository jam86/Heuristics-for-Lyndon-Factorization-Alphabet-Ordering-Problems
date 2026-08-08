#!/usr/bin/python3

import json

if __name__ == "__main__":
	data = {
		"min": {},
		"maxmin": {},
		"stdev": {},
	}
	order = ["min", "stdev", "maxmin"]
	order_thresh = 90
	current_order_block_id = 0
	with open("90 genome processing output") as f:
		index = 1
		for line_index, line in enumerate(f):
			split = line.split(" ")
			name_raw = split[0]
			last = name_raw.rfind("_")
			name = name_raw[:last]
			value = float(split[3])
			# raw data has a fitness function name but it is just an id from the processing
			# the output is combined for all seeds and methods
			print(current_order_block_id, order[current_order_block_id])
			data[order[current_order_block_id]][name] = value
			if index == order_thresh: #line_index > 0 and line_index % (order_thresh - 1) == 0:
				current_order_block_id += 1
				print(line_index)
				index = 0
			index += 1
	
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
	
	with open("90_genome_threshold_table.json", "w") as f:
		json.dump(new_data, f, indent=4)
