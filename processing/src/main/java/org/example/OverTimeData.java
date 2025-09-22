package org.example;

import java.util.ArrayList;

public class OverTimeData<T, U> {
    public ArrayList<T> xs;
    public ArrayList<U> ys;

    public OverTimeData(ArrayList<T> xs, ArrayList<U> ys) {
        this.xs = xs;
        this.ys = ys;
    }
}
