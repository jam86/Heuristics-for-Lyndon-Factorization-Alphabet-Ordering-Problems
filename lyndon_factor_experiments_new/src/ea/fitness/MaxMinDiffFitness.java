package ea.fitness;

import duval.Bytes;
import duval.Duval;

import java.util.ArrayList;
import java.util.Comparator;

public class MaxMinDiffFitness extends FitnessFunction<Byte> {
    public MaxMinDiffFitness(Bytes bytes) {
        super(bytes);
    }

    @Override
    public FitnessResult evaluate(ArrayList<Byte> order) {
        ArrayList<Bytes> result = (new Duval()).factor(order, bytes);
        if (result.size() < 2) {
            return new FitnessResult(null, result.size());
        }
        result.sort(Comparator.comparingInt(Bytes::length));

        return new FitnessResult(
                (double) (result.get(result.size() - 1).length() - result.get(0).length()),
                result.size()
        );
    }

    @Override
    public boolean early_stop(FitnessResult result) {
        return result.fitness == 0;
    }
}
