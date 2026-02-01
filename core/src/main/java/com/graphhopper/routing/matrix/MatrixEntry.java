package com.graphhopper.routing.matrix;

import com.graphhopper.util.EdgeIterator;


public class MatrixEntry implements Comparable<MatrixEntry> {

    public int edge;
    public int adjNode;
    public double weight;
    public double distance;
    public long time;
    public int incEdge;

    public MatrixEntry(int node, double weight, long time, double distance) {
        this(EdgeIterator.NO_EDGE,EdgeIterator.NO_EDGE, node, weight,time,distance);
    }

    public MatrixEntry(int edge, int incEdge,int adjNode, double weight, long time, double distance) {
        this.edge = edge;
        this.adjNode = adjNode;
        this.weight = weight;
        this.time = time;
        this.distance = distance;
        this.incEdge = incEdge;
    }

    public double getWeightOfVisitedPath() {
        return weight;
    }

    @Override
    public String toString() {
        return adjNode + " (" + edge + ") weight: " + weight + ", incEdge: " + incEdge + " time: " + time + " distance :" + distance;
    }

    @Override
    public int compareTo(MatrixEntry o) {

        if (weight < o.weight)
            return -1;

        // assumption no NaN and no -0
        return weight > o.weight ? 1 : 0;
    }
}
