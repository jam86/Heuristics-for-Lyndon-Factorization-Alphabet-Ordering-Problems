package ea.mutation;

import duval.Bytes;
import support.RandomHelper;

import java.util.ArrayList;
import java.util.Collections;

public class ScrambleMutation extends Mutation<Byte> {
    public ScrambleMutation(Bytes text) {
        super(text);
    }

    public ArrayList<Byte> mutate(ArrayList<Byte> order) {
        // do a scramble ea.mutation
        // choose 2 positions and randomise the positions between them
        int pos0 = RandomHelper.get().nextInt(order.size());
        int pos1 = pos0;
        while(pos1 == pos0) {
            pos1 = RandomHelper.get().nextInt(order.size());
        }

        ArrayList<Byte> tempChars = new ArrayList<>();
        for (int i = Math.min(pos0, pos1); i < Math.max(pos0, pos1); i++) {
            tempChars.add(order.get(i));
        }
        Collections.shuffle(tempChars, RandomHelper.get());

        for (int i = 0; i < tempChars.size(); i++) {
            order.set(i + Math.min(pos0, pos1), tempChars.get(i));
        }

        return order;
    }
}
