package duval;

import java.util.*;

public class FlexiDuval {
    public static final class Result {
        public final Ordering ordering;
        public final ArrayList<Bytes> factors;

        public Result (Ordering ordering, ArrayList<Bytes> factors) {
            this.ordering = ordering;
            this.factors = factors;
        }
    }

    public static Result factor(Bytes text) {
        Ordering ordering = new Ordering();
        return factor(text, ordering);
    }

    public static Result factor(Bytes text, Ordering ordering) {
        ArrayList<Bytes> factors = new ArrayList<>();

        int h = 0;
        int n = text.length();
        while (h < n) {
            int i = h;
            int j = h + 1;

            //System.out.println("j < n: " + j + " < " + n + " NA ji? " + text.charAt(j) + text.charAt(i) + ": " + ordering.isNotAssigned(text.charAt(j), text.charAt(i)) + ", i<j?" + ordering.isLessThan(text.charAt(i), text.charAt(j)));
            while(j < n && (ordering.isNotAssigned(text.get(j), text.get(i)) || ordering.isLessThan(text.get(i), text.get(j)) || Objects.equals(text.get(i), text.get(j)))) {
                //System.out.println("j < n: " + j + " < " + n + " NA ji? " + text.charAt(j) + text.charAt(i) + ": " + ordering.isNotAssigned(text.charAt(j), text.charAt(i)) + ", i<j?" + ordering.isLessThan(text.charAt(i), text.charAt(j)));
                byte wi = text.get(i);
                byte wj = text.get(j);
                //System.out.println("ij: " + wi + wj + ", NA ji?" + ordering.isNotAssigned(wj, wi));
                if (wi != wj && ordering.isNotAssigned(wj, wi)) {
                    ordering.assign(wi, wj);
                    //System.out.println("Assigned wi<wj" + wi+wj + " , i=h=" + h);
                    i = h;
                } else {
                    //System.out.println("wi<wj? " + ordering.isLessThan(wi, wj));
                    if (ordering.isLessThan(wi, wj)) {
                        i = h;
                        //System.out.println("i=h="+h);
                    } else {
                        i += 1;
                        //System.out.println("i+1="+i);
                    }
                }
                j += 1;
                //System.out.println("j+1="+j);
            }
            do {
                factors.add(text.slice(h, h + (j - i)));
                //System.out.println(text.substring(h, h + (j - i)));
                h += (j - i);
            } while (h < i);
        }

        return new Result(ordering, factors);
    }
}
