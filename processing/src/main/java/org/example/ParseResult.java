package org.example;

import java.util.HashMap;

public class ParseResult {
    public final int total_factors;
    public final double total_fitness;
    public final HashMap<String, OverTimeData<Integer, Integer>> factors_over_time_per_part;
    public final HashMap<String, OverTimeData<Integer, Double>> fitness_over_time_per_part;
    public final Integer ea_line_max_iters;
    public final String flname;

    public ParseResult(int totalFactors, double totalFitness, HashMap<String, OverTimeData<Integer, Integer>> factorsOverTimePerPart, HashMap<String, OverTimeData<Integer, Double>> fitnessOverTimePerPart, Integer eaLineMaxIters, String flname) {
        this.total_factors = totalFactors;
        this.total_fitness = totalFitness;
        this.factors_over_time_per_part = factorsOverTimePerPart;
        this.fitness_over_time_per_part = fitnessOverTimePerPart;
        this.ea_line_max_iters = eaLineMaxIters;
        this.flname = flname;
    }
}
