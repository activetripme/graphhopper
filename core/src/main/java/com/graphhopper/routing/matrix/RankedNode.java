package com.graphhopper.routing.matrix;


public class RankedNode implements Comparable<RankedNode> {

    public int node;
    public int level;
    public boolean noAccessibleNodes;


    public RankedNode(int node, int level, boolean noAccessibleNodes) {
        this.node = node;
        this.level = level;
        this.noAccessibleNodes = noAccessibleNodes;
    }

    @Override
    public int compareTo(RankedNode o) {

        if (level < o.level)
            return -1;

        // assumption no NaN and no -0
        return level > o.level ? 1 : 0;
    }

}
