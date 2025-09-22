package ea;

import duval.Bytes;
import ea.fitness.FitnessFunction;
import ea.fitness.FitnessResult;
import ea.mutation.Mutation;

import java.util.ArrayList;
import java.util.concurrent.Callable;

public class EA {
    private final Mutation<Byte> mutation;
    private final FitnessFunction<Byte> fitnessFunction;

    public EA(Mutation<Byte> mutation, FitnessFunction<Byte> fitnessFunction) {
        this.mutation = mutation;
        this.fitnessFunction = fitnessFunction;
    }

    // cannot use records in java 11
    public static final class Result {
        public final ArrayList<Byte> order;
        public final Double fitness;
        public final int iters;
        public final ArrayList<OverTimeData> overTimeData;
        public final long time_ns;
        public final int factors;

        public Result (ArrayList<Byte> order, Double fitness, int iters, ArrayList<OverTimeData> overTimeData,
                       long time_ns, int factors) {
            this.order = order;
            this.fitness = fitness;
            this.iters = iters;
            this.overTimeData = overTimeData;
            this.time_ns = time_ns;
            this.factors = factors;
        }
    }

    public static class OverTimeData {
        public final ArrayList<Byte> order;
        public final FitnessResult fitness;
        public final int prev_non_improved_iters;
        public final boolean is_final;
        public final boolean fully_exhausted_search_space;

        /**
         * @param prev_non_improved_iters         The number of times the previous fitness result was not improved on before
         *                                        finding this ordering with a better fitness
         */
        public OverTimeData (ArrayList<Byte> order, FitnessResult fitness, int prev_non_improved_iters,
                             boolean is_final,
                             boolean fully_exhausted_search_space) {
            this.order = order;
            this.fitness = fitness;
            this.prev_non_improved_iters = prev_non_improved_iters;
            this.is_final = is_final;
            this.fully_exhausted_search_space = fully_exhausted_search_space;
        }

    }

    public Result run(int iteration_max, ArrayList<Byte> order, Callable<Integer> k_provider) {
        ArrayList<Byte> cloned_order = new ArrayList<>(order);
        FitnessResult cloned_fitness_result = fitnessFunction.evaluate(cloned_order);
        String current_ordering = Bytes.byteToRepresentableHex(cloned_order);

        //System.err.printf(String.format("Search space size %d! (%f)\n", cloned_order.size(), search_space_size));

        int times_not_improved = 0;
        ArrayList<OverTimeData> overTimeData = new ArrayList<>();
        overTimeData.add(new OverTimeData(cloned_order, cloned_fitness_result, 0, false, false));
        long timerStart = System.nanoTime();

        boolean exit_exploring = false;
        int iters = 0;
        for (; iters < iteration_max; iters++) {
            int k = 0;
            try {
                // the poisson distribution gives 0 as the value 1/3 of the time
                while (k == 0) {
                    k = k_provider.call();
                }
                //System.out.println(k);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }

            ArrayList<Byte> new_order = new ArrayList<>(cloned_order);
            for (int i = 0; i < k; i++) {
                new_order = mutation.mutate(new_order);
            }

            FitnessResult new_fitness = fitnessFunction.evaluate(new_order);

            // balancing fitness returns null to disallow 1 long factor
            if (new_fitness.fitness == null) {
                continue;
            }

            String new_order_str = Bytes.byteToRepresentableHex(new_order);
            if ((cloned_fitness_result.fitness == null || new_fitness.fitness <= cloned_fitness_result.fitness) &&
                    !current_ordering.equals(new_order_str)) {
                cloned_fitness_result = new_fitness;
                cloned_order = new_order;
                current_ordering = new_order_str;

                overTimeData.add(new OverTimeData(cloned_order, cloned_fitness_result, times_not_improved, false,
                        false));
                times_not_improved = 0;

                if (fitnessFunction.early_stop(cloned_fitness_result)) {
                    break;
                }
            } else {
                times_not_improved += 1;
            }
        }

        if (times_not_improved > 0) {
            overTimeData.add(new OverTimeData(null, null, times_not_improved, true, exit_exploring));
        }

        long timerEnd = System.nanoTime();

        return new Result(cloned_order, cloned_fitness_result.fitness, iters, overTimeData, timerEnd - timerStart, cloned_fitness_result.factoring_size);
    }
}
