package com.apporiented.algorithm.clustering;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Test;

/**
 * HC-5: a cluster's identity was its name. A user name equal to a generated one ({@code clstr#1})
 * or one containing the key separator {@code ~~~} made two pairs share a DistanceMap key, so a
 * link was dropped and the tree came out wrong. The tree must not depend on the names.
 */
public class ClusterIdentityTest {

    private static final List<LinkageStrategy> LINKAGES = Arrays.asList(new SingleLinkageStrategy(),
            new CompleteLinkageStrategy(), new AverageLinkageStrategy(), new WeightedLinkageStrategy());

    /** The tree as leaf positions in {@code names}, child order and heights; names left out. */
    private static String shape(Cluster c, List<String> names) {
        if (c.isLeaf()) {
            return String.valueOf(names.indexOf(c.getName()));
        }
        StringBuilder sb = new StringBuilder("(");
        for (Cluster child : c.getChildren()) {
            sb.append(shape(child, names)).append(' ');
        }
        return sb.append(")@").append(c.getDistanceValue()).toString();
    }

    private static double[][] condensed(double[][] d) {
        int n = d.length;
        double[] row = new double[n * (n - 1) / 2];
        int k = 0;
        for (int i = 0; i < n; i++) {
            for (int j = i + 1; j < n; j++) {
                row[k++] = d[i][j];
            }
        }
        return new double[][]{row};
    }

    private static void assertSameTree(double[][] d, String[] neutral, String[] names) {
        for (LinkageStrategy ls : LINKAGES) {
            String label = ls.getClass().getSimpleName() + " " + Arrays.toString(names);
            String expected = shape(new DefaultClusteringAlgorithm().performClustering(d, neutral, ls),
                    Arrays.asList(neutral));
            assertEquals(expected, shape(new DefaultClusteringAlgorithm().performClustering(d, names, ls),
                    Arrays.asList(names)), "Default " + label);
            assertEquals(expected, shape(new PDistClusteringAlgorithm().performClustering(condensed(d), names, ls),
                    Arrays.asList(names)), "PDist " + label);
            double[] weights = {1, 2, 3, 4};
            String expectedWeighted = shape(new DefaultClusteringAlgorithm().performWeightedClustering(d, neutral,
                    weights, ls), Arrays.asList(neutral));
            assertEquals(expectedWeighted, shape(new DefaultClusteringAlgorithm().performWeightedClustering(d, names,
                    weights, ls), Arrays.asList(names)), "Default weighted " + label);
        }
    }

    /** a-b merge first and become the generated clstr#1, while the user's clstr#1 is still a leaf. */
    @Test
    public void userNameEqualToGeneratedName() {
        double[][] d = {
                {0, 5, 6, 7},
                {5, 0, 1, 3},
                {6, 1, 0, 4},
                {7, 3, 4, 0}};
        assertSameTree(d, new String[]{"x", "a", "b", "c"}, new String[]{"clstr#1", "a", "b", "c"});
        assertSameTree(d, new String[]{"x", "a", "b", "c"}, new String[]{"clstr#2", "a", "b", "c"});
    }

    /** 'a~~~b' + 'c' and 'a' + 'b~~~c' had the same key, 'a~~~b~~~c'. */
    @Test
    public void namesContainingTheKeySeparator() {
        double[][] d = {
                {0, 1, 2, 3},
                {1, 0, 4, 5},
                {2, 4, 0, 6},
                {3, 5, 6, 0}};
        assertSameTree(d, new String[]{"p", "c", "a", "q"}, new String[]{"a~~~b", "c", "a", "b~~~c"});
        double[][] e = {
                {0, 6, 2, 5},
                {6, 0, 4, 1},
                {2, 4, 0, 3},
                {5, 1, 3, 0}};
        assertSameTree(e, new String[]{"p", "c", "a", "q"}, new String[]{"a~~~b", "c", "a", "b~~~c"});
    }

    @Test
    public void flatClusteringDoesNotDependOnNames() {
        double[][] d = {
                {0, 5, 6, 7},
                {5, 0, 1, 3},
                {6, 1, 0, 4},
                {7, 3, 4, 0}};
        String[] neutral = {"x", "a", "b", "c"};
        String[] names = {"clstr#1", "a", "b", "c"};
        for (LinkageStrategy ls : LINKAGES) {
            for (double threshold : new double[]{1, 3, 4.5, 10}) {
                StringBuilder expected = new StringBuilder();
                for (Cluster c : new DefaultClusteringAlgorithm().performFlatClustering(d, neutral, ls, threshold)) {
                    expected.append(shape(c, Arrays.asList(neutral))).append(';');
                }
                StringBuilder got = new StringBuilder();
                for (Cluster c : new DefaultClusteringAlgorithm().performFlatClustering(d, names, ls, threshold)) {
                    got.append(shape(c, Arrays.asList(names))).append(';');
                }
                assertEquals(expected.toString(), got.toString(),
                        ls.getClass().getSimpleName() + " threshold " + threshold);
            }
        }
    }

    /** Each inner node as "sorted leaf names@height", in the order the nodes were merged. */
    private static void merges(Cluster c, List<String> out) {
        if (c.isLeaf()) {
            return;
        }
        for (Cluster child : c.getChildren()) {
            merges(child, out);
        }
        List<String> leaves = new ArrayList<String>(c.getLeafNames());
        Collections.sort(leaves);
        out.add(leaves + "@" + c.getDistanceValue());
    }

