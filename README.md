# Heuristics for Alphabet Ordering Problems in Stringology - Chapter 4

Licence code as Apache-2.0. Data as [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/).

Data is available at [Zenodo](https://doi.org/10.5281/zenodo.25091284).


## Selected genomes

The file prokaryotes.csv lists the location of the used files on refseq.
The files 90 genome list and single genome name detail the genomes used
for both sets


## Selected seeds

See the seeds file


## Patching

Download [Duval.java](https://github.com/thomasamills/LyndonEvolve/blob/e1612f235196a14d38057c6558af8074ed29bec4/src/thomas/mills/lyndon/factorization/Duval.java)
to lyndon_factor_experiments_new/src/duval and apply the patch in that directory.

Eg: `patch Duval.java Duval.java.patch -o Duval.java`

Also apply PtitPrince.py.diff to the [library](https://github.com/pog87/PtitPrince).

## Poisson

Table 4.1 and Figure 4.1 are formed using
poisson distribution graph/plot.sh.


## Table 4.3 / 4.4

See counting genomes directory, run.sh.
Requires a directory containing the single genome faa and 90 genomes faa

## Collecting single genome data

Collect data for the single genome using run.sh in this directory.
Pass in the directory containing the single genome only and the output
directory.
This requires compiling the jar file in lyndon_factor_experiments_new.
Output of this is in chapter_4_redo_plotting/out 1 genome.

Compile the jar file in processing.
Output from this is in chapter_4_redo_plotting/out_jar_processing,
chapter_4_redo_plotting/out_over_time_jar.

### Tables in Section 4.4.1.1, Table 4.5, 4.6, 4.7, 4.8, 4.9

Create the json data using chapter_4_redo_plotting/src/
get_final_values_for_table.py.
Output is the same directory, fitness_final_table and
factors_final_table. Use chapter_4_redo_plotting/src/make_table.py
to create the tex.

### Data from 4.4.1.2 statistical analysis

Use chapter_4_redo_plotting/src/final_value_stats.py.
Output is the same directory, final_value_stats. Use make_table.py
passing the formatting file final_value_stats_formatting.json to form
the tables in the appendix. not_reject_summary.json contains the pairs
which are not rejected for the test.
Files with wx\_ are the non corrected values.

### Over time plots, Figures 4.2, 4.3

Use chapter_4_redo_plotting/src/plot_over_time.py. See
chapter_4_redo_plotting/src/fitness_out and factors_out for the plots.

### Rainclouds Figures 4.4 / 4.5

Use plot_rainclouds.sh. Output is in split and split_plot.
Uses out jar processing directory from the processed data.

### Table 4.10

These values come from the file single genome processing output.

### Table 4.11

This table is formed from various json files in
lyndon_factor_experiments_new/experiments. Use each run*.sh in turn.
Use chapter_4_redo_plotting/make_json_for_fda_da.py. Output is
fda_stats, da_stats. Use make_table.py on each json file.

## Collecting 90 genome data

Collect this data in the same way as for the single genome. Edit run.sh
for the desired configuration. Process this data in the same way also.
Process using the final_only_out option for increased speed.

This is in chapter_4_redo_plotting as:
out90-stdev, out90-maxmin, out90-min.
Processing is as: chapter_4_redo_plotting/processing_90_genomes.

### Table 4.12

Uses the same script as table 4.11.

### Figure 4.6, 4.7, 4.8, 4.9

Use plot_rainclouds_90.sh. Requires processing_90_genomes from
processing after collecting the data for the 90 genome set.
See this in chapter_4_redo_plotting/processing_90_genomes.

Output is joined_data_90, split_plot_90, joined_data_90_stats.
Plots are split_plot_90/time/.../*.png for 4.6, split_plot_90/fitness/.../*.png
for 4.7.

### Table 4.13

Use plot_rainclouds_90.sh as above. Use make_table.py with the json
files in joined_data_90_stats.
Use the time_* files.
