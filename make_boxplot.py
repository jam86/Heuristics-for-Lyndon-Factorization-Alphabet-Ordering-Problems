#!/usr/bin/python3

import sys
import json
import io
import math
import matplotlib.pyplot as plt
import ptitprince as pt
import gzip
import seaborn as sns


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


if __name__ == "__main__":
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
    
    use_hue = False
    chart_id = 0
    for k, v in data.items():
        if isinstance(v, dict):
            for hue_id, values in v.items():
                if hue_id in formatting_row_label_rename.keys():
                    hue_id = formatting_row_label_rename[hue_id]
                values = [x for x in values if x is not None]
                formatted["chart"].extend([k.replace("GCF_000064305.2_ASM6430v2_protein", "")] * len(values))
                formatted["values"].extend(values)
                formatted["hue"].extend([hue_id] * len(values))
            use_hue = True
        elif isinstance(v, list):
            formatted["chart"].extend([k.replace("GCF_000064305.2_ASM6430v2_protein", "")] * len(v))
            formatted["values"].extend(v)
            formatted["hue"].extend([0] * len(v))
            if use_hue:
                raise Exception("Invalid data format, mixed list and dict")
        else:
            raise Exception("Invalid data format")
        chart_id += 1
    
    outliers = False
    plt.figure(figsize=(18, 14), dpi=300)
    ax = plt.gca()
    orient = "h" if options["horizontal"] else "v"
    plt.rc('legend',fontsize=17, loc="upper right")
    chart = sns.boxplot(x = "chart", y = "values", hue = "hue" if use_hue else None, data = formatted, ax = ax, orient = orient)
    #chart = pt.RainCloud(x = "chart", y = "values", hue = "hue" if use_hue else None, data = formatted, ax = ax, box_showfliers=outliers,
    #            width_viol = .55 if not options["no_violin"] else 0, alpha = .65, dodge = True, pointplot = False, move = .2,
    #            orient = orient, box_medianprops={"zorder": 11})
    chart.set_xticklabels(chart.get_xticklabels(), rotation=45)
    ax.xaxis.set_tick_params(labelsize=20)
    ax.yaxis.set_tick_params(labelsize=20)
    #plt.xlabel("Text length"), fontsize=35)
    plt.ylabel("" if not options["ylabel"] else option_args["ylabel"]["label"], fontsize=28)
    plt.xlabel("" if not options["xlabel"] else option_args["xlabel"]["label"], fontsize=28)
    plt.title("" if not options["title"] else option_args["title"]["title"].replace("\\n", "\n"), fontsize=28)

    plt.tight_layout()
    if options["output"]:
        plt.savefig(option_args["output"]["filename"])
    else:
        plt.show()
    plt.close()
