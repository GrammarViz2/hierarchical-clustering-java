package com.apporiented.algorithm.clustering;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Compares the library with a naive O(n^3) agglomeration that applies the same update rule
 * to a full distance matrix. Distances are continuous random numbers, so there are no ties
 * and the reference result is unique.
 */
public class NaiveReferenceTest {

    enum Linkage {
        SINGLE, COMPLETE, AVERAGE, WEIGHTED;

        LinkageStrategy strategy() {
            switch (this) {
                case SINGLE: return new SingleLinkageStrategy();
                case COMPLETE: return new CompleteLinkageStrategy();
                case AVERAGE: return new AverageLinkageStrategy();
                default: return new WeightedLinkageStrategy();
            }
        }

        // d(k, L+R) from d(k, L) and d(k, R), as the library's strategy computes it
        double update(double dl, double dr, int sl, int sr) {
            switch (this) {
                case SINGLE: return Math.min(dl, dr);
                case COMPLETE: return Math.max(dl, dr);
                case AVERAGE: return (dl + dr) / 2;
                default: return (dl * sl + dr * sr) / (sl + sr);
            }
        }
    }

    private static final int TRIALS = 300;
    private static final double EPS = 1e-9;

    /** Every merge the naive method makes, as "sorted leaf names" -> height. */
    private static Map<String, Double> naiveMerges(double[][] d0, String[] names, Linkage link,
                                                   double threshold, Set<String> flatOut) {
        int n = d0.length;
        double[][] d = new double[n][];
        for (int i = 0; i < n; i++) d[i] = d0[i].clone();
        List<List<String>> members = new ArrayList<>();
        for (String s : names) members.add(new ArrayList<>(List.of(s)));
        boolean[] alive = new boolean[n];
        Arrays.fill(alive, true);
        Map<String, Double> merges = new HashMap<>();
        for (int count = n; count > 1; count--) {
            int bi = -1, bj = -1;
            double best = Double.POSITIVE_INFINITY;
            for (int i = 0; i < n; i++) if (alive[i]) for (int j = i + 1; j < n; j++) if (alive[j])
                if (d[i][j] < best) { best = d[i][j]; bi = i; bj = j; }
            if (best > threshold) break;
            int si = members.get(bi).size(), sj = members.get(bj).size();
            for (int k = 0; k < n; k++) if (alive[k] && k != bi && k != bj)
                d[k][bi] = d[bi][k] = link.update(d[k][bi], d[k][bj], si, sj);
            members.get(bi).addAll(members.get(bj));
            alive[bj] = false;
            merges.put(key(members.get(bi)), best);
        }
        if (flatOut != null)
            for (int i = 0; i < n; i++) if (alive[i]) flatOut.add(key(members.get(i)));
        return merges;
    }

    private static String key(Collection<String> leafNames) {
        List<String> l = new ArrayList<>(leafNames);
        Collections.sort(l);
        return l.toString();
    }

    private static void collectMerges(Cluster c, Map<String, Double> out) {
        if (c.isLeaf()) return;
        out.put(key(c.getLeafNames()), c.getDistanceValue());
        for (Cluster child : c.getChildren()) collectMerges(child, out);
    }

    private static void assertSameMerges(Map<String, Double> expected, Map<String, Double> actual, String where) {
        assertEquals(expected.keySet(), actual.keySet(), where);
        for (Map.Entry<String, Double> e : expected.entrySet())
            assertEquals(e.getValue(), actual.get(e.getKey()), EPS, where + " " + e.getKey());
    }

    private static double[][] randomMatrix(Random rnd, int n) {
        double[][] d = new double[n][n];
        for (int i = 0; i < n; i++)
            for (int j = i + 1; j < n; j++)
                d[i][j] = d[j][i] = 1 + 10 * rnd.nextDouble();
        return d;
    }

    private static double[][] condensed(double[][] d) {
        int n = d.length;
        double[] c = new double[n * (n - 1) / 2];
        int k = 0;
        for (int i = 0; i < n; i++) for (int j = i + 1; j < n; j++) c[k++] = d[i][j];
        return new double[][]{c};
    }

