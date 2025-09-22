package org.example;


import java.io.BufferedReader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.regex.Matcher;
import java.util.regex.Pattern;


public class DataFileParser {
    private final Pattern final_matcher;
    private final Pattern total_line_matcher;
    private final Pattern mut_matcher;
    private final Pattern ea_begin_line_matcher;

    public DataFileParser() {
        this.final_matcher = Pattern.compile("Final .*?:([0-9]+\\.[0-9]+),factors=([0-9]+)");
        this.total_line_matcher = Pattern.compile("Total ([0-9]+) steps, ([0-9]+)ns");
        this.mut_matcher = Pattern.compile(".*?:([0-9]+\\.[0-9]+),factors=([0-9]+)");
        this.ea_begin_line_matcher = Pattern.compile("#EA fitness=(.+?),mutation=(.+?),k=(.+?),max_iter=(.+?)$");
    }

    public ParseResult parse(BufferedReader reader, String flname) throws Exception {
        int total_factors = 0;
        double total_fitness = 0;
        HashMap<String, OverTimeData<Integer, Integer>> factors_over_time_per_part = new HashMap<>();
        HashMap<String, OverTimeData<Integer, Double>> fitness_over_time_per_part = new HashMap<>();

        String part_name = null;
        boolean in_run = false;
        Integer ea_max_iters = null;
        ArrayList<Integer> fitness_over_time_xs = new ArrayList<>();
        ArrayList<Double> fitness_over_time_ys = new ArrayList<>();
        ArrayList<Integer> factors_over_time_xs = new ArrayList<>();
        ArrayList<Integer> factors_over_time_ys = new ArrayList<>();
        int current_iter_number = 0;
        Double prev_fitness = null;
        Integer prev_factors = null;
        Integer ea_line_max_iters = null;

        for (Iterator<String> it = reader.lines().iterator(); it.hasNext(); ) {
            String line = it.next();

            if (line.startsWith("Final")) {
                if (!in_run) {
                    throw new Exception(String.format("Malformed file %s", flname));
                }
                in_run = false;

                Matcher matches = this.final_matcher.matcher(line);
                matches.find();
                int factors = Integer.parseInt(matches.group(2));
                double fitness = Double.parseDouble(matches.group(1));

                if (part_name == null) {
                    throw new Exception("Part name is none");
                }

                total_factors += factors;
                total_fitness += fitness;

                /* don't include the final values, the line in the file indicates that it was the last order which was an improvement
                but the line itself isn't an improvement, it happened before this */
            } else if (line.startsWith("#Part: ")) {
                part_name = line.substring("#Part: ".length());
            } else if (line.startsWith("*")) {
                // repeat last value
                current_iter_number += Integer.parseInt(line.substring(1));
            } else if (line.startsWith("#*")) {
                /*
                    these are the final times we did not improve the very last improvement. We can safely ignore these here
				    since the padding to match the total expected ea iters happens later
				    but these are actual times we tried to improve, not like the case where we stop early and have less data which needs to be padded

				    pad the remaining iters so that the over time is consistent
                 */

                int missing_iters = Integer.parseInt(line.substring(2));
                current_iter_number += missing_iters;
                fitness_over_time_ys.add(prev_fitness);
                fitness_over_time_xs.add(ea_max_iters);
                factors_over_time_ys.add(prev_factors);
                factors_over_time_xs.add(ea_max_iters);
            } else if (line.startsWith("#Note: ") || line.startsWith("#Sparse")) {
                continue;
            } else if (line.startsWith("#EA")) {
                if (in_run) {
                    throw new Exception(String.format("Malformed file %s", flname));
                }
                in_run = true;

                Matcher ea_line_matches = ea_begin_line_matcher.matcher(line);
                ea_line_matches.find();
                ea_max_iters = Integer.parseInt(ea_line_matches.group(4));
                ea_line_max_iters = ea_max_iters;
            } else if (line.startsWith("#")) {
                System.err.printf("Skipped line %s%n", line);
            } else if (line.startsWith("Total")) {
                Matcher total_line_matches = total_line_matcher.matcher(line);
                total_line_matches.find();
                int total_iters = Integer.parseInt(total_line_matches.group(1));

                if (ea_max_iters == null) {
                    throw new Exception(String.format("Missing max iters in %s", flname));
                }
                if (total_iters > ea_max_iters) {
                    throw new Exception(String.format("Malformed iters in %s, %d > %d", flname, total_iters, ea_max_iters));
                }

                if (current_iter_number <= ea_max_iters) {
                    // pad the remaining iters so that the over time is consistent

                    //int missing_iters = ea_max_iters - current_iter_number;
                    fitness_over_time_ys.add(prev_fitness);
                    fitness_over_time_xs.add(ea_max_iters);
                    factors_over_time_ys.add(prev_factors);
                    factors_over_time_xs.add(ea_max_iters);
                }

                factors_over_time_per_part.put(part_name, new OverTimeData<>(factors_over_time_xs, factors_over_time_ys));
                fitness_over_time_per_part.put(part_name, new OverTimeData<>(fitness_over_time_xs, fitness_over_time_ys));

                fitness_over_time_xs = new ArrayList<>();
                fitness_over_time_ys = new ArrayList<>();
                factors_over_time_xs = new ArrayList<>();
                factors_over_time_ys = new ArrayList<>();
                prev_fitness = null;
                prev_factors = null;

                ea_max_iters = null;
                part_name = null;
                current_iter_number = 0;

                //ea_line_max_iters = null;
            } else {
                // this is a line in the format: M,T,D,A,C,Y,E,F,H,K,L,N,I,P,Q,S,G,V,W,R:1.000000,factors=2

                Matcher matches = mut_matcher.matcher(line);
                matches.find();
                double fitness = Double.parseDouble(matches.group(1));
                int factors = Integer.parseInt(matches.group(2));
                prev_fitness = fitness;
                prev_factors = factors;

                fitness_over_time_ys.add(fitness);
                factors_over_time_ys.add(factors);
                fitness_over_time_xs.add(current_iter_number);
                factors_over_time_xs.add(current_iter_number);

                current_iter_number += 1;
            }
        }

        return new ParseResult(total_factors, total_fitness, factors_over_time_per_part, fitness_over_time_per_part, ea_line_max_iters, flname);
    }
}
