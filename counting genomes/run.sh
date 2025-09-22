#!/bin/bash

mkdir "count_1genome"
bash collect.sh "1 genome" "count_1genome"
mkdir "stats_1genome"
python3 make_count_json.py "count_1genome" "stats_1genome"

mkdir "count_90genomes"
bash collect.sh "90genomes" "count_90genomes"
mkdir "stats_90genomes"
python3 make_count_json.py "count_90genomes" "stats_90genomes"