    private static String[] names(int n) {
        String[] s = new String[n];
        for (int i = 0; i < n; i++) s[i] = "p" + i;
        return s;
    }

    private static void assertFlatMatchesNaive(double[][] d, String[] names, Linkage link, double t,
                                               List<Cluster> result, String where) {
        Set<String> expectedFlat = new HashSet<>();
        Map<String, Double> expectedMerges = naiveMerges(d, names, link, t, expectedFlat);
        Set<String> actualFlat = new HashSet<>();
        Map<String, Double> actualMerges = new HashMap<>();
        for (Cluster c : result) {
            actualFlat.add(key(c.getLeafNames()));
            collectMerges(c, actualMerges);
        }
        assertEquals(expectedFlat, actualFlat, where);
        assertSameMerges(expectedMerges, actualMerges, where);
        for (double h : actualMerges.values()) assertTrue(h <= t, where + ": merge at " + h + " above " + t);
    }

    /** HC-1: performFlatClustering must stop at the threshold, for both algorithms. */
    @ParameterizedTest
    @EnumSource(Linkage.class)
    public void flatClusteringMatchesNaiveReference(Linkage link) {
        Random rnd = new Random(20261204L);
        for (int trial = 0; trial < TRIALS; trial++) {
            int n = 3 + rnd.nextInt(8);
            double[][] d = randomMatrix(rnd, n);
            double t = 1 + rnd.nextInt(90) / 10.0;
            String[] names = names(n);
            String where = link + " trial " + trial + " n=" + n + " t=" + t;
            assertFlatMatchesNaive(d, names, link, t,
                    new DefaultClusteringAlgorithm().performFlatClustering(d, names, link.strategy(), t), where);
            assertFlatMatchesNaive(d, names, link, t,
                    new PDistClusteringAlgorithm().performFlatClustering(condensed(d), names, link.strategy(), t),
                    "PDist " + where);
        }
    }

    /** The full tree (performClustering) must match the naive reference as well. */
    @ParameterizedTest
    @EnumSource(Linkage.class)
    public void fullTreeMatchesNaiveReference(Linkage link) {
        Random rnd = new Random(20261205L);
        for (int trial = 0; trial < TRIALS; trial++) {
            int n = 2 + rnd.nextInt(14);
            double[][] d = randomMatrix(rnd, n);
            String[] names = names(n);
            Map<String, Double> expected = naiveMerges(d, names, link, Double.POSITIVE_INFINITY, null);
            Map<String, Double> actual = new HashMap<>();
            collectMerges(new DefaultClusteringAlgorithm().performClustering(d, names, link.strategy()), actual);
            assertSameMerges(expected, actual, link + " trial " + trial + " n=" + n);
            actual.clear();
            collectMerges(new PDistClusteringAlgorithm().performClustering(condensed(d), names, link.strategy()), actual);
            assertSameMerges(expected, actual, "PDist " + link + " trial " + trial + " n=" + n);
        }
    }

    private static Set<String> flat(double[][] d, String[] names, Linkage link, double t) {
        Set<String> out = new HashSet<>();
        for (Cluster c : new DefaultClusteringAlgorithm().performFlatClustering(d, names, link.strategy(), t))
            out.add(key(c.getLeafNames()));
        return out;
    }

    /** HC-1 case 1: A-B=1, A-C=2, B-C=10, threshold 5. */
    @Test
    public void tracedCaseStaleCompleteLinkagePair() {
        double[][] d = {{0, 1, 2}, {1, 0, 10}, {2, 10, 0}};
        String[] names = {"A", "B", "C"};
        // single: C joins {A,B} at min(2,10) = 2
        assertEquals(Set.of("[A, B, C]"), flat(d, names, Linkage.SINGLE, 5));
        // complete 10, average 6, weighted 6: all above the threshold, so C stays apart
        for (Linkage link : List.of(Linkage.COMPLETE, Linkage.AVERAGE, Linkage.WEIGHTED))
            assertEquals(Set.of("[A, B]", "[C]"), flat(d, names, link, 5), link.toString());
    }

