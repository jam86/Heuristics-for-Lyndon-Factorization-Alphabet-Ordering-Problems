package org.example;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.PriorityQueue;
import java.util.concurrent.AbstractExecutorService;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.stream.Collectors;

class ProcessOverTimeJob implements Runnable, Comparable<ProcessOverTimeJob> {
    final int seq;
    private final ParseResult[] results_input;
    private final boolean should_process_final_only;
    public boolean completed;

    private Future<?> future;
    private ProcessOverTimeResult result_fitness;
    private ProcessOverTimeResult result_factors;
    private final AbstractExecutorService thread_pool;

    public ProcessOverTimeJob(ParseResult[] results, int seq, AbstractExecutorService thread_pool, boolean should_process_final_only) {
        // results for all seeds
        this.results_input = results;
        this.seq = seq;
        this.thread_pool = thread_pool;
        this.completed = false;
        this.should_process_final_only = should_process_final_only;
    }

    private <T extends Number> void get_ys_for_all_seeds(HashMap<String, OverTimeData<Integer, T>> input,
                                                         HashMap<String, Integer> part_start_indexes,
                                                         PartitionRange range, HashMap<String, double[]> ys_for_all_seeds,
                                                         int result_id, int partition_size, String flname) {
        PriorityQueue<ProcessOverTimeTimestepSubJob<T>> jobs = new PriorityQueue<>();
        int part_seq = 0;

        for (String part_name : input.keySet()) {
            OverTimeData<Integer, T> part_data = input.get(part_name);
            if (!part_start_indexes.containsKey(part_name)) {
                part_start_indexes.put(part_name, 0);
            }
            Integer start_index = part_start_indexes.get(part_name);

            ProcessOverTimeTimestepSubJob<T> job = new ProcessOverTimeTimestepSubJob<>(start_index, part_data, range,
                    part_name, part_seq, result_id, flname);
            part_seq += 1;
            jobs.add(job);
            job.setFuture(this.thread_pool.submit(job));
        }

        while (!jobs.isEmpty()) {
            assert jobs.peek() != null;
            try {
                jobs.peek().futureGet();
            } catch (ExecutionException | InterruptedException e) {
                throw new RuntimeException(e);
            }
            assert jobs.peek() != null;
            if (jobs.peek().completed) {
                ProcessOverTimeTimestepSubJob<T> job = jobs.remove();

                part_start_indexes.put(job.part_name, job.get_result_x());


                ArrayList<Double> ys = job.get_result_y();
                int sz = ys.size();
                double[] part_vals = ys_for_all_seeds.get(job.part_name);
                for (int i = 0; i < sz; i++) {
                    part_vals[(job.result_id * partition_size) + i] = ys.get(i);
                }
                ys_for_all_seeds.put(job.part_name, part_vals);
            }
        }
        System.gc();
    }

    static class PartitionRange {
        int begin;
        int end;

        public PartitionRange(int begin, int end) {
            this.begin = begin;
            this.end = end;
        }
    }

    @Override
    public void run() {
        int max_iters = this.results_input[0].ea_line_max_iters + 1; // this is a number of iters and we index from 0, we must include 50,000
        int max_parts = this.results_input[0].fitness_over_time_per_part.size();

        ArrayList<HashMap<String, Integer>> part_start_indexes_per_seed_fitness = new ArrayList<>();
        ArrayList<HashMap<String, Integer>> part_start_indexes_per_seed_factors = new ArrayList<>();
        int partition_size = 5000;
        HashMap<String, double[]> ys_for_all_seeds_fitness = new HashMap<>();
        HashMap<String, double[]> ys_for_all_seeds_factors = new HashMap<>();
        for (String k : this.results_input[0].fitness_over_time_per_part.keySet()) {
            ys_for_all_seeds_fitness.put(k, new double[this.results_input.length * partition_size]);
            ys_for_all_seeds_factors.put(k, new double[this.results_input.length * partition_size]);
        }
        ProcessOverTimeResult overTimeResultFitness = new ProcessOverTimeResult(max_iters);
        ProcessOverTimeResult overTimeResultFactors = new ProcessOverTimeResult(max_iters);

        // just expand the results input, as long as it's the only job running and no other sets are then there should be enough memory
        for (int i = 0; i < this.results_input.length; i++) {
            part_start_indexes_per_seed_fitness.add(new HashMap<>());
            part_start_indexes_per_seed_factors.add(new HashMap<>());
        }

        ArrayList<PartitionRange> ranges;
        if (should_process_final_only) {
            ranges = new ArrayList<>();
            ranges.add(new PartitionRange(max_iters - 1, max_iters));
        } else {
            ranges = make_ranges(max_iters, partition_size);
        }
        for (PartitionRange range : ranges) {
            int result_id = 0;
            for (ParseResult parseResult : this.results_input) {
                ///  this function does not return 1 part info, it's all parts expanded
                get_ys_for_all_seeds(parseResult.fitness_over_time_per_part, part_start_indexes_per_seed_fitness.get(result_id),
                        range, ys_for_all_seeds_fitness, result_id, partition_size, parseResult.flname);
                get_ys_for_all_seeds(parseResult.factors_over_time_per_part, part_start_indexes_per_seed_factors.get(result_id),
                        range, ys_for_all_seeds_factors, result_id, partition_size, parseResult.flname);
                result_id += 1;
            }

            double[] ys_fitness = new double[this.results_input.length * max_parts];
            double[] ys_factors = new double[this.results_input.length * max_parts];
            int range_size = range.end - range.begin;
            for (int i = 0; i < range_size; i++) {
                int part_num = 0;
                // we must make sure that each part is in the same order each time so that we can do the stats test on it later as paired
                for (Iterator<String> it = this.results_input[0].fitness_over_time_per_part.keySet().stream().sorted().iterator(); it.hasNext(); ) {
                    String part_name = it.next();
                    // index into the array using (job.result_id * partition_size) + index_x
                    for (int result_num = 0; result_num < this.results_input.length; result_num++) {
                        ys_fitness[(result_num * max_parts) + part_num] = ys_for_all_seeds_fitness.get(part_name)[(result_num * partition_size) + i];
                        ys_factors[(result_num * max_parts) + part_num] = ys_for_all_seeds_factors.get(part_name)[(result_num * partition_size) + i];
                    }
                    part_num += 1;
                }

                // add a list of each fitness/factors number per seed for all parts
                overTimeResultFitness.add_ys(ys_fitness, i + range.begin);
                overTimeResultFactors.add_ys(ys_factors, i + range.begin);
            }
        }

        this.result_fitness = overTimeResultFitness;
        this.result_factors = overTimeResultFactors;
        this.completed = true;
    }

    private ArrayList<PartitionRange> make_ranges(int maxIters, int partition_size) {
        ArrayList<PartitionRange> ranges = new ArrayList<>();
        int iters = 0;
        while (iters < maxIters) {
            int begin = iters;
            iters += partition_size;
            if (iters > maxIters) {
                iters = maxIters;
            }
            ranges.add(new PartitionRange(begin, iters));
        }
        return ranges;
    }

    @Override
    public int compareTo(ProcessOverTimeJob other) {
        return Integer.compare(this.seq, other.seq);
    }

    public void setFuture(Future<?> future) {
        this.future = future;
    }

    public void futureGet() throws ExecutionException, InterruptedException {
        future.get();
    }

    public ProcessOverTimeResult get_fitness_result() {
        return this.result_fitness;
    }

    public ProcessOverTimeResult get_factors_result() {
        return this.result_factors;
    }
}
