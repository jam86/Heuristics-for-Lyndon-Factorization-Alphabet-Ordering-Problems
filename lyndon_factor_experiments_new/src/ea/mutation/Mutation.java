package ea.mutation;

import duval.Bytes;

import java.util.ArrayList;

public class Mutation<T> {
    final Bytes text;

    public Mutation (Bytes text) {
        this.text = text;
    }

    public ArrayList<T> mutate(ArrayList<T> order) {
        return null;
    }
}
