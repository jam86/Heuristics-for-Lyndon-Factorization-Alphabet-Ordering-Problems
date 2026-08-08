#!/bin/bash

mkdir split
mkdir split_plot

for f in chapter_4_redo_plotting/out_jar_processing/*.json.gz; do
	echo "$f"
	[ -e "$f" ] || continue
	
	bf=`basename "$f" ".json.gz"`
	mkdir "split/${bf}"
	python3 filter.py "${f}" "split/${bf}"
done

declare -A y_labels=(["final"]="Fitness" ["fitness"]="Fitness" ["time"]="Function evaluations" ["fixed_fitness"]="Fitness" ["fixed_time"]="Function evaluations")
declare -A fitness_type=(["MinFactor"]="minimization\nof the number of Lyndon factors" ["MaxMinDiff"]='difference between the\nmaximum and minimum Lyndon factor lengths' ["Stdev"]="standard deviation\nof the Lyndon factor lengths")
declare -A titles=(["final"]="Final fitness value" ["fitness"]="Fitness at the threshold" ["time"]="Number of function evaluations to the threshold" ["fixed_fitness"]="Fitness at the fixed threshold" ["fixed_time"]="Number of function evaluations to the fixed threshold")
for a in `find split/* -type d`; do
	echo "$a"
	[ -d "$a" ] || continue
	
	ba=`basename "$a"`
	
	for b in ${a}/*.json.gz; do
		echo "$b"
		[ -e "$b" ] || continue
		
		bb=`basename "$b" ".json.gz"`
		
		mkdir "split_plot/${bb}"
		
		echo "split_plot/${bb}/${ba}.png"
		python3 make_raincloud.py "${b}" output "split_plot/${bb}/${ba}.png" title "${titles[$ba]} for ${fitness_type[$bb]}" ylabel "${y_labels[$ba]}" xlabel "Mutation Operator" formatting "raincloud_formatting.json"
	done
done
