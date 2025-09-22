package ea.fitness;

import duval.Bytes;

import java.util.ArrayList;

public abstract class FitnessFunction<T> {
    public static Bytes bytes;

    public FitnessFunction(Bytes bytes) {
        FitnessFunction.bytes = bytes;
    }

    public abstract FitnessResult evaluate(ArrayList<T> order);
    public abstract boolean early_stop(FitnessResult result);
}
