#!/bin/bash

iters=50000
threads=96

if [ "$#" -lt 2 ]; then
  echo >&2 "Missing args"
  exit 1
fi

shopt -s nullglob
for fname in "${1}"/*.faa.gz; do
	[ -e "$fname" ] || continue
	
	input=${fname}
	fname_base=`basename "${fname}" .faa.gz`
	output="${2}"/${fname_base}
	
	for mut in "Swap" "Insert" "ModDuvals"; do
		for fitness in "MaxMinDiff" "Stdev" "MinFactor"; do
			for k in "1" "3" "p"; do
				echo $mut $fitness $k
				while read seed; do
					time java -jar "lyndon_factor_experiments_new.jar" -input "${input}" -fasta -output "${output}_${mut}${k}_${fitness}_${seed}.txt.gz" -seed "${seed}" -threads "${threads}" -iters "${iters}" -k "${k}" -mutation "${mut}" -fitness "${fitness}" -note "${fname_base}"
				done <seeds
			done
		done
	done
done
