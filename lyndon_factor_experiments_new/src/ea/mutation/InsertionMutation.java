package ea.mutation;

import duval.Bytes;
import support.RandomHelper;

import java.util.ArrayList;

public class InsertionMutation extends Mutation<Byte> {
    public InsertionMutation(Bytes text) {
        super(text);
    }

    public ArrayList<Byte> mutate(ArrayList<Byte> order) {
        // do an insertion ea.mutation
        // choose 2 positions and insert the character at pos0 at pos1, shifting other characters
        int pos0 = RandomHelper.get().nextInt(order.size());
        int pos1 = pos0;
        while(pos1 == pos0) {
            pos1 = RandomHelper.get().nextInt(order.size());
        }

        Byte tempCharacter = order.remove(pos0);
        order.add(pos1, tempCharacter);

        return order;
    }
}
