#!/usr/bin/python3
import gzip
import json
import os
from os import mkdir
import copy

import scipy
from statsmodels.stats import multitest


# itertools can do this, but we need to include duplicates so we have each p value to do the correction with
def make_all_pairs(xs):
    pairs = []
    for x in xs:
        for y in xs:
            if x != y:
                pairs.append((x, y))
    return pairs


def check_normal(xs):
    # H0, this is a normal dist
    normal = scipy.stats.normaltest(xs)
    if normal[1] < 0.05:
        # rejected, not normal
        return

    raise Exception()


def output_stats(f, _ff_data):
    ff_data = copy.deepcopy(_ff_data)

    # add none values for keys so the tables line up properly
    for k, vs in ff_data.items():
        if k not in vs.keys():
            vs[k] = None

    sorted_data = {k: vs for k, vs in sorted(ff_data.items(), key=lambda x: x[0], reverse=False)}
    for k, vs in sorted_data.items():
        sorted_data[k] = {k: v for k, v in sorted(vs.items(), key=lambda x: x[0], reverse=False)}

    json.dump(sorted_data, f, indent=4)


def filter_name(s, ff):
    return s.replace("GCF_000064305.2_ASM6430v2_protein", "").replace(ff, "")


def do_stats(input_path, out_base):
    data = load_data(input_path)

    stat_combos_per_ff = {}

    all_labels = []
    for ff, ff_data in data.items():
        # GCF_000064305.2_ASM6430v2_proteinInsertpMinFactor
        stat_combos_per_ff[ff] = {}

        #combinations = itertools.combinations_with_replacement(ff_data.keys(), r=2)
        combinations = make_all_pairs(ff_data.keys())
        for combination in combinations:
            if combination[0] == combination[1]:
                continue
            # mw = (statistic, p_value)
            # https://docs.scipy.org/doc/scipy/reference/generated/scipy.stats.mannwhitneyu.html#scipy.stats.mannwhitneyu
            check_normal(ff_data[combination[0]])
            check_normal(ff_data[combination[1]])
            mw = scipy.stats.mannwhitneyu(ff_data[combination[0]], ff_data[combination[1]])
            if combination[0] not in stat_combos_per_ff[ff].keys():
                stat_combos_per_ff[ff][combination[0]] = {}
            if combination[0] not in all_labels:
                all_labels.append(combination[0])
            stat_combos_per_ff[ff][combination[0]][combination[1]] = mw[1]

    for ff, ff_data in stat_combos_per_ff.items():
        with open(os.path.join(out_base, "mw_{}.json".format(ff)), "wt") as f:
            output_stats(f, ff_data)

    uncorrected_p_value_list_per_ff = {}
    uncorrected_label_list_per_ff = {}
    for ff, ff_data in stat_combos_per_ff.items():
        if ff not in uncorrected_label_list_per_ff.keys():
            uncorrected_p_value_list_per_ff[ff] = []
            uncorrected_label_list_per_ff[ff] = []
        for c1, c_data in ff_data.items():
            for c2, p_value in c_data.items():
                label = (ff, c1, c2)
                label2 = (ff, c2, c1)
                if label not in uncorrected_label_list_per_ff[ff] and label2 not in uncorrected_label_list_per_ff[ff]:
                    uncorrected_label_list_per_ff[ff].append(label)
                    uncorrected_p_value_list_per_ff[ff].append(p_value)

    corrected_p_per_ff = {}
    not_reject_summary = {}
    for ff, uncorrected_p_value_list in uncorrected_p_value_list_per_ff.items():
        # # https://www.statsmodels.org/dev/generated/statsmodels.stats.multitest.multipletests.html
        # bf = (reject, pvals_corrected, alphacSidak, alphacBonf)
        bf = multitest.multipletests(pvals=list(uncorrected_p_value_list), method="bonferroni")
        for i, (reject, p_val) in enumerate(zip(bf[0], bf[1])):
            ff, c1, c2 = uncorrected_label_list_per_ff[ff][i]
            if ff not in corrected_p_per_ff.keys():
                corrected_p_per_ff[ff] = {}
                not_reject_summary[ff] = []
            if c1 not in corrected_p_per_ff[ff].keys():
                corrected_p_per_ff[ff][c1] = {}
            if c2 in corrected_p_per_ff[ff][c1].keys():
                raise Exception("")

            corrected_p_per_ff[ff][c1][c2] = p_val
            if not reject:
                not_reject_summary[ff].append((c1, c2))

    # the data now needs to be checked because some values will be missing, they need to be reflected for each pair of values
    for ff, ff_data in corrected_p_per_ff.items():
        all_c1_keys = all_labels
        for c1, c_data in ff_data.items():
            c2s = c_data.keys()

            for c1_key in all_c1_keys:
                if c1_key == c1:
                    continue
                if c1_key not in c2s:
                    corrected_p_per_ff[ff][c1][c1_key] = corrected_p_per_ff[ff][c1_key][c1]
        for c1 in all_c1_keys:
            if c1 not in ff_data.keys():
                corrected_p_per_ff[ff][c1] = {}
                for c2 in all_c1_keys:
                    if c1 == c2:
                        continue
                    corrected_p_per_ff[ff][c1][c2] = corrected_p_per_ff[ff][c2][c1]



    for ff, ff_data in corrected_p_per_ff.items():
        with open(os.path.join(out_base, "{}.json".format(ff)), "wt") as f:
            output_stats(f, ff_data)

    with open(os.path.join(out_base, "not_reject_summary.json"), "wt") as f:
        json.dump(not_reject_summary, f, indent=4)


def load_data(input_path):
    with open(input_path, "rb") as f:
        with gzip.open(f, "rt") as g:
            input_data = json.load(g)
    data_by_fitness_function = {}
    for k, vs in input_data.items():
        if k.endswith("MaxMinDiff"):
            fitness_function = "MaxMinDiff"
        elif k.endswith("Stdev"):
            fitness_function = "Stdev"
        elif k.endswith("MinFactor"):
            fitness_function = "MinFactor"
        else:
            raise Exception("")
        if fitness_function not in data_by_fitness_function.keys():
            data_by_fitness_function[fitness_function] = {}
        data_by_fitness_function[fitness_function][filter_name(k, fitness_function)] = vs

    return data_by_fitness_function


if __name__ == "__main__":
    try:
        mkdir("./final_value_stats_mw")
    except FileExistsError:
        pass

    do_stats("../out_jar_processing/final.json.gz", "./final_value_stats_mw")
