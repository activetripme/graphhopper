/*
 *  Licensed to GraphHopper GmbH under one or more contributor
 *  license agreements. See the NOTICE file distributed with this work for
 *  additional information regarding copyright ownership.
 *
 *  GraphHopper GmbH licenses this file to you under the Apache License,
 *  Version 2.0 (the "License"); you may not use this file except in
 *  compliance with the License. You may obtain a copy of the License at
 *
 *       http://www.apache.org/licenses/LICENSE-2.0
 *
 *  Unless required by applicable law or agreed to in writing, software
 *  distributed under the License is distributed on an "AS IS" BASIS,
 *  WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *  See the License for the specific language governing permissions and
 *  limitations under the License.
 */

package com.graphhopper.storage;

import com.carrotsearch.hppc.DoubleArrayList;
import com.graphhopper.routing.weighting.Weighting;
import com.graphhopper.util.EdgeIterator;
import com.graphhopper.util.EdgeIteratorState;

public class RoutingCHGraphImpl implements RoutingCHGraph {
    private final BaseGraph baseGraph;
    private final CHStorage chStorage;
    private final Weighting weighting;
    private final DoubleArrayList shortcutDistances;

    public static RoutingCHGraph fromGraph(BaseGraph baseGraph, CHStorage chStorage, CHConfig chConfig) {
        return new RoutingCHGraphImpl(baseGraph, chStorage, chConfig.getWeighting());
    }

    public RoutingCHGraphImpl(BaseGraph baseGraph, CHStorage chStorage, Weighting weighting) {
        if (weighting.hasTurnCosts() && !chStorage.isEdgeBased())
            throw new IllegalArgumentException("Weighting has turn costs, but CHStorage is node-based");
        this.baseGraph = baseGraph;
        this.chStorage = chStorage;
        this.weighting = weighting;
        // Pre-calculate distances for all shortcuts
        this.shortcutDistances = calculateShortcutDistances();
    }

    /**
     * Pre-calculate distances for all shortcuts to avoid repeated recursive calculation
     */
    private DoubleArrayList calculateShortcutDistances() {
        int numShortcuts = chStorage.getShortcuts();
        DoubleArrayList distances = new DoubleArrayList(numShortcuts);
        for (int i = 0; i < numShortcuts; i++) {
            distances.add(calculateShortcutDistance(i));
        }
        return distances;
    }

    /**
     * Calculate distance for a single shortcut by recursively traversing skipped edges
     */
    private double calculateShortcutDistance(int shortcutIdx) {
        int chEdge = baseGraph.getEdges() + shortcutIdx;
        long shortcutPointer = chStorage.toShortcutPointer(shortcutIdx);

        int skip1 = chStorage.getSkippedEdge1(shortcutPointer);
        int skip2 = chStorage.getSkippedEdge2(shortcutPointer);

        if (skip1 == EdgeIterator.NO_EDGE && skip2 == EdgeIterator.NO_EDGE) {
            return 0;
        }

        double totalDistance = 0;

        // Calculate distance for skip1
        if (skip1 >= baseGraph.getEdges()) {
            // skip1 is also a shortcut
            int skip1ShortcutIdx = skip1 - baseGraph.getEdges();
            totalDistance += calculateShortcutDistance(skip1ShortcutIdx);
        } else if (skip1 != EdgeIterator.NO_EDGE) {
            // skip1 is a base edge
            EdgeIteratorState edgeState = baseGraph.getEdgeIteratorState(skip1, Integer.MIN_VALUE);
            totalDistance += edgeState.getDistance();
        }

        // Calculate distance for skip2
        if (skip2 >= baseGraph.getEdges()) {
            // skip2 is also a shortcut
            int skip2ShortcutIdx = skip2 - baseGraph.getEdges();
            totalDistance += calculateShortcutDistance(skip2ShortcutIdx);
        } else if (skip2 != EdgeIterator.NO_EDGE) {
            // skip2 is a base edge
            EdgeIteratorState edgeState = baseGraph.getEdgeIteratorState(skip2, Integer.MIN_VALUE);
            totalDistance += edgeState.getDistance();
        }

        return totalDistance;
    }

    @Override
    public int getNodes() {
        return baseGraph.getNodes();
    }

    @Override
    public int getEdges() {
        return baseGraph.getEdges() + chStorage.getShortcuts();
    }

    @Override
    public int getShortcuts() {
        return chStorage.getShortcuts();
    }

    @Override
    public RoutingCHEdgeExplorer createInEdgeExplorer() {
        return RoutingCHEdgeIteratorImpl.inEdges(chStorage, baseGraph, weighting, shortcutDistances);
    }

    @Override
    public RoutingCHEdgeExplorer createOutEdgeExplorer() {
        return RoutingCHEdgeIteratorImpl.outEdges(chStorage, baseGraph, weighting, shortcutDistances);
    }

    @Override
    public RoutingCHEdgeIteratorState getEdgeIteratorState(int chEdge, int adjNode) {
        RoutingCHEdgeIteratorStateImpl edgeState =
                new RoutingCHEdgeIteratorStateImpl(chStorage, baseGraph, new BaseGraph.EdgeIteratorStateImpl(baseGraph), weighting, shortcutDistances);
        if (edgeState.init(chEdge, adjNode))
            return edgeState;
        // if edgeId exists, but adjacent nodes do not match
        return null;
    }

    @Override
    public int getLevel(int node) {
        return chStorage.getLevel(chStorage.toNodePointer(node));
    }

    @Override
    public Graph getBaseGraph() {
        return baseGraph;
    }

    @Override
    public Weighting getWeighting() {
        return weighting;
    }

    @Override
    public boolean hasTurnCosts() {
        return weighting.hasTurnCosts();
    }

    @Override
    public boolean isEdgeBased() {
        return chStorage.isEdgeBased();
    }

    @Override
    public double getTurnWeight(int edgeFrom, int nodeVia, int edgeTo) {
        return weighting.calcTurnWeight(edgeFrom, nodeVia, edgeTo);
    }

    @Override
    public void close() {
        if (!baseGraph.isClosed()) baseGraph.close();
        chStorage.close();
    }

    public CHStorage getCHStorage() {
        return chStorage;
    }

}
