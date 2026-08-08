package org.example;

import java.util.ArrayList;
import java.util.HashMap;

class ProcessingFixedTargetThresholdResult {
    public final HashMap<String, ArrayList<Double>> fitness_at_threshold;
    public final HashMap<String, ArrayList<Integer>> time_to_threshold;
    public final ArrayList<Double> final_values;

    public ProcessingFixedTargetThresholdResult(ArrayList<Double> finalValues, HashMap<String, ArrayList<Integer>> timeToThresholdData, HashMap<String, ArrayList<Double>> fitnessAtThresholdData) {
        this.final_values = finalValues;
        this.time_to_threshold = timeToThresholdData;
        this.fitness_at_threshold = fitnessAtThresholdData;
    }

    public void combine(ProcessingFixedTargetThresholdResult result) {
        // all seeds are combined into this object
        this.final_values.addAll(result.final_values);
//        this.time_to_threshold.addAll(result.time_to_threshold);
//        this.fitness_at_threshold.addAll(result.fitness_at_threshold);

        this.final_values.addAll(result.final_values);
        for (String key : result.time_to_threshold.keySet()) {
            this.time_to_threshold.get(key).addAll(result.time_to_threshold.get(key));
        }
        for (String key : result.fitness_at_threshold.keySet()) {
            this.fitness_at_threshold.get(key).addAll(result.fitness_at_threshold.get(key));
        }
    }
}
