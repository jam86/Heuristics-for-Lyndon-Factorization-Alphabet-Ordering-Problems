#!/bin/bash

threads=12

if [ "$#" -lt 2 ]; then
  echo >&2 "Missing args"
  exit 1
fi

shopt -s nullglob
for fname in "${1}"/*.faa*; do
	[ -e "$fname" ] || continue
	
	input=${fname}
	fname_base=`basename "${fname}" .faa*`
	output="${2}"/${fname_base}
	
	time java -jar "lyndon_factor_experiments_new.jar" -input "${input}" -fasta -output "${output}_${mut}${k}_${fitness}_${seed}.txt.gz" -duval -threads "${threads}" -note "${fname_base}" -protein_freq -reverse_freq
done
