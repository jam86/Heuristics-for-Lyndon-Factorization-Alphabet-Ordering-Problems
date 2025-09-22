package support;

import java.util.Random;

public class RandomHelper {
    private static Random random = null;

    public static Random get() {
        if (RandomHelper.random == null) {
            RandomHelper.random = new Random();
        }
        return RandomHelper.random;
    }
}
