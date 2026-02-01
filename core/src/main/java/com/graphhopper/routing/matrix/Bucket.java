package com.graphhopper.routing.matrix;

import java.util.Objects;

public class Bucket {

    public double weight;
    public double distance;
    public double time;
    public int idx;



    public Bucket(double weight, double time, double distance, int idx) {
        this.weight = weight;
        this.time = time;
        this.distance = distance;
        this.idx = idx;
    }

    @Override
    public String toString() {
        return "BucketEntry{" +
                "weight=" + weight +
                ", distance=" + distance +
                ", time=" + time +
                ", idx=" + idx +
                '}';
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Bucket that = (Bucket) o;
        return idx == that.idx;
    }

    @Override
    public int hashCode() {
        return Objects.hash(idx);
    }
}
