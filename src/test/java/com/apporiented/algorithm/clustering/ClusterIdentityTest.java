package com.apporiented.algorithm.clustering;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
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

    private static final String[] ABC = {"a", "b", "c"};
    private static final double[][] D_ABC = {{0, 1, 4}, {1, 0, 2}, {4, 2, 0}};

    private static List<Cluster> leavesABC() {
        List<Cluster> list = new ArrayList<Cluster>();
        for (String s : ABC) {
            Cluster c = new Cluster(s);
            c.addLeafName(s);
            list.add(c);
        }
        return list;
    }

    private static Cluster copyOf(Cluster c) {
        Cluster copy = new Cluster(c.getName());
        copy.addLeafName(c.getName());
        return copy;
    }

    /**
     * Pairs (i, j) of the list's own clusters, except that the pairs in {@code copied} hold a
     * same-named copy of both clusters, of the left one only or of the right one only.
     */
    private static DistanceMap pairs(List<Cluster> list, String side, int[]... copied) {
        DistanceMap map = new DistanceMap();
        for (int i = 0; i < 3; i++) {
            for (int j = i + 1; j < 3; j++) {
                boolean copy = false;
                for (int[] c : copied) {
                    copy |= c[0] == i && c[1] == j;
                }
                Cluster l = copy && !side.equals("right") ? copyOf(list.get(i)) : list.get(i);
                Cluster r = copy && !side.equals("left") ? copyOf(list.get(j)) : list.get(j);
                map.add(new ClusterPair(l, r, D_ABC[i][j]));
            }
        }
        return map;
    }

    /** Throws before the first merge and leaves the list (same objects, same order) and the map as they were. */
    private static void assertRejectedUnchanged(String fragment, List<Cluster> list, DistanceMap map,
                                                boolean flat, LinkageStrategy ls) {
        List<Cluster> before = new ArrayList<Cluster>(list);
        List<ClusterPair> pairsBefore = map.list();
        HierarchyBuilder builder = new HierarchyBuilder(list, map);
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> {
            if (flat) {
                builder.flatAgg(ls, 100.0);
            } else {
                builder.agglomerate(ls);
            }
        });
        assertTrue(e.getMessage().contains(fragment), e.getMessage());
        assertEquals(before.size(), list.size(), "list size");
        for (int i = 0; i < before.size(); i++) {
            assertSame(before.get(i), list.get(i), "list entry " + i);
        }
        assertEquals(pairsBefore.size(), map.list().size(), "map pairs");
        assertTrue(map.list().containsAll(pairsBefore), "map pairs");
    }

    /**
     * HierarchyBuilder used directly with pairs that hold other Cluster objects of the same names
     * as its list: the pairs are not found by identity, so this gave NaN heights and 8 merges for
     * 3 items without an error. It must fail instead, whichever side is copied.
     */
    @Test
    public void builderRejectsPairsOfOtherClusterObjects() {
        String msg = "same Cluster objects as the list";
        int[][] all = {{0, 1}, {0, 2}, {1, 2}};
        for (boolean flat : new boolean[]{false, true}) {
            for (String side : new String[]{"both", "left", "right"}) {
                List<Cluster> list = leavesABC();
                assertRejectedUnchanged(msg, list, pairs(list, side, all), flat, new SingleLinkageStrategy());
            }
        }
    }

    /**
     * A copy only in the pair (a, c), which is never the next to merge: the merge of a and b
     * found no (a, c) link, so complete linkage gave c a height of 2 instead of 4, with no error.
     */
    @Test
    public void builderRejectsCopyInPairThatIsNeverMerged() {
        for (boolean flat : new boolean[]{false, true}) {
            for (String side : new String[]{"both", "left"}) {
                List<Cluster> list = leavesABC();
                assertRejectedUnchanged("same Cluster objects as the list", list,
                        pairs(list, side, new int[]{0, 2}), flat, new CompleteLinkageStrategy());
            }
        }
    }

    /** A caller that catches the exception and calls again gets the exception again. */
    @Test
    public void builderRejectsAgainOnRetry() {
        for (boolean flat : new boolean[]{false, true}) {
            List<Cluster> list = leavesABC();
            DistanceMap map = pairs(list, "both", new int[]{0, 2});
            assertRejectedUnchanged("same Cluster objects as the list", list, map, flat, new CompleteLinkageStrategy());
            HierarchyBuilder builder = new HierarchyBuilder(list, map);
            for (int attempt = 0; attempt < 2; attempt++) {
                assertThrows(IllegalArgumentException.class, () -> {
                    if (flat) {
                        builder.flatAgg(new CompleteLinkageStrategy(), 100.0);
                    } else {
                        builder.agglomerate(new CompleteLinkageStrategy());
                    }
                }, "attempt " + attempt);
            }
        }
    }

    /**
     * A pair added with a copy of a and then pointed at the list's a with setlCluster: the map
     * still keyed it by the copy, so complete linkage put c at 2 instead of 4, with no error.
     */
    @Test
    public void builderRejectsPairChangedAfterAdding() {
        for (boolean flat : new boolean[]{false, true}) {
            for (boolean left : new boolean[]{true, false}) {
                List<Cluster> list = leavesABC();
                DistanceMap map = pairs(list, left ? "left" : "right", new int[]{0, 2});
                ClusterPair ac = null;
                for (ClusterPair p : map.list()) {
                    if (p.getLinkageDistance() == 4.0) {
                        ac = p;
                    }
                }
                if (left) {
                    ac.setlCluster(list.get(0));
                } else {
                    ac.setrCluster(list.get(2));
                }
                assertRejectedUnchanged("stored in the DistanceMap under other clusters", list, map, flat,
                        new CompleteLinkageStrategy());
            }
            // the list's own (a, c) pointed at b: its clusters now match the stored pair (a, b)
            List<Cluster> list = leavesABC();
            DistanceMap map = pairs(list, "both");
            map.findByCodePair(list.get(0), list.get(2)).setrCluster(list.get(1));
            assertRejectedUnchanged("stored in the DistanceMap under other clusters", list, map, flat,
                    new CompleteLinkageStrategy());
        }
    }

    /** The same Cluster object twice in the list gave a NaN height (2.0.0: NullPointerException). */
    @Test
    public void builderRejectsSameClusterTwiceInList() {
        for (boolean flat : new boolean[]{false, true}) {
            List<Cluster> list = leavesABC();
            DistanceMap map = pairs(list, "both");
            list.add(list.get(0));
            assertRejectedUnchanged("same Cluster object more than once", list, map, flat,
                    new CompleteLinkageStrategy());
        }
    }

    /** flatAgg checks the pairs even when its threshold allows no merge. */
    @Test
    public void flatAggChecksPairsWithoutMerging() {
        List<Cluster> list = leavesABC();
        DistanceMap map = pairs(list, "both", new int[]{0, 2});
        assertThrows(IllegalArgumentException.class,
                () -> new HierarchyBuilder(list, map).flatAgg(new SingleLinkageStrategy(), 0.5));
        List<Cluster> own = leavesABC();
        assertEquals(3, new HierarchyBuilder(own, pairs(own, "both")).flatAgg(new SingleLinkageStrategy(), 0.5).size());
    }

    /** A hand-made pair (a, a) threw IndexOutOfBoundsException after a had left the list. */
    @Test
    public void builderRejectsPairOfOneClusterWithItself() {
        List<Cluster> list = leavesABC();
        DistanceMap map = pairs(list, "both");
        map.add(new ClusterPair(list.get(0), list.get(0), 0.5));
        assertRejectedUnchanged("holds the same cluster twice", list, map, false, new SingleLinkageStrategy());
    }

    /**
     * HC-27: a map with no pair for a and c, or a leaf d with no pairs at all. After a and b
     * merged, c (or d) had no link to either, so its linkage came from an empty collection:
     * NaN heights for single, complete and weighted linkage, and for average a height of 0
     * with a negative branch, with no error. It must fail on the first call and name the pair.
     */
    @Test
    public void builderRejectsMissingPair() {
        for (boolean flat : new boolean[]{false, true}) {
            for (LinkageStrategy ls : LINKAGES) {
                List<Cluster> list = leavesABC();
                DistanceMap map = pairs(list, "both");
                map.remove(map.findByCodePair(list.get(0), list.get(2)));
                assertRejectedUnchanged("no pair for Cluster a and Cluster c", list, map, flat, ls);
                HierarchyBuilder retried = new HierarchyBuilder(list, map);
                for (int attempt = 0; attempt < 2; attempt++) {
                    assertThrows(IllegalArgumentException.class, () -> retried.agglomerate(ls),
                            "attempt " + attempt);
                }

                List<Cluster> withD = leavesABC();
                DistanceMap mapD = pairs(withD, "both");
                Cluster d = new Cluster("d");
                d.addLeafName("d");
                withD.add(d);
                assertRejectedUnchanged("no pair for Cluster a and Cluster d", withD, mapD, flat, ls);
            }
        }
    }

    private static List<Cluster> leaves(String... names) {
        List<Cluster> list = new ArrayList<Cluster>();
        for (String s : names) {
            Cluster c = new Cluster(s);
            c.addLeafName(s);
            list.add(c);
        }
        return list;
    }

    /**
     * HC-27 with n = 4 and only (b, c) missing, 5 of 6 pairs: the missing pair involves neither
     * the first nor the last cluster and is not the last column, so the search must cover every
     * row and column, and the count must be compared with n(n-1)/2.
     */
    @Test
    public void builderRejectsMissingInnerPair() {
        for (boolean flat : new boolean[]{false, true}) {
            for (LinkageStrategy ls : LINKAGES) {
                List<Cluster> list = leaves("a", "b", "c", "d");
                DistanceMap map = new DistanceMap();
                for (int i = 0; i < 4; i++) {
                    for (int j = i + 1; j < 4; j++) {
                        if (i != 1 || j != 2) {
                            map.add(new ClusterPair(list.get(i), list.get(j), 1.0 + i + j));
                        }
                    }
                }
                assertRejectedUnchanged("no pair for Cluster b and Cluster c", list, map, flat, ls);
            }
        }
    }

    /**
     * HC-27: one pair object added as (a, x), pointed at b with setrCluster and added again. The
     * map stored it under (a, x) and (a, b) and listed it twice, so the count of pairs reached
     * n(n-1)/2 although (c, d) was missing: average linkage gave a root at 2.0 instead of 4.0,
     * with no error, and complete linkage threw IndexOutOfBoundsException.
     */
    @Test
    public void builderRejectsPairObjectAddedTwice() {
        for (boolean flat : new boolean[]{false, true}) {
            for (LinkageStrategy ls : LINKAGES) {
                List<Cluster> list = leaves("a", "b", "c", "d");
                DistanceMap map = new DistanceMap();
                ClusterPair p = new ClusterPair(list.get(0), leaves("x").get(0), 5.0);
                map.add(p);
                p.setrCluster(list.get(1));
                map.add(p);
                for (int[] ij : new int[][]{{0, 2}, {0, 3}, {1, 2}, {1, 3}}) {
                    map.add(new ClusterPair(list.get(ij[0]), list.get(ij[1]), 1.0));
                }
                assertEquals(6, map.list().size(), "pairs listed");
                assertRejectedUnchanged("was added to the DistanceMap more than once", list, map, flat, ls);
            }
        }
    }

    /** The list's own objects in the pairs build the tree, for both linkages above. */
    @Test
    public void builderAcceptsTheListsOwnClusters() {
        Object[][] cases = {{new SingleLinkageStrategy(), 2.0}, {new CompleteLinkageStrategy(), 4.0}};
        for (Object[] c : cases) {
            LinkageStrategy ls = (LinkageStrategy) c[0];
            List<Cluster> list = leavesABC();
            HierarchyBuilder ok = new HierarchyBuilder(list, pairs(list, "both"));
            ok.agglomerate(ls);
            ok.agglomerate(ls);
            assertTrue(ok.isTreeComplete());
            List<String> got = new ArrayList<String>();
            merges(ok.getRootCluster(), got);
            assertEquals(Arrays.asList("[a, b]@1.0", "[a, b, c]@" + c[1]), got, ls.getClass().getSimpleName());
        }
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
