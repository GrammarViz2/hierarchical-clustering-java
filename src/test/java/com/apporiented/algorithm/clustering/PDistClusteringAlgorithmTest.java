package com.apporiented.algorithm.clustering;

import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;

public class PDistClusteringAlgorithmTest {

    private static final Duration LIMIT = Duration.ofSeconds(5);

    /** HC-4: empty input used to loop forever in performClustering. */
    @Test
    public void testEmptyInputIsRejected() {
        PDistClusteringAlgorithm alg = new PDistClusteringAlgorithm();
        double[][] empty = {{}};
        String[] none = {};
        assertTimeoutPreemptively(LIMIT, () -> {
            assertThrows(IllegalArgumentException.class,
                    () -> alg.performClustering(empty, none, new AverageLinkageStrategy()));
            assertThrows(IllegalArgumentException.class,
                    () -> alg.performWeightedClustering(empty, none, new double[0], new AverageLinkageStrategy()));
            assertThrows(IllegalArgumentException.class,
                    () -> alg.performFlatClustering(empty, none, new AverageLinkageStrategy(), 1.0));
        });
    }

    @Test
    public void testSingleItemReturnsTheLeaf() {
        Cluster root = new PDistClusteringAlgorithm()
                .performClustering(new double[][]{{}}, new String[]{"A"}, new AverageLinkageStrategy());
        assertTrue(root.isLeaf());
        assertEquals("A", root.getName());
    }
}
