package ea.mutation;

import duval.Bytes;
import support.RandomHelper;

import java.util.ArrayList;

public class SwapMutation extends Mutation<Byte> {
    public SwapMutation(Bytes text) {
        super(text);
    }

    public ArrayList<Byte> mutate(ArrayList<Byte> order) {
        // do a swap ea.mutation
        int pos0 = RandomHelper.get().nextInt(order.size());
        int pos1 = pos0;
        while(pos1 == pos0) {
            pos1 = RandomHelper.get().nextInt(order.size());
        }

        Byte temp = order.get(pos0);
        order.set(pos0, order.get(pos1));
        order.set(pos1, temp);

        return order;
    }
}