    /**
     * {clstr#1, a, b, c} against scipy 1.18.1 linkage() on the same matrix, so the reference does
     * not come from this library. scipy "average" (UPGMA) is WeightedLinkageStrategy here and
     * scipy "weighted" (WPGMA) is AverageLinkageStrategy. Before the fix single linkage gave
     * heights [1, 5, 7].
     */
    @Test
    public void userNameEqualToGeneratedNameMatchesScipy() {
        double[][] d = {
                {0, 5, 6, 7},
                {5, 0, 1, 3},
                {6, 1, 0, 4},
                {7, 3, 4, 0}};
        String[] names = {"clstr#1", "a", "b", "c"};
        Object[][] expected = {
                {new SingleLinkageStrategy(), 3.0, 5.0},
                {new CompleteLinkageStrategy(), 4.0, 7.0},
                {new WeightedLinkageStrategy(), 3.5, 6.0},
                {new AverageLinkageStrategy(), 3.5, 6.25}};
        for (Object[] row : expected) {
            LinkageStrategy ls = (LinkageStrategy) row[0];
            List<String> want = Arrays.asList("[a, b]@1.0", "[a, b, c]@" + row[1], "[a, b, c, clstr#1]@" + row[2]);
            List<String> got = new ArrayList<String>();
            merges(new DefaultClusteringAlgorithm().performClustering(d, names, ls), got);
            assertEquals(want, got, "Default " + ls.getClass().getSimpleName());
            got.clear();
            merges(new PDistClusteringAlgorithm().performClustering(condensed(d), names, ls), got);
            assertEquals(want, got, "PDist " + ls.getClass().getSimpleName());
        }
    }

    /**
     * HierarchyBuilder used directly with pairs that hold other Cluster objects of the same names
     * as its list: the pairs are not found by identity, so this gave NaN heights and 8 merges for
     * 3 items without an error. It must fail instead.
     */
    @Test
    public void builderRejectsPairsOfOtherClusterObjects() {
        String[] n = {"a", "b", "c"};
        double[][] d = {{0, 1, 4}, {1, 0, 2}, {4, 2, 0}};
        List<Cluster> list = new ArrayList<Cluster>();
        for (String s : n) {
            Cluster c = new Cluster(s);
            c.addLeafName(s);
            list.add(c);
        }
        DistanceMap copies = new DistanceMap();
        for (int i = 0; i < 3; i++) {
            for (int j = i + 1; j < 3; j++) {
                copies.add(new ClusterPair(new Cluster(n[i]), new Cluster(n[j]), d[i][j]));
            }
        }
        HierarchyBuilder builder = new HierarchyBuilder(list, copies);
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> builder.agglomerate(new SingleLinkageStrategy()));
        assertTrue(e.getMessage().contains("same Cluster objects as the list"), e.getMessage());
        assertEquals(3, builder.getClusters().size(), "no cluster may be removed");
        assertThrows(IllegalArgumentException.class,
                () -> new HierarchyBuilder(list, copies).flatAgg(new SingleLinkageStrategy(), 10.0));

        // one side a copy, the other the list's own object: left, then right
        DistanceMap leftCopy = new DistanceMap();
        leftCopy.add(new ClusterPair(new Cluster("a"), list.get(1), 1.0));
        assertThrows(IllegalArgumentException.class,
                () -> new HierarchyBuilder(list, leftCopy).agglomerate(new SingleLinkageStrategy()));
        DistanceMap rightCopy = new DistanceMap();
        rightCopy.add(new ClusterPair(list.get(0), new Cluster("b"), 1.0));
        assertThrows(IllegalArgumentException.class,
                () -> new HierarchyBuilder(list, rightCopy).agglomerate(new SingleLinkageStrategy()));
        assertEquals(3, list.size(), "no cluster may be removed");

        // the same input with the list's own objects in the pairs builds the tree
        DistanceMap own = new DistanceMap();
        for (int i = 0; i < 3; i++) {
            for (int j = i + 1; j < 3; j++) {
                own.add(new ClusterPair(list.get(i), list.get(j), d[i][j]));
            }
        }
        HierarchyBuilder ok = new HierarchyBuilder(list, own);
        ok.agglomerate(new SingleLinkageStrategy());
        ok.agglomerate(new SingleLinkageStrategy());
        assertTrue(ok.isTreeComplete());
        List<String> got = new ArrayList<String>();
        merges(ok.getRootCluster(), got);
        assertEquals(Arrays.asList("[a, b]@1.0", "[a, b, c]@2.0"), got);
    }

    /** PDist accepted {a,a,b}, dropped a link and returned a tree; Default rejects duplicates. */
    @Test
    public void pdistRejectsDuplicateNames() {
        String[] names = {"a", "a", "b"};
        double[][] d = {{1, 2, 3}};
        ClusteringAlgorithm alg = new PDistClusteringAlgorithm();
        LinkageStrategy ls = new SingleLinkageStrategy();
        assertEquals("Duplicate names", assertThrows(IllegalArgumentException.class,
                () -> alg.performClustering(d, names, ls)).getMessage());
        assertEquals("Duplicate names", assertThrows(IllegalArgumentException.class,
                () -> alg.performFlatClustering(d, names, ls, 1.0)).getMessage());
        assertEquals("Duplicate names", assertThrows(IllegalArgumentException.class,
                () -> alg.performWeightedClustering(d, names, new double[]{1, 1, 1}, ls)).getMessage());
    }
}
