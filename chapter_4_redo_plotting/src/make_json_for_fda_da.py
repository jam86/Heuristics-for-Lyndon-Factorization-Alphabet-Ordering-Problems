#!/usr/bin/python3

import gzip
import json
import re
import os
import glob
import sys

import numpy as np

data_line_matcher = re.compile(r".*/.*: (.*)|factors: ([0-9]+)")

def read_data_file(_f):
    data = []
    for line in _f:
        if line.startswith("#"):
            continue
        else:
            #print(line)
            matches = data_line_matcher.match(line)
            g1 = matches.group(1)
            if g1 is not None:
                data.append(int(g1))
            else:
                data.append(int(matches.group(2)))
    return data


def make_stats(_ds):
    return {
        "min": min(_ds),
        "max": max(_ds),
        "median": np.median(_ds),
        "mean": np.mean(_ds),
        "std": np.std(_ds)
    }


if __name__ == "__main__":
    if len(sys.argv) < 3:
        raise Exception("Missing args")

    files = glob.glob(os.path.join(sys.argv[1], "*.gz"))

    data_all = []
    data_per_file = {}
    for fpath in files:
        with open(fpath, "rb") as f:
            with gzip.open(f, "rt") as g:
                d = read_data_file(g)
                bname = os.path.basename(fpath)
                idx = bname.find("protein")
                data_per_file[bname[:idx + len("protein")]] = d
                data_all.extend(d)

    stats_all = make_stats(data_all)
    stats_per_file = {}
    for k, vs in data_per_file.items():
        stats_per_file[k] = make_stats(vs)

    with open(os.path.join(sys.argv[2], "all_stats.json"), "wt") as f:
        json.dump({"all": stats_all}, f, indent=4)

    with open(os.path.join(sys.argv[2], "stats_per_file.json"), "wt") as f:
        json.dump(stats_per_file, f, indent=4)