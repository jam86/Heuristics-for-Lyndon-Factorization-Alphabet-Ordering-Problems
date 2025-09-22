#!/usr/bin/python3

import gzip
import json
import sys
import os
import glob
import numpy as np


def process(_data):
    # fname parts are example GCF_000009085.1_ASM908v1_proteinSwap3MaxMinDiff

    data_per_fitness_function = {}
    for k, _vs in _data.items():
        if k.endswith("MaxMinDiff"):
            _ff = "MaxMinDiff"
        elif k.endswith("Stdev"):
            _ff = "Stdev"
        elif k.endswith("MinFactor"):
            _ff = "MinFactor"
        else:
            raise Exception(k)

        if _ff not in data_per_fitness_function.keys():
            data_per_fitness_function[_ff] = {}
        data_per_fitness_function[_ff][k.replace(_ff, "")] = _vs

    data_per_fitness_function = {k: _vs for k, _vs in sorted(data_per_fitness_function.items(), key=lambda x: x[0], reverse=True)}

    return data_per_fitness_function


def make_stats(_vs):
    _stats = {}
    for _k, __vs in _vs.items():
        _stats[_k] = {
            "min": min(__vs),
            "max": max(__vs),
            "median": np.median(__vs),
            "mean": np.mean(__vs),
            "std": np.std(__vs)
        }
    _all = []
    for _k, __vs in _vs.items():
        _all.extend(__vs)
    _stats_all = {
        "min": min(_all),
        "max": max(_all),
        "median": np.median(_all),
        "mean": np.mean(_all),
        "std": np.std(_all)
    }
    return _stats, _stats_all


if __name__ == "__main__":
    if len(sys.argv) < 2:
        raise Exception("Missing args")

    try:
        os.mkdir(sys.argv[2])
    except:
        pass

    dirs = glob.glob(os.path.join(sys.argv[1], "*"))
    for dpath in dirs:
        dname = os.path.basename(dpath)

        fs = glob.glob(os.path.join(dpath, "final.json.gz"))

        for fpath in fs:
            fname = os.path.basename(fpath).replace(".json.gz", "")
            with open(fpath, "rb") as f:
                with gzip.open(f, "rt") as gzf:
                    data = json.load(gzf)

                    per_ff = process(data)

                    stats_per_ff = {}
                    for ff, vs in per_ff.items():
                        stats, stats_all = make_stats(vs)
                        stats_per_ff[ff] = stats

                        try:
                            os.mkdir(os.path.join(sys.argv[2], ff))
                        except:
                            pass

                        with open(os.path.join(sys.argv[2], ff, "{}.json".format(fname)), "wt") as of:
                            json.dump(stats_per_ff[ff], of, indent=4)

                        with open(os.path.join(sys.argv[2], ff, "all_{}.json".format(fname)), "wt") as of:
                            json.dump({"all": stats_all}, of)
