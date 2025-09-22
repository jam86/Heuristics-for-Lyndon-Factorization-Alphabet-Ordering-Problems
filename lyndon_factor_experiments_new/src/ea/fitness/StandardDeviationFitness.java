package ea.fitness;

import duval.Bytes;
import duval.Duval;

import java.util.ArrayList;

public class StandardDeviationFitness extends FitnessFunction<Byte> {
    public StandardDeviationFitness(Bytes bytes) {
        super(bytes);
    }

    @Override
    public FitnessResult evaluate(ArrayList<Byte> order) {
        double mean_temp = 0;

        ArrayList<Bytes> factors = (new Duval()).factor(order, bytes);

        if (factors.size() < 2) {
            return new FitnessResult(null, factors.size());
        }

        for (Bytes bs : factors) {
            mean_temp += bs.length();
        }
        mean_temp /= factors.size();

        double stdev_temp = 0;
        for (Bytes bs : factors) {
            stdev_temp += Math.pow(mean_temp - bs.length(), 2);
        }
        stdev_temp /= factors.size();

        return new FitnessResult(stdev_temp, factors.size());
    }

    @Override
    public boolean early_stop(FitnessResult result) {
        return result.fitness == 0;
    }
}
