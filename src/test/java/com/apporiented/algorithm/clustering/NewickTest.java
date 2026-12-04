package com.apporiented.algorithm.clustering;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

/** HC-10: toNewickString writes parent-minus-child branch lengths and quotes names per the Newick format. */
public class NewickTest {

    private static final double EPS = 1e-9;

    /** A parsed Newick node: a label for leaves, children and their branch lengths for inner nodes. */
    private static final class Node {
        String label;
        final List<Node> children = new ArrayList<>();
        final List<Double> lengths = new ArrayList<>();
        double height;  // filled in by heights()
    }

    /** Minimal Newick reader: quoted and unquoted labels, branch lengths, blanks between tokens. */
    private static final class Parser {
        private final String s;
        private int pos;

        Parser(String s) {
            this.s = s;
        }

        Node parse() {
            Node n = node();
            skipBlanks();
            assertTrue(pos < s.length() && s.charAt(pos) == ';', "';' expected at " + pos + " in " + s);
            pos++;
            skipBlanks();
            assertEquals(s.length(), pos, "trailing input in " + s);
            return n;
        }

        private void skipBlanks() {
            while (pos < s.length() && Character.isWhitespace(s.charAt(pos))) pos++;
        }

        private Node node() {
            skipBlanks();
            Node n = new Node();
            if (s.charAt(pos) == '(') {
                pos++;
                do {
                    n.children.add(node());
                    skipBlanks();
                    assertEquals(':', s.charAt(pos), "branch length expected at " + pos + " in " + s);
                    pos++;
                    n.lengths.add(number());
                    skipBlanks();
                } while (s.charAt(pos++) == ',');
                assertEquals(')', s.charAt(pos - 1), "')' expected at " + (pos - 1) + " in " + s);
            } else {
                n.label = label();
            }
            return n;
        }

        private double number() {
            skipBlanks();
            int start = pos;
            while (pos < s.length() && "+-.0123456789eE".indexOf(s.charAt(pos)) >= 0) pos++;
            return Double.parseDouble(s.substring(start, pos));
        }

        private String label() {
            skipBlanks();
            StringBuilder sb = new StringBuilder();
            if (s.charAt(pos) == '\'') {
                pos++;
                while (true) {
                    char c = s.charAt(pos++);
                    if (c == '\'') {
                        if (pos < s.length() && s.charAt(pos) == '\'') {
                            sb.append('\'');
                            pos++;
                        } else {
                            break;
                        }
                    } else {
                        sb.append(c);
                    }
                }
                return sb.toString();
            }
            while (pos < s.length() && "():;,[]' \t\n".indexOf(s.charAt(pos)) < 0) sb.append(s.charAt(pos++));
            // Newick: an underscore in an unquoted label stands for a blank
            return sb.toString().replace('_', ' ');
        }
    }

    /**
     * Heights from branch lengths, leaves at 0: a parent's height is a child's height plus the
     * branch length, and must agree for every child (the tree is ultrametric).
     */
    private static double heights(Node n) {
        if (n.children.isEmpty()) return n.height = 0;
        double h = Double.NaN;
        for (int i = 0; i < n.children.size(); i++) {
            double fromChild = heights(n.children.get(i)) + n.lengths.get(i);
            if (Double.isNaN(h)) h = fromChild;
            else assertEquals(h, fromChild, EPS, "children disagree on their parent's height");
        }
        return n.height = h;
    }

    private static List<String> leaves(Node n, Map<String, Double> merges) {
        List<String> out = new ArrayList<>();
        if (n.children.isEmpty()) {
            out.add(n.label);
            return out;
        }
        for (Node c : n.children) out.addAll(leaves(c, merges));
        Collections.sort(out);
        merges.put(out.toString(), n.height);
        return out;
    }

    private static List<String> leaves(Cluster c, Map<String, Double> merges) {
        List<String> out = new ArrayList<>();
        if (c.isLeaf()) {
            out.add(c.getName());
            return out;
        }
        for (Cluster ch : c.getChildren()) out.addAll(leaves(ch, merges));
        Collections.sort(out);
        merges.put(out.toString(), c.getDistanceValue());
        return out;
    }

