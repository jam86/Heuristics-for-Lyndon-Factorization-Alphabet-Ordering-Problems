#!/usr/bin/python3

import glob
import os
import gzip
import json


def load_data_for_files(files, base_out):
    return_data_by_fitness = {}
    for fpath in files:
        fname = os.path.basename(fpath).replace(".json.gz", "")

        with open(fpath, "rb") as f:
            with gzip.open(f, "rt") as gzf:
                print(fpath)
                data = json.load(gzf)["data"]

                table_cols = ["min", "max", "median", "mean", "stdev"]
                _data = {}
                for col in table_cols:
                    if col == "stdev":
                        _col = "std"
                    else:
                        _col = col
                    _data[_col] = round(data[col]["ys"][-1], 3)

                fname = fname.replace("GCF_000064305.2_ASM6430v2_protein", "")
                # remaining part is example Insert1MaxMinDiff

                fitness_function = None
                if fname.endswith("MaxMinDiff"):
                    fitness_function = "MaxMinDiff"
                elif fname.endswith("Stdev"):
                    fitness_function = "Stdev"
                elif fname.endswith("MinFactor"):
                    fitness_function = "MinFactor"
                else:
                    raise Exception("")

                if not fitness_function in return_data_by_fitness.keys():
                    return_data_by_fitness[fitness_function] = {}

                return_data_by_fitness[fitness_function][fname] = _data

    try:
        os.mkdir(base_out)
    except:
        pass

    for ff in return_data_by_fitness.keys():
        with open(os.path.join(base_out, "{}.json".format(ff)), "wt") as f:
            return_data_by_fitness[ff] = {k: v for k, v in sorted(return_data_by_fitness[ff].items(), key=lambda x: x[0])}
            json.dump(return_data_by_fitness[ff], f, indent=4)

if __name__ == "__main__":
    files = glob.glob("../out_over_time_jar/fitness/*.gz")
    load_data_for_files(files, "fitness_final_table")

    files = glob.glob("../out_over_time_jar/factor/*.gz")
    load_data_for_files(files, "factors_final_table")
