package ea.fitness;

import duval.Bytes;
import duval.Duval;

import java.util.ArrayList;

public class MinFactorFitness extends FitnessFunction<Byte> {
    public MinFactorFitness(Bytes bytes) {
        super(bytes);
    }

    @Override
    public FitnessResult evaluate(ArrayList<Byte> order) {
        ArrayList<Bytes> factors = (new Duval()).factor(order, bytes);

        return new FitnessResult((double) factors.size(), factors.size());
    }

    @Override
    public boolean early_stop(FitnessResult result) {
        return result.fitness == 1;
    }
}
