#!/usr/bin/python3

import gzip
import json
import os
import sys

import matplotlib.pyplot as plt
import numpy as np
import pandas as pd
import ptitprince as pt
import seaborn as sns
from matplotlib.ticker import MaxNLocator


def load_options(option_data):
    skipping_arg_indexes = []

    for index, option in enumerate(option_data):
        if index in skipping_arg_indexes:
            continue
        if option in options.keys():
            options[option] = not options[option]
            if option in option_arg_data.keys():
                for value_index, key in enumerate(option_arg_data[option].keys()):
                    arg_index = index + value_index + 1
                    if len(option_data) > arg_index:
                        if option not in option_args:
                            option_args[option] = {}
                        option_args[option][key] = option_data[arg_index]
                        skipping_arg_indexes.append(arg_index)
                    else:
                        raise Exception("Missing argument {} for option {}".format(key, option))
        else:
            if option == "h" or option == "help" or option == "?":
                print("Options:")
                for opt, description in descriptions.items():
                    print("{}: {}".format(opt, description))
                exit(0)
            else:
                raise Exception("Unknown option {}".format(option))


def tex_escape(text):
    return text.replace("_", " ")


def _add_mean_line(x, **kwargs):
    plt.axvline(x.mean(), ls='--', lw=2.5)

