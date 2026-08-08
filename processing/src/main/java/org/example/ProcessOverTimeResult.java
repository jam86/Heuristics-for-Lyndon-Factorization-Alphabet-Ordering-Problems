package org.example;

import org.apache.commons.math3.stat.descriptive.DescriptiveStatistics;
import org.apache.commons.math3.stat.descriptive.moment.Mean;
import org.apache.commons.math3.stat.descriptive.moment.StandardDeviation;
import org.apache.commons.math3.stat.descriptive.rank.Median;

import java.util.ArrayList;

public class ProcessOverTimeResult {
    private final Median median;
    private final Mean mean;
    private final StandardDeviation stdev;
    private final int max_iters;

    ArrayList<Double> max_over_time_ys;
    ArrayList<Double> min_over_time_ys;
    ArrayList<Double> mean_over_time_ys;
    ArrayList<Double> stdev_over_time_ys;
    ArrayList<Double> median_over_time_ys;

    ArrayList<Integer> max_over_time_xs;
    ArrayList<Integer> min_over_time_xs;
    ArrayList<Integer> mean_over_time_xs;
    ArrayList<Integer> stdev_over_time_xs;
    ArrayList<Integer> median_over_time_xs;

    ArrayList<Integer> q1_over_time_xs;
    ArrayList<Double> q1_over_time_ys;
    ArrayList<Integer> q3_over_time_xs;
    ArrayList<Double> q3_over_time_ys;

    public ProcessOverTimeResult(int max_iters) {
        this.max_iters = max_iters;
        
        max_over_time_xs = new ArrayList<>();
        max_over_time_ys = new ArrayList<>();

        min_over_time_xs = new ArrayList<>();
        min_over_time_ys = new ArrayList<>();

        mean_over_time_xs = new ArrayList<>();
        mean_over_time_ys = new ArrayList<>();

        stdev_over_time_xs = new ArrayList<>();
        stdev_over_time_ys = new ArrayList<>();

        median_over_time_xs = new ArrayList<>();
        median_over_time_ys = new ArrayList<>();

        q1_over_time_xs = new ArrayList<>();
        q1_over_time_ys = new ArrayList<>();

        q3_over_time_xs = new ArrayList<>();
        q3_over_time_ys = new ArrayList<>();

        this.median = new Median();
        this.mean = new Mean();
        this.stdev = new StandardDeviation();
    }

    public void add_ys(double[] ysForAllSeeds, Integer x) {
        this.store(mean.evaluate(ysForAllSeeds), x, mean_over_time_xs, mean_over_time_ys);
        this.store(median.evaluate(ysForAllSeeds), x, median_over_time_xs, median_over_time_ys);
        this.store(stdev.evaluate(ysForAllSeeds), x, stdev_over_time_xs, stdev_over_time_ys);
        this.store(this.max(ysForAllSeeds), x, max_over_time_xs, max_over_time_ys);
        this.store(this.min(ysForAllSeeds), x, min_over_time_xs, min_over_time_ys);

        DescriptiveStatistics da = new DescriptiveStatistics(ysForAllSeeds);
        this.store(da.getPercentile(25), x, q1_over_time_xs, q1_over_time_ys);
        this.store(da.getPercentile(75), x, q3_over_time_xs, q3_over_time_ys);
    }

    private void store(double y, Integer x, ArrayList<Integer> xs, ArrayList<Double> ys) {
        if (ys.isEmpty() || ys.get(ys.size() - 1) != y) {
            ys.add(y);
            xs.add(x);
        }
    }

    private double max(double [] ys) {
        Double y = null;
        for (double v : ys) {
            if (y == null || y < v) {
                y = v;
            }
        }
        assert y != null;
        return y;
    }

    private double min(double[] ys) {
        Double y = null;
        for (double v : ys) {
            if (y == null || y > v) {
                y = v;
            }
        }
        assert y != null;
        return y;
    }

    public int getMax_iters() {
        return max_iters;
    }
}
