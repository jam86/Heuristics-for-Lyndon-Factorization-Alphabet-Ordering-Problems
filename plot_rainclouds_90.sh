#!/bin/bash

mkdir joined_data_90
mkdir split_plot_90

declare -A y_labels=(["final"]="Fitness" ["fitness"]="Fitness" ["time"]="Function evaluations" ["fixed_fitness"]="Fitness" ["fixed_time"]="Function evaluations")
declare -A fitness_type=(["min"]="minimization\nof the number of Lyndon factors" ["maxmin"]='difference between the\nmaximum and minimum Lyndon factor lengths' ["stdev"]="standard deviation\nof the Lyndon factor lengths")
declare -A titles=(["final"]="Final fitness value" ["fitness"]="Fitness at the threshold" ["time"]="Number of function evaluations to the threshold" ["fixed_fitness"]="Fitness at the fixed threshold" ["fixed_time"]="Number of function evaluations to the fixed threshold")
for a in `find 'processing_90_genomes'/* -type d`; do
	echo "$a"
	[ -d "$a" ] || continue
	
	ba=`basename "$a" ".json.gz"`
	
	for b in ${a}/*.json.gz; do
		echo "$b"
		[ -e "$b" ] || continue
		
		bb=`basename "$b" ".json.gz"`
		
		c="joined_data_90/${bb}_${ba}.json.gz"
		python3 join_raincloud_json.py "${b}" "${c}"
		
		mkdir "split_plot_90/${bb}"
		
		echo "split_plot_90/${bb}/${ba}.png"
		python3 make_raincloud.py "${c}" output "split_plot_90/${bb}/${ba}.png" title "${titles[$bb]} for ${fitness_type[$ba]}" ylabel "${y_labels[$bb]}" xlabel "Mutation Operator" formatting "raincloud_formatting.json"
		
		mkdir "joined_data_90_stats"
		python3 joined_data_90_make_stats_json.py "${c}" "joined_data_90_stats/${bb}_${ba}.json"
	done
done
