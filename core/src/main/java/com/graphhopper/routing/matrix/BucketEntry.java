package com.graphhopper.routing.matrix;

public class BucketEntry {

    public double weight;
    public double distance;
    public long time;

    public BucketEntry(double weight, long time, double distance) {
        this.weight = weight;
        this.time = time;
        this.distance = distance;
    }
}
