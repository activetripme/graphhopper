package com.graphhopper.routing.matrix;

import com.graphhopper.routing.AlgorithmOptions;
import com.graphhopper.routing.matrix.algorithm.MatrixAlgorithm;
import com.graphhopper.routing.matrix.algorithm.MatrixRoutingAlgorithmFactory;
import com.graphhopper.util.StopWatch;
import com.graphhopper.util.exceptions.MaximumNodesExceededException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import static com.graphhopper.util.Parameters.Routing.MAX_VISITED_NODES;

public class CHMatrixCalculator implements MatrixCalculator {

    private static final Logger logger = LoggerFactory.getLogger(CHMatrixCalculator.class);
    private final MatrixRoutingAlgorithmFactory algoFactory;
    private final AlgorithmOptions algoOpts;
    private String debug;
    private int visitedNodes;

    public CHMatrixCalculator(MatrixRoutingAlgorithmFactory algoFactory, AlgorithmOptions algoOpts) {
        this.algoFactory = algoFactory;
        this.algoOpts = algoOpts;
    }

    @Override
    public DistanceMatrix calcMatrix(MatrixSnapResult origins, MatrixSnapResult destinations) {
        MatrixAlgorithm algo = createAlgo();
        return calcMatrix(origins, destinations, algo);
    }

    private DistanceMatrix calcMatrix(MatrixSnapResult origins, MatrixSnapResult destinations, MatrixAlgorithm algo) {
        StopWatch sw = new StopWatch().start();
        DistanceMatrix matrix = algo.calcMatrix(origins, destinations);

        int maxVisitedNodes = algoOpts.getHints().getInt(MAX_VISITED_NODES, Integer.MAX_VALUE);
        if (algo.getVisitedNodes() >= maxVisitedNodes)
            throw new MaximumNodesExceededException("No path found due to maximum nodes exceeded " + maxVisitedNodes, maxVisitedNodes);
        visitedNodes = algo.getVisitedNodes();
        debug += ", " + algo.getName() + "-routing:" + sw.stop().getMillis() + " ms";
        logger.debug(debug);
        return matrix;
    }

    private MatrixAlgorithm createAlgo() {
        StopWatch sw = new StopWatch().start();
        MatrixAlgorithm algo = algoFactory.createAlgo(algoOpts);
        debug = ", algoInit:" + (sw.stop().getNanos() / 1000) + " μs";
        return algo;
    }

    @Override
    public String getDebugString() {
        return debug;
    }

    @Override
    public int getVisitedNodes() {
        return visitedNodes;
    }

}
