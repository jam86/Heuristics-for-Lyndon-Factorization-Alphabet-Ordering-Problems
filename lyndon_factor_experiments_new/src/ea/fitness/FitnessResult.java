package ea.fitness;

// cannot use records in java 11
public final class FitnessResult {
    public final Double fitness;
    public final int factoring_size;

    public FitnessResult(Double fitness, int factoring_size) {
        this.fitness = fitness;
        this.factoring_size = factoring_size;
    }
}
