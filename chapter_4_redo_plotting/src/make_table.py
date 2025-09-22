#!/usr/bin/python3
import collections
import sys
import json
import io
import math


def collect_columns(all_columns, all_data, mean_std_indexes, col_index_and_missing, columns_per_index,
                    formatting_skip_indexes):
    for data_name, cols in data.items():
        col_keys = list(cols.keys())
        values = list(cols.values())

        mean_index = None
        std_index = None
        mean_std_val = None
        if combine_mean_and_std:
            if mean_column_name in col_keys and std_column_name in col_keys:
                mean_index = col_keys.index(mean_column_name)
                mean_std_val = col_keys[mean_index] + " $\\pm$ "
                std_index = col_keys.index(std_column_name)
                mean_std_val += col_keys[std_index]
                del col_keys[std_index]
                if std_index < mean_index:
                    mean_index -= 1
                col_keys[mean_index] = mean_std_val
                mean_std_indexes.append((mean_index, std_index))
        else:
            mean_std_indexes.append((None, None))
        columns_per_index.append(col_keys)

        col_indexes = []
        missing_indexes = []
        for index, col in enumerate(all_columns):
            if col not in col_keys: #and col not in formatting_skip_columns:
                missing_indexes.append(index)

        for col in col_keys:
            if col not in all_columns: #and col not in formatting_skip_columns:
                all_columns.append(col)
            col_indexes.append(all_columns.index(col))
            #if col in formatting_skip_columns:
            #    skip_index = all_columns.index(col)
            #    if skip_index not in formatting_skip_indexes:
            #        formatting_skip_indexes.append(skip_index)

        col_index_and_missing.append((col_indexes, missing_indexes))

    # combined = zip([ all_columns, columns_per_index

    return all_columns, all_data, mean_std_indexes, col_index_and_missing, columns_per_index, formatting_skip_indexes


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
    replacements = {
        "_": "\\_",
        "%": "\\%",
        "&": "\\&"
    }
    for k, v in replacements.items():
        text = text.replace(k, v)
    return text


def pre_process_data(old_data, skip_cols, ordering_cols):
    new_data = {}
    for row_k, _vs in old_data.items():
        new_row_data = {}
        for col_k, _ds in _vs.items():
            if col_k in skip_cols:
                continue
            new_row_data[col_k] = _ds
        if ordering_cols is not None and len(ordering_cols) > 0:
            new_row_data = collections.OrderedDict(sorted(new_row_data.items(), key=lambda _x: ordering_cols.index(_x[0]) if _x[0] in ordering_cols else 100))
        new_data[row_k] = new_row_data

    return new_data


