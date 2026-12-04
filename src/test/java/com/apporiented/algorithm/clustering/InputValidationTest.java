package com.apporiented.algorithm.clustering;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

/** HC-6: bad input fails with IllegalArgumentException naming the problem, not with a raw exception or a tree. */
public class InputValidationTest {

    private static final String[] NAMES = {"A", "B", "C"};
    private static final LinkageStrategy LINK = new AverageLinkageStrategy();

    private static double[][] valid() {
        return new double[][]{{0, 1, 2}, {1, 0, 3}, {2, 3, 0}};
    }

    private static double[][] condensed(double ab, double ac, double bc) {
        return new double[][]{{ab, ac, bc}};
    }

    private static void assertRejected(String expectedFragment, Executable call) {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, call);
        assertTrue(e.getMessage().contains(expectedFragment),
                "message '" + e.getMessage() + "' lacks '" + expectedFragment + "'");
    }

    /** Runs the check on all three DefaultClusteringAlgorithm methods. */
    private static void assertDefaultRejects(String fragment, double[][] d, String[] names) {
        ClusteringAlgorithm alg = new DefaultClusteringAlgorithm();
        double[] weights = new double[names == null ? 0 : names.length];
        Arrays.fill(weights, 1);
        assertRejected(fragment, () -> alg.performClustering(d, names, LINK));
        assertRejected(fragment, () -> alg.performFlatClustering(d, names, LINK, 1.0));
        assertRejected(fragment, () -> alg.performWeightedClustering(d, names, weights, LINK));
    }

    private static void assertPDistRejects(String fragment, double[][] d, String[] names) {
        ClusteringAlgorithm alg = new PDistClusteringAlgorithm();
        assertRejected(fragment, () -> alg.performClustering(d, names, LINK));
        assertRejected(fragment, () -> alg.performFlatClustering(d, names, LINK, 1.0));
        assertRejected(fragment, () -> alg.performWeightedClustering(d, names, new double[]{1, 1, 1}, LINK));
    }

    @Test
    public void nullNamesAreRejected() {
        assertDefaultRejects("Invalid cluster name array: null", valid(), null);
        assertDefaultRejects("Cluster name at index 1 is null", valid(), new String[]{"A", null, "C"});
        assertPDistRejects("Invalid cluster name array: null", condensed(1, 2, 3), null);
        assertPDistRejects("Cluster name at index 2 is null", condensed(1, 2, 3), new String[]{"A", "B", null});
    }

    @Test
    public void jaggedMatricesAreRejected() {
        double[][] shortRow = {{0, 1, 2}, {1, 0}, {2, 3, 0}};
        double[][] longRow = {{0, 1, 2}, {1, 0, 3, 99}, {2, 3, 0}};
        double[][] nullRow = {{0, 1, 2}, null, {2, 3, 0}};
        double[][] shortFirstRow = {{0, 1}, {1, 0, 3}, {2, 3, 0}};
        assertDefaultRejects("row 1 has 2 entries, expected 3", shortRow, NAMES);
        assertDefaultRejects("row 1 has 4 entries, expected 3", longRow, NAMES);
        assertDefaultRejects("row 1 has no array, expected 3", nullRow, NAMES);
        assertDefaultRejects("row 0 has 2 entries, expected 3", shortFirstRow, NAMES);
        assertPDistRejects("row 0 is null", new double[][]{null}, NAMES);
        assertPDistRejects("3 names need 3 distances, got 2", new double[][]{{1, 2}}, NAMES);
    }

    @Test
    public void badDistancesAreRejected() {
        Object[][] cases = {{Double.NaN, "NaN"}, {-1.0, "-1.0"}, {Double.POSITIVE_INFINITY, "Infinity"},
                {Double.NEGATIVE_INFINITY, "-Infinity"}};
        for (Object[] c : cases) {
            double bad = (Double) c[0];
            double[][] d = valid();
            d[1][2] = bad;
            d[2][1] = bad;
            assertDefaultRejects("Distance [1][2] is " + c[1], d, NAMES);
            assertPDistRejects("Distance at index 2 of the condensed matrix is " + c[1], condensed(1, 2, bad), NAMES);
        }
    }

    @Test
    public void badWeightsAreRejected() {
        ClusteringAlgorithm alg = new DefaultClusteringAlgorithm();
        assertRejected("Invalid weights array: null", () -> alg.performWeightedClustering(valid(), NAMES, null, LINK));
        assertRejected("2 weights for 3 items",
                () -> alg.performWeightedClustering(valid(), NAMES, new double[]{1, 1}, LINK));
        for (double bad : new double[]{-1, Double.NaN, Double.POSITIVE_INFINITY})
            assertRejected("Weight at index 0 is " + bad,
                    () -> alg.performWeightedClustering(valid(), NAMES, new double[]{bad, 1, 1}, LINK));
    }

    @Test
    public void badThresholdsAreRejected() {
        for (Double t : new Double[]{null, Double.NaN}) {
            assertRejected("Invalid threshold: " + t,
                    () -> new DefaultClusteringAlgorithm().performFlatClustering(valid(), NAMES, LINK, t));
            assertRejected("Invalid threshold: " + t,
                    () -> new PDistClusteringAlgorithm().performFlatClustering(condensed(1, 2, 3), NAMES, LINK, t));
        }
    }

    @Test
    public void existingMessagesAreKept() {
        assertDefaultRejects("Invalid distance matrix", new double[0][0], new String[0]);
        assertDefaultRejects("Invalid cluster name array", valid(), new String[]{"A", "B"});
        assertDefaultRejects("Duplicate names", valid(), new String[]{"A", "B", "A"});
        assertRejected("Undefined linkage strategy",
                () -> new DefaultClusteringAlgorithm().performClustering(valid(), NAMES, null));
        assertRejected("No items to cluster",
                () -> new PDistClusteringAlgorithm().performClustering(new double[][]{{}}, new String[0], LINK));
    }

    private static void dump(Cluster c, StringBuilder sb) {
        sb.append('(').append(c.getName()).append(':').append(c.getDistanceValue()).append(':')
                .append(c.getWeightValue());
        for (Cluster ch : c.getChildren()) dump(ch, sb);
        sb.append(')');
    }

    private static String tree(double[][] d) {
        StringBuilder sb = new StringBuilder();
        dump(new DefaultClusteringAlgorithm().performClustering(d, new String[]{"A", "B", "C", "D"}, LINK), sb);
        return sb.toString();
    }

    /**
     * Only the upper triangle is read, so an upper triangle alone (GrammarViz's and GI's
     * pattern, GvTrees) and a lower triangle or diagonal holding anything give the same tree.
     */
    @Test
    public void onlyTheUpperTriangleIsReadAndChecked() {
        double[][] symmetric = {{0, 1, 5, 6}, {1, 0, 4, 7}, {5, 4, 0, 2}, {6, 7, 2, 0}};
        String expected = tree(symmetric);
        List<Consumer<double[][]>> edits = new ArrayList<>();
        edits.add(d -> { for (int i = 0; i < 4; i++) for (int j = 0; j < i; j++) d[i][j] = 0; });
        edits.add(d -> { for (int i = 0; i < 4; i++) for (int j = 0; j <= i; j++) d[i][j] = -3; });
        edits.add(d -> { for (int i = 0; i < 4; i++) for (int j = 0; j <= i; j++) d[i][j] = Double.NaN; });
        for (Consumer<double[][]> edit : edits) {
            double[][] d = new double[4][];
            for (int i = 0; i < 4; i++) d[i] = symmetric[i].clone();
            edit.accept(d);
            assertEquals(expected, tree(d));
        }
    }

    /** A merge of two zero-weight clusters gave 0/0 = NaN heights; any weight <= 0 is rejected. */
    @Test
    public void zeroWeightsAreRejected() {
        ClusteringAlgorithm alg = new DefaultClusteringAlgorithm();
        assertRejected("Weight at index 0 is 0.0; weights must be finite and positive",
                () -> alg.performWeightedClustering(valid(), NAMES, new double[]{0, 0, 0}, new WeightedLinkageStrategy()));
        assertRejected("Weight at index 2 is 0.0; weights must be finite and positive",
                () -> alg.performWeightedClustering(valid(), NAMES, new double[]{1, 1, 0}, LINK));
        assertRejected("Weight at index 1 is -0.0",
                () -> alg.performWeightedClustering(valid(), NAMES, new double[]{1, -0.0, 1}, LINK));
    }

    /** Zero distances stay legal. */
    @Test
    public void zerosAreAccepted() {
        double[][] zeros = new double[3][3];
        assertEquals(0.0, new DefaultClusteringAlgorithm().performClustering(zeros, NAMES, LINK).getDistanceValue());
        assertEquals(0.0, new PDistClusteringAlgorithm().performClustering(condensed(0, 0, 0), NAMES, LINK)
                .getDistanceValue());
    }
}
