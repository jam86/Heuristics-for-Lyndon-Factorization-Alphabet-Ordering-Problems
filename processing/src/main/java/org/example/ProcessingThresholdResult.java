package org.example;

import java.util.ArrayList;
import java.util.HashMap;

public class ProcessingThresholdResult {
    public final HashMap<String, ArrayList<Double>> fitness_at_threshold;
    public final HashMap<String, ArrayList<Integer>> time_to_threshold;
    public final ArrayList<Double> final_values;

    public ProcessingThresholdResult(ArrayList<Double> finalValues, HashMap<String, ArrayList<Integer>> timeToThresholdData, HashMap<String, ArrayList<Double>> fitnessAtThresholdData) {
        this.final_values = finalValues;
        this.time_to_threshold = timeToThresholdData;
        this.fitness_at_threshold = fitnessAtThresholdData;
    }

    public void combine(ProcessingThresholdResult result) {
        this.final_values.addAll(result.final_values);
        for (String key : result.time_to_threshold.keySet()) {
            this.time_to_threshold.get(key).addAll(result.time_to_threshold.get(key));
        }
        for (String key : result.fitness_at_threshold.keySet()) {
            this.fitness_at_threshold.get(key).addAll(result.fitness_at_threshold.get(key));
        }
    }
}