if __name__ == "__main__":
    #sys.argv = ['make_raincloud.py', 'split/final/MaxMinDiff.json.gz', 'output', 'split_plot/MaxMinDiff/final.png', 'title', 'Final fitness value for difference between the\\nmaximum and minimum Lyndon factor lengths', 'ylabel', 'Fitness', 'xlabel', 'Mutation Operator', 'formatting', 'raincloud_formatting.json']

    if len(sys.argv) < 2:
        print("Usage: %s [data.json] [options]" % (sys.argv[0]))
        exit()

    option_args = {}
    option_arg_data = {
        "formatting": {
            "filename": None,
        },
        "output": {
            "filename": None
        },
        "title": {
            "title": None
        },
        "xlabel": {
            "label": None
        },
        "ylabel": {
            "label": None
        }
    }
    options = {
        "formatting": False,
        "output": False,
        "no_cloud": False,
        "horizontal": False,
        "title": False,
        "xlabel": False,
        "ylabel": False,
        "no_violin": False,
        "reformatted": False
    }
    descriptions = {
        "formatting": "Pass a formatting config file, the next argument should be the file path",
        "output": "The output filename, the next argument should be the path",
        "no_cloud": "Disable the raincloud",
        "horizontal": "Plot horizontal",
        "title": "Title",
        "xlabel": "Label for x",
        "ylabel": "Label for y"
    }
    if len(sys.argv) > 2:
        option_data = sys.argv[2:]
        load_options(option_data)

    formatting_skip_columns = []
    formatting_column_ordering = None
    formatting_column_rename = {}
    formatting_row_label_rename = {}
    if options["formatting"]:
        with open(option_args["formatting"]["filename"]) as f:
            formatting_data = json.load(f)

            if "options" in formatting_data.keys():
                load_options(formatting_data["options"])
                print(options)

            formatting_skip_columns = formatting_data[
                "skip_columns"] if "skip_columns" in formatting_data.keys() else []
            formatting_column_ordering = formatting_data[
                "column_ordering"] if "column_ordering" in formatting_data.keys() else []
            formatting_column_rename = formatting_data[
                "column_rename"] if "column_rename" in formatting_data.keys() else {}
            formatting_row_label_rename = formatting_data[
                "row_label_rename"] if "row_label_rename" in formatting_data.keys() else {}
    
    
    if sys.argv[1].endswith(".gz"):
        with open(sys.argv[1], "rb") as f:
            with gzip.open(f, "rt") as gzf:
                data = json.load(gzf)
    else:
        with open(sys.argv[1]) as f:
            data = json.load(f)
    
    formatted = {
        "chart": [],
        "values": [],
        "hue": []
    }
    # this is the same as the formatted one but each hue is a chart
    formatted2 = {
        "chart": [],
        "values": []
    }
    formatted_by_chart = {}
    
    use_hue = False
    chart_id = 0
    unique_hues = []
    for k, v in data.items():
        if isinstance(v, dict):
            for hue_id, values in v.items():
                if hue_id in formatting_row_label_rename.keys():
                    hue_id = formatting_row_label_rename[hue_id]
                    if hue_id not in unique_hues:
                        unique_hues.append(hue_id)
                values = [x for x in values if x is not None]
                formatted["chart"].extend([k.replace("GCF_000064305.2_ASM6430v2_protein", "")] * len(values))
                formatted["values"].extend(values)
                formatted["hue"].extend([hue_id] * len(values))
                
                formatted2["chart"].extend([k.replace("GCF_000064305.2_ASM6430v2_protein", "") + " - " + hue_id] * len(values))
                formatted2["values"].extend(values)
                
                key = k.replace("GCF_000064305.2_ASM6430v2_protein", "")
                if key not in formatted_by_chart.keys():
                    formatted_by_chart[key] = {
                        "values": [],
                        "hue": []
                    }
                formatted_by_chart[key]["values"].extend(values)
                formatted_by_chart[key]["hue"].extend([hue_id] * len(values))
                    
            use_hue = True
        elif isinstance(v, list):
            formatted["chart"].extend([k.replace("GCF_000064305.2_ASM6430v2_protein", "")] * len(v))
            formatted["values"].extend(v)
            formatted["hue"].extend([0] * len(v))
            
            formatted2["chart"].extend([k.replace("GCF_000064305.2_ASM6430v2_protein", "")] * len(v))
            formatted2["values"].extend(v)
            if 0 not in unique_hues:
                unique_hues.append(0)
            if use_hue:
                raise Exception("Invalid data format, mixed list and dict")
            
            key = 0
            if key not in formatted_by_chart.keys():
                formatted_by_chart[key] = {
                    "values": [],
                    "hue": []
                }
            formatted_by_chart[key]["values"].extend(v)
            formatted_by_chart[key]["hue"].extend([0] * len(v))
        else:
            raise Exception("Invalid data format")
        chart_id += 1
    
    outliers = False
    plt.figure(figsize=(25, 14), dpi=300)
    #sns.set_theme(rc={"figure.figsize": (20, 14), "figure.dpi": 300})
    plt.subplots(figsize=(25, 14))
    ax = plt.gca()
    orient = "h" if options["horizontal"] else "v"
    plt.rc('legend',fontsize=17, loc='upper right')
    if options["no_cloud"]:
        """chart = pt.half_violinplot(x = "chart", y = "values", hue = "hue" if use_hue else None, data = formatted, ax = ax,
                    alpha = .65, dodge = True, pointplot = False, move = .2,
                    orient = orient, box_medianprops={"zorder": 11})"""
        #chart = sns.boxenplot(x = "chart", y = "values", hue = "hue" if use_hue else None, data = formatted, ax = ax)
        
        """chart = sns.FacetGrid(pd.DataFrame(formatted), col="chart", hue = "hue", col_wrap=3)
        # cant put x=hue on histplot
        chart.map_dataframe(sns.histplot, y = "values", kde = True, multiple = "stack", line_kws = {"alpha": .5}, cbar_kws = {"alpha": .1})
        #chart = sns.histplot(y = "values", hue = "hue" if use_hue else None, data = formatted, ax = ax, multiple = "dodge", kde = True, x = "hue")
        
        #chart = sns.catplot(data = pd.DataFrame(formatted), col = "chart", hue = "hue", col_wrap = 3, y = "values", kind = "bar", x = "hue")
        if len(unique_hues) > 1:
            chart.add_legend()
        chart.set_titles(col_template = "{col_name}")
        chart.fig.suptitle("" if not options["title"] else option_args["title"]["title"].replace("\\n", "\n"), fontsize=25)
        chart.set_axis_labels(y_var = "" if not options["ylabel"] else option_args["ylabel"]["label"])"""
        
        for k, data in formatted_by_chart.items():
            # lets try with a ridge plot instead
            g = sns.FacetGrid(pd.DataFrame(data), row="hue", aspect=15, height=4)

            """"# Draw the densities in a few steps
            g.map(sns.kdeplot, "values",
                  bw_adjust=.5, clip_on=False,
                  fill=True, alpha=1, linewidth=1.5)
            g.map(sns.kdeplot, "values", clip_on=False, color="w", lw=2, bw_adjust=.5)

            # passing color=None to refline() uses the hue mapping
            g.refline(y=0, linewidth=2, linestyle="-", color=None, clip_on=False)"""

            g.map(sns.histplot, "values")#, binwidth=1, bins='sturges')
            g.map(_add_mean_line, "values")

            if len(unique_hues) > 1:
                g.add_legend()
            g.set_titles(row_template = "{row_name}")
            if len(unique_hues) > 1:
                g.fig.suptitle("" if not options["title"] else "{} - {}".format(option_args["title"]["title"].replace("\\n", "\n"), k), fontsize=25)
            else:
                g.fig.suptitle("" if not options["title"] else "{}".format(option_args["title"]["title"].replace("\\n", "\n")), fontsize=28)
            # the plots are swapped so the x has the fitness and y has the density
            g.set_axis_labels(x_var = "" if not options["ylabel"] else option_args["ylabel"]["label"], fontsize=28)
            max_percentile = np.percentile(data["values"], 90)
            g.set(xlim=(0, max_percentile))
            ax = g.figure.gca()
            ax.xaxis.set_major_locator(MaxNLocator(integer=True))
            ax.xaxis.set_tick_params(labelsize=20)
            ax.yaxis.set_tick_params(labelsize=20)
            plt.tight_layout()
            if options["output"]:
                try:
                    os.mkdir(option_args["output"]["filename"])
                except:
                    pass
                plt.savefig(os.path.join(option_args["output"]["filename"], "{}.png".format(k)), dpi=300)
            else:
                plt.show()
            plt.close()
    else:
        if options["reformatted"]:
            # removing the point cloud makes the plot shrink and crop the violin, but we can just make the points small
            chart = pt.RainCloud(x = "chart", y = "values", hue = "hue" if use_hue else None, data = formatted, ax = ax, box_showfliers=outliers,
                        width_viol = .7 if not options["no_violin"] else 0, alpha = .65, dodge = True, pointplot = False, move = .2,
                        orient = orient, box_medianprops={"zorder": 11}, box_gap=.5, jitter=False, point_size=0.00000001, split_plot=True)
        else:
            chart = pt.RainCloud(x = "chart", y = "values", hue = "hue" if use_hue else None, data = formatted, ax = ax, box_showfliers=outliers, width_viol = .55, alpha = .65, dodge = True, pointplot = False, move = .2, orient = orient, box_medianprops={"zorder": 11})
        if chart_id > 1:
            ax.set_xticklabels(ax.get_xticklabels(), rotation=45)
        else:
            ax.set_xticks([])
        ax.xaxis.set_tick_params(labelsize=22)
        ax.yaxis.set_tick_params(labelsize=22)
        #plt.xlabel("Text length"), fontsize=35)
        plt.ylabel("" if not options["ylabel"] else option_args["ylabel"]["label"], fontsize=28)
        if chart_id > 1:
            plt.xlabel("" if not options["xlabel"] else option_args["xlabel"]["label"], fontsize=28)
        else:
            plt.xlabel("")
        plt.title("" if not options["title"] else option_args["title"]["title"].replace("\\n", "\n"), fontsize=28)

        plt.tight_layout()
        if options["output"]:
            plt.savefig(option_args["output"]["filename"], dpi=300)
        else:
            plt.show()
        plt.close()