if __name__ == "__main__":
    if len(sys.argv) < 2:
        print("Usage: %s [data.json] [options]" % (sys.argv[0]))
        exit()

    option_args = {}
    option_arg_data = {
        "formatting": {
            "filename": None,
        },
        "row_label": {
            "label": "x"
        },
        "table_name": {
            "name": "table"
        },
        "table_caption": {
            "caption": "table"
        }
    }
    options = {
        "only_line": False,
        "combine_mean_std": False,
        "formatting": False,
        "sort_columns": False,
        "row_label": False,
        "table_name": False,
        "table_caption": False,
        "texttt_row_labels": False,
        "sci_rounding": False
    }
    descriptions = {
        "only_line": "Only print the line of the table out and not a full new table",
        "combine_mean_std": "Combine the mean and std columns into a single column",
        "formatting": "Pass a formatting config file, the next argument should be the file path",
        "sort_columns": "Sort the columns alphabetically",
        "row_label": "Set the label for the row label column (1st column), the next argument should be the label",
        "table_name": "The tex label for the table",
        "table_caption": "The caption text for the table",
        "texttt_row_labels": "Surround the row labels with texttt formatting",
        "sci_rounding": "Round the decimal part of the value but keep the exponant part"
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

            formatting_skip_columns = formatting_data[
                "skip_columns"] if "skip_columns" in formatting_data.keys() else []
            formatting_column_ordering = formatting_data[
                "column_ordering"] if "column_ordering" in formatting_data.keys() else []
            formatting_column_rename = formatting_data[
                "column_rename"] if "column_rename" in formatting_data.keys() else {}
            formatting_row_label_rename = formatting_data[
                "row_label_rename"] if "row_label_rename" in formatting_data.keys() else {}

    with open(sys.argv[1]) as f:
        data = json.load(f)

    data = pre_process_data(data, formatting_skip_columns, formatting_column_ordering)

    mean_column_name = "mean"
    std_column_name = "std"
    table_name = option_args["table_name"]["name"] if options["table_name"] else option_arg_data["table_name"]["name"]
    table_name = tex_escape(table_name)
    table_caption = option_args["table_caption"]["caption"] if options["table_caption"] else \
        option_arg_data["table_caption"]["caption"]
    table_caption = tex_escape(table_caption)
    digits = None

    line_only = options["only_line"]
    combine_mean_and_std = options["combine_mean_std"]
    all_column_decimal_places = False
    texttt_row_labels = options["texttt_row_labels"]

    all_columns = []
    for k, v in data.items():
        for col_key in v.keys():
            if col_key not in all_columns:
                all_columns.append(col_key)
    if options["sort_columns"]:
        if len(formatting_column_ordering) > 0:
            raise Exception("Cannot sort columns when column ordering is set")
        all_columns = sorted(all_columns)
    all_data = []
    mean_std_indexes = []
    col_index_and_missing = []
    columns_per_index = []
    formatting_skip_indexes = []

    all_columns, all_data, mean_std_indexes, col_index_and_missing, columns_per_index, formatting_skip_indexes \
        = collect_columns(all_columns,
                          all_data,
                          mean_std_indexes,
                          col_index_and_missing,
                          columns_per_index,
                          formatting_skip_indexes)

    # need to have the columns all in the same order first as above
    index = 0
    all_max_digits = []
    num_cols = len(all_columns)
    decimal_columns = [True] * num_cols
    negative_columns = [False] * num_cols
    str_cols = [False] * num_cols
    stdev_digits = None
    stdev_negative = False
    for data_name, cols in data.items():
        col_keys = columns_per_index[index]
        values = list(cols.values())
        col_indexes, col_missing = col_index_and_missing[index]

        row_data = [None] * num_cols
        for i, k in enumerate(col_keys):
            if k in col_missing:
                continue

            x = values[i]
            if x is None:
                continue
            mean_index, std_index = mean_std_indexes[index]
            if combine_mean_and_std and i == mean_index:
                std_val = str(round(values[std_index], 3))
                stdev_digits = int(math.log10(abs(values[std_index])))
                stdev_negative = values[std_index] < 0
                del values[std_index]
                mean_val = round(x, 3)
                val = "" + str(mean_val) + " $\\pm$ " + std_val + ""
                if not isinstance(mean_val, int):
                    decimal_columns[i] = False
                if mean_val < 0:
                    negative_columns[i] = True
                if mean_index not in formatting_skip_indexes:
                    formatting_skip_indexes.append(mean_index)
                    formatting_skip_indexes.append(std_index)
            else:
                if isinstance(x, str):
                    str_cols[i] = True
                    decimal_columns[i] = False
                    val = tex_escape(x)
                else:
                    if options["sci_rounding"]:
                        if x == 0:
                            val = '0'
                        else:
                            val = '{:0.3e}'.format(x)
                        if not isinstance(x, int):
                            decimal_columns[i] = False
                        if x < 0:
                            negative_columns[i] = True
                    else:
                        val = round(x, 3)
                        if not isinstance(val, int):
                            decimal_columns[i] = False
                        if val < 0:
                            negative_columns[i] = True
                        val = str(val)
            row_data[col_indexes[i]] = val
            all_max_digits.append(max([int(math.log10(abs(x))) if x != 0 and not isinstance(x, str) and x is not None else 1 for x in values]))
        row_label = data_name
        if data_name in formatting_row_label_rename.keys():
            row_label = formatting_row_label_rename[data_name]
        if texttt_row_labels:
            row_label = "\\texttt{" + row_label + "}"
        for index in sorted(formatting_skip_indexes, reverse=True):
            del row_data[index]
        row_data = [row_label] + row_data
        all_data.append(row_data)
        index += 1

    printing_data = io.StringIO()
    if not line_only:
        printing_data.write("\\begin{table}[tb]\n")
        printing_data.write("\\centering\n")
        printing_data.write("\\rowcolors{1}{}{tablebackgroundcol}\n")
        printing_data.write("\\caption{" + table_caption + "}\n")
        printing_data.write("\\label{tab:" + table_name + "}\n")
        max_digit = max(all_max_digits) if digits is None else digits
        printing_data.write("\\begin{tabular}{|" + '|'.join(["l"] + [
            "l" if str_cols[i] else
            "S[detect-weight, table-format=" + ("-" if negative_columns[i] else "") + str(max_digit) + (
                ".3" if not decimal_columns[i] else "") + ("(" + ("-" if stdev_negative else "") + str(stdev_digits) + ")" if combine_mean_and_std and not decimal_columns[i] else "") +
                "]" for i in range(len(decimal_columns))]) + "|}\n")
        printing_data.write("\\hline\n")
        column_labels = []
        for index, v in enumerate(all_columns):
            if index in formatting_skip_indexes:
                continue
            if v in formatting_column_rename.keys():
                column_labels.append(tex_escape(formatting_column_rename[v]))
            else:
                column_labels.append(tex_escape(v))
        printing_data.write(' & '.join([option_args["row_label"]["label"] if options["row_label"] else
                                        option_arg_data["row_label"]["label"]] + ["{" + x + "}" for x in column_labels])
                            + "\\\\\n")
        printing_data.write("\\hline\n")
    for row in all_data:
        printing_data.write('&'.join([tex_escape(x) if x is not None else " " for x in row]) + "\\\\\n")
    if not line_only:
        printing_data.write("\\hline\n")
        printing_data.write("\\end{tabular}%\n")
        # printing_data.write("}\n")
        printing_data.write("\\end{table}")

    printing_data.seek(0)
    print(''.join(printing_data.readlines()))
