#!/bin/bash

python3 plot_poisson_dist.py
python3 swap_json_row_col.py poisson.json poisson_yx_swap.json
python3 make_table.py poisson_yx_swap.json > poisson_table.tex