    /** Parses root.toNewickString(indent) and checks it describes the same tree with the same heights. */
    private static void assertRoundTrip(Cluster root, int indent) {
        String newick = root.toNewickString(indent);
        assertTrue(newick.endsWith(";"), newick);
        // a subtree is a complete tree too, and the ';' appears only at the very end
        Cluster inner = root.getChildren().get(0).isLeaf() ? root.getChildren().get(1) : root.getChildren().get(0);
        String sub = inner.toNewickString(indent);
        assertTrue(sub.endsWith(";") && newick.contains(sub.substring(0, sub.length() - 1)), sub);
        Node parsed = new Parser(newick).parse();
        heights(parsed);
        Map<String, Double> expected = new HashMap<>();
        Map<String, Double> actual = new HashMap<>();
        assertEquals(leaves(root, expected), leaves(parsed, actual), newick);
        assertEquals(expected.keySet(), actual.keySet(), newick);
        for (Map.Entry<String, Double> e : expected.entrySet())
            assertEquals(e.getValue(), actual.get(e.getKey()), EPS, newick + " at " + e.getKey());
    }

    private static Cluster readmeTree(LinkageStrategy strategy) {
        return new DefaultClusteringAlgorithm().performClustering(
                SampleClusterData.DISTANCES, SampleClusterData.NAMES, strategy);
    }

    /** The README single-linkage tree; 2.0.0 wrote (O6:8.0,((O3:2.0,O5:2.0):4.0,(O4:3.0,(O1:1.0,O2:2.0):3.0):5.0):6.0). */
    @Test
    public void readmeSingleLinkageGolden() {
        Cluster root = new PDistClusteringAlgorithm().performClustering(
                new double[][]{{1, 9, 7, 11, 14, 4, 3, 8, 10, 9, 2, 8, 6, 13, 10}},
                SampleClusterData.NAMES, new SingleLinkageStrategy());
        assertEquals("(O6:8.0,((O3:2.0,O5:2.0):2.0,(O4:3.0,(O1:1.0,O2:1.0):2.0):1.0):4.0);",
                root.toNewickString(0));
    }

    @Test
    public void branchLengthsGiveTheTreeHeights() {
        for (LinkageStrategy s : new LinkageStrategy[]{new SingleLinkageStrategy(), new CompleteLinkageStrategy(),
                new AverageLinkageStrategy(), new WeightedLinkageStrategy()}) {
            assertRoundTrip(readmeTree(s), 0);
            assertRoundTrip(readmeTree(s), 2);
        }
    }

    @Test
    public void namesAreQuotedWhereNeeded() {
        String[] names = {"plain", "two words", "f(x)", "a:b", "c,d", "it's", "snake_case", "semi;colon", "[x]",
                "tab\there", "new\nline", "no\u00a0break", ""};
        int n = names.length;
        double[][] d = new double[n][n];
        for (int i = 0; i < n; i++)
            for (int j = i + 1; j < n; j++)
                d[i][j] = d[j][i] = 1 + i + 0.1 * j;
        Cluster root = new DefaultClusteringAlgorithm().performClustering(d, names, new CompleteLinkageStrategy());
        String newick = root.toNewickString(0);
        assertTrue(newick.contains("plain:"), newick);
        assertTrue(newick.contains("'it''s'"), newick);
        assertTrue(newick.contains("'snake_case'"), newick);
        assertTrue(newick.contains("'tab\there'"), newick);
        assertTrue(newick.contains("'new\nline'"), newick);
        assertTrue(newick.contains("'no\u00a0break'"), newick);
        assertTrue(newick.contains("('':") || newick.contains(",'':"), "empty name not written as '': " + newick);
        assertRoundTrip(root, 0);
        assertRoundTrip(root, 1);
    }

    /** Every pair of children is separated by a comma; 2.0.0 put one only after the first child. */
    @Test
    public void threeChildrenGetTwoCommas() {
        Cluster root = new Cluster("r");
        root.setDistance(new Distance(1.0));
        for (String name : new String[]{"A", "B", "C"}) root.addChild(new Cluster(name));
        assertEquals("(A:1.0,B:1.0,C:1.0);", root.toNewickString(0));
    }

    @Test
    public void aLeafIsJustItsName() {
        assertEquals("A;", new Cluster("A").toNewickString(0));
        assertEquals("'A B';", new Cluster("A B").toNewickString(0));
        assertEquals("  A  ;", new Cluster("A").toNewickString(2));
    }
}