    /** HC-1 case 2: A-B=1, A-C=3, B-C=4, D at 10 from all, threshold 5. */
    @Test
    public void tracedCaseStaleSingleLinkagePair() {
        double[][] d = {{0, 1, 3, 10}, {1, 0, 4, 10}, {3, 4, 0, 10}, {10, 10, 10, 0}};
        String[] names = {"A", "B", "C", "D"};
        // single 3, average 3.5, weighted 3.5: C joins {A,B}; D at 10 stays apart
        for (Linkage link : List.of(Linkage.SINGLE, Linkage.AVERAGE, Linkage.WEIGHTED))
            assertEquals(Set.of("[A, B, C]", "[D]"), flat(d, names, link, 5), link.toString());
        // complete: C is at max(3,4) = 4 from {A,B}
        assertEquals(Set.of("[A, B, C]", "[D]"), flat(d, names, Linkage.COMPLETE, 5));
    }

    /** flatAgg merges at a height equal to the threshold ({@code <=}, as 1.2.0 and scipy fcluster). */
    @ParameterizedTest
    @EnumSource(Linkage.class)
    public void thresholdEqualToMergeHeightMerges(Linkage link) {
        double[][] d = {{0, 1, 2}, {1, 0, 3}, {2, 3, 0}};
        String[] names = {"A", "B", "C"};
        // A and B merge at 1; C joins at min 2, max 3, or the mean 2.5
        double second = link == Linkage.SINGLE ? 2 : link == Linkage.COMPLETE ? 3 : 2.5;
        Object[][] cases = {
                {Math.nextDown(1.0), Set.of("[A]", "[B]", "[C]")},
                {1.0, Set.of("[A, B]", "[C]")},
                {Math.nextDown(second), Set.of("[A, B]", "[C]")},
                {second, Set.of("[A, B, C]")}};
        for (Object[] c : cases) {
            double t = (Double) c[0];
            Set<String> pdist = new HashSet<>();
            for (Cluster cl : new PDistClusteringAlgorithm().performFlatClustering(condensed(d), names, link.strategy(), t))
                pdist.add(key(cl.getLeafNames()));
            assertEquals(c[1], flat(d, names, link, t), link + " Default t=" + t);
            assertEquals(c[1], pdist, link + " PDist t=" + t);
        }
    }

    private static List<Double> mergeHeights(LinkageStrategy strategy) {
        Map<String, Double> merges = new HashMap<>();
        collectMerges(new DefaultClusteringAlgorithm().performClustering(
                SampleClusterData.DISTANCES, SampleClusterData.NAMES, strategy), merges);
        List<Double> heights = new ArrayList<>(merges.values());
        Collections.sort(heights);
        return heights;
    }

    /**
     * Golden heights for the README matrix, from scipy 1.18.1 linkage: method "weighted"
     * (WPGMA) for AverageLinkageStrategy, "average" (UPGMA) for WeightedLinkageStrategy.
     * Pins what the two classes' Javadoc says they compute (HC-3).
     */
    @Test
    public void readmeMatrixGoldenHeights() {
        List<Double> wpgma = mergeHeights(new AverageLinkageStrategy());
        List<Double> upgma = mergeHeights(new WeightedLinkageStrategy());
        double[] expectedWpgma = {1, 2, 5, 7.75, 10.75};
        double[] expectedUpgma = {1, 2, 5, 47.0 / 6, 11.0};
        assertEquals(5, wpgma.size());
        assertEquals(5, upgma.size());
        for (int i = 0; i < 5; i++) {
            assertEquals(expectedWpgma[i], wpgma.get(i), EPS, "AverageLinkageStrategy merge " + i);
            assertEquals(expectedUpgma[i], upgma.get(i), EPS, "WeightedLinkageStrategy merge " + i);
        }
    }
}
