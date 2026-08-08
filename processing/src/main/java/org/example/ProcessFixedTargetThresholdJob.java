package org.example;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;

class ProcessFixedTargetThresholdJob implements Runnable, Comparable<ProcessFixedTargetThresholdJob> {
    private final int seq;
    private final ParseResult result_input;
    private final String flname_name;
    private final double[] threshold_percents;
    private final Double smallest_value;
    private final Double largest_value;
    public boolean completed;
    private Future<?> future;
    private ProcessingFixedTargetThresholdResult result;

    public ProcessFixedTargetThresholdJob(ParseResult result, int seq, String flname_name, double[] threshold_percents,
                                          Double smallest_value, Double largest_value) {
        this.result_input = result;
        this.seq = seq;
        this.completed = false;
        this.flname_name = flname_name;
        this.threshold_percents = threshold_percents;
        this.smallest_value = smallest_value;
        this.largest_value = largest_value;
    }

    @Override
    public void run() {
        HashMap<String, OverTimeData<Integer, Double>> input_data = this.result_input.fitness_over_time_per_part;

        ArrayList<Double> final_values = new ArrayList<>();
        HashMap<String, ArrayList<Integer>> time_to_threshold_data = new HashMap<>();
        HashMap<String, ArrayList<Double>> fitness_at_threshold_data = new HashMap<>();

        double[] thresholds = new double[this.threshold_percents.length];
        for (int i = 0; i < this.threshold_percents.length; i++) {
            double thresholdPercent = this.threshold_percents[i];
            thresholds[i] = largest_value * thresholdPercent;
        }

        for (Iterator<String> it = input_data.keySet().stream().sorted().iterator(); it.hasNext(); ) {
            String part_name = it.next();
            OverTimeData<Integer, Double> part_data = input_data.get(part_name);

            Double final_val = part_data.ys.get(part_data.ys.size() - 1);
            final_values.add(final_val);

            for (int j = 0, thresholdsLength = thresholds.length; j < thresholdsLength; j++) {
                double threshold = thresholds[j];
                Integer time_to_threshold = null;
                Double fitness_at_threshold = null;
                for (int i = 0; i < part_data.xs.size(); i++) {
                    // doubles do not work here with ==
                    // if equal compare returns 0, a < b returns -1, so check if <1 to do <=
                    if (part_data.ys.get(i).compareTo(threshold) < 1) {
                        time_to_threshold = part_data.xs.get(i);
                        fitness_at_threshold = part_data.ys.get(i);
                        break;
                    }
                }

                // some of the runs will not achieve a fitness less than the worst since they are actually the worst one
                String key = String.format("time %f", this.threshold_percents[j] * 100);
                if (!time_to_threshold_data.containsKey(key)) {
                    time_to_threshold_data.put(key, new ArrayList<>());
                    fitness_at_threshold_data.put(key, new ArrayList<>());
                }

                time_to_threshold_data.get(key).add(time_to_threshold);
                fitness_at_threshold_data.get(key).add(fitness_at_threshold);
            }
        }

        this.result = new ProcessingFixedTargetThresholdResult(final_values, time_to_threshold_data, fitness_at_threshold_data);

        this.completed = true;
        System.gc();
    }

    @Override
    public int compareTo(ProcessFixedTargetThresholdJob other) {
        return Integer.compare(this.seq, other.seq);
    }

    public void setFuture(Future<?> future) {
        this.future = future;
    }

    public void futureGet() throws ExecutionException, InterruptedException {
        future.get();
    }

    public ProcessingFixedTargetThresholdResult get_result() {
        return this.result;
    }

    public ParseResult get_parse_result() {
        return this.result_input;
    }
}
