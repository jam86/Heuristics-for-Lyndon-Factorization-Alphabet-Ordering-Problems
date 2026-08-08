package org.example;

import java.util.*;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;

public class ProcessThresholdJob implements Runnable, Comparable<ProcessThresholdJob> {
    public final int seq;
    private final ParseResult result_input;
    public boolean completed;
    private Future<?> future;
    private ProcessingThresholdResult result;

    final static double[] threshold_percents = {1, 0.99, 0.90};

    public ProcessThresholdJob(ParseResult result, int seq) {
        this.result_input = result;
        this.seq = seq;
        this.completed = false;
    }

    @Override
    public void run() {
        HashMap<String, OverTimeData<Integer, Double>> input_data = this.result_input.fitness_over_time_per_part;

        ArrayList<Double> final_values = new ArrayList<>();
        HashMap<String, ArrayList<Integer>> time_to_threshold_data = new HashMap<>();
        HashMap<String, ArrayList<Double>> fitness_at_threshold_data = new HashMap<>();

        for (Iterator<String> iter = input_data.keySet().stream().sorted().iterator(); iter.hasNext(); ) {
            String part_name = iter.next();
            OverTimeData<Integer, Double> part_data = input_data.get(part_name);

            Double final_val = part_data.ys.get(part_data.ys.size() - 1);
            Double initial_val = part_data.ys.get(0);
            final_values.add(final_val);

            for (PrimitiveIterator.OfDouble it = Arrays.stream(threshold_percents).iterator(); it.hasNext(); ) {
                get_thresholded_value(it.next(), initial_val, final_val, part_data, time_to_threshold_data, fitness_at_threshold_data);
            }
        }

        this.result = new ProcessingThresholdResult(final_values, time_to_threshold_data, fitness_at_threshold_data);

        this.completed = true;
        System.gc();
    }

    private static void get_thresholded_value(double threshold_percent, Double initial_val, Double final_val, OverTimeData<Integer, Double> part_data, HashMap<String, ArrayList<Integer>> time_to_threshold_data, HashMap<String, ArrayList<Double>> fitness_at_threshold_data) {
        double threshold_val = initial_val - ((initial_val - final_val) * threshold_percent);

        Integer time_to_threshold = null;
        Double fitness_at_threshold = null;
        for (int i = 0; i < part_data.xs.size(); i++) {
            if (part_data.ys.get(i) <= threshold_val) {
                if (threshold_percent != 1) {
                    time_to_threshold = part_data.xs.get(i);
                }
                fitness_at_threshold = part_data.ys.get(i);
                break;
            }
        }

        String key = String.format("time %f", threshold_percent * 100);
        if (!time_to_threshold_data.containsKey(key)) {
            time_to_threshold_data.put(key, new ArrayList<>());
            fitness_at_threshold_data.put(key, new ArrayList<>());
        }
        time_to_threshold_data.get(key).add(time_to_threshold);
        fitness_at_threshold_data.get(key).add(fitness_at_threshold);
    }

    @Override
    public int compareTo(ProcessThresholdJob other) {
        return Integer.compare(this.seq, other.seq);
    }

    public void setFuture(Future<?> future) {
        this.future = future;
    }

    public void futureGet() throws ExecutionException, InterruptedException {
        future.get();
    }

    public ProcessingThresholdResult get_result() {
        return this.result;
    }

    public ParseResult get_parse_result() {
        return this.result_input;
    }
}
