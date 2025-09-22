package support;

import duval.Bytes;

import java.util.*;

public class AlphabetOrderingProvider {
    public static ArrayList<Byte> ordering_ascii(Bytes text) {
        SortedSet<Byte> alphabet = new TreeSet<>();

        for (Byte b : text) {
            alphabet.add(b);
        }

        return new ArrayList<>(alphabet);
    }

    /**
     *
     * @param freqs
     * @param reverse - makes the ordering largest freq first
     * @return
     */
    public static ArrayList<Byte> ordering_freq(HashMap<Byte, Integer> freqs, boolean reverse) {
        ArrayList<Byte> alphabet = new ArrayList<>(freqs.keySet());

        alphabet.sort(Comparator.comparing(freqs::get));
        if (reverse) {
            alphabet.sort((aByte, t1) -> {
                int x = freqs.get(aByte).compareTo(freqs.get(t1));
                if (x == 0) {
                    return 0;
                }
                return -x;
            });
        }

        return alphabet;
    }
}
