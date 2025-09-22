package org.example;

import java.util.ArrayList;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;

class ProcessOverTimeTimestepSubJob<T extends Number> implements Runnable, Comparable<ProcessOverTimeTimestepSubJob<T>> {
    private final int seq;
    private final String flname;

    private Integer start_index;
    private final OverTimeData<Integer, T> part_data;
    private final ProcessOverTimeJob.PartitionRange x_range;
    public final int result_id;

    public boolean completed;
    public String part_name;

    private Future<?> future;
    private int return_x;
    private final ArrayList<Double> return_ys;

    public ProcessOverTimeTimestepSubJob(int start_index, OverTimeData<Integer, T> part_data,
                                         ProcessOverTimeJob.PartitionRange range, String part_name, int seq,
                                         int result_id, String flname) {
        this.start_index = start_index;
        this.part_data = part_data;
        this.x_range = range;
        this.part_name = part_name;
        this.result_id = result_id;
        this.return_ys = new ArrayList<>();
        this.flname = flname;

        this.seq = seq;
        this.completed = false;
    }

    Integer find_value_at_timestep(ArrayList<Integer> xs, ArrayList<T> ys, Integer timestep, Integer start_index) {
        for (int i = start_index; i < xs.size(); i++) {
            Integer x = xs.get(i);
            if (x.equals(timestep)) {
                this.return_ys.add(ys.get(i).doubleValue());
                start_index = i;
                return start_index;
            }
            if (x > timestep) {
                if (i == 0) {
                    throw new RuntimeException("xs formatting error");
                }

                Integer prev_x = xs.get(i - 1);
                if (prev_x > timestep) {
                    throw new RuntimeException("timestep error");
                }

                // this is the case where the y did not improve and we are still in the non improved section, same as the last value of y
                //return new Timestep(ys.get(i - 1), i - 1);
                return_ys.add(ys.get(i - 1).doubleValue());
                start_index = i - 1;
                return start_index;
            }
        }
        throw new RuntimeException(String.format("missing timestep, %d/%d %d \n%s, %s", xs.size(), start_index, timestep, this.flname, this.part_name));
    }

    @Override
    public void run() {
        for (int i = this.x_range.begin; i < this.x_range.end; i++) {
            start_index = this.find_value_at_timestep(part_data.xs, part_data.ys, i, start_index);
        }
        this.return_x = start_index;

        this.completed = true;
    }

    @Override
    public int compareTo(ProcessOverTimeTimestepSubJob other) {
        return Integer.compare(this.seq, other.seq);
    }

    public void setFuture(Future<?> future) {
        this.future = future;
    }

    public void futureGet() throws ExecutionException, InterruptedException {
        future.get();
    }

    public int get_result_x() {
        return this.return_x;
    }

    public ArrayList<Double> get_result_y() {
        return this.return_ys;
    }
}
