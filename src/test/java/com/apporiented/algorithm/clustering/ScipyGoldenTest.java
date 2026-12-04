package com.apporiented.algorithm.clustering;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * HC-12: tree shapes and heights checked against scipy 1.18.1, an oracle independent of the
 * library's update rules (NaiveReferenceTest re-implements those rules). Golden data:
 * src/test/resources/scipy-golden.txt. Each tree is compared as the set of merged leaf sets
 * with their heights, which fixes the shape; child order is not compared.
 */
public class ScipyGoldenTest {

    private static final double EPS = 1e-9;

    /** 10 points, numpy RandomState(20261204).uniform(0, 10, (10, 2)) rounded to 2 decimals. */
    private static final double[][] POINTS = {{3.87, 9.39}, {0.97, 3.37}, {2.31, 1.05}, {5.12, 3.0},
            {3.9, 9.69}, {0.44, 8.88}, {2.65, 2.02}, {4.53, 9.98}, {7.53, 1.42}, {7.33, 3.76}};

    private static final class Golden {
        final Map<String, Double> merges = new HashMap<>();
        final Map<Double, Set<String>> flats = new LinkedHashMap<>();
    }

    /** "dataset method" -> golden data */
    private static final Map<String, Golden> GOLDEN = load();

    private static Map<String, Golden> load() {
        Map<String, Golden> out = new HashMap<>();
        try (InputStream in = ScipyGoldenTest.class.getResourceAsStream("/scipy-golden.txt");
             BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            for (String line; (line = r.readLine()) != null; ) {
                if (line.startsWith("#") || line.isBlank()) continue;
                String[] f = line.split(" ", 5);
                Golden g = out.computeIfAbsent(f[0] + " " + f[1], k -> new Golden());
                double value = Double.parseDouble(f[3]);
                if (f[2].equals("merge")) g.merges.put(f[4], value);
                else g.flats.put(value, new HashSet<>(Arrays.asList(f[4].split("\\|"))));
            }
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        return out;
    }

    private static double[][] matrix(String dataset) {
        if (dataset.equals("readme")) return SampleClusterData.DISTANCES;
        int n = POINTS.length;
        double[][] d = new double[n][n];
        for (int i = 0; i < n; i++)
            for (int j = 0; j < n; j++) {
                double dx = POINTS[i][0] - POINTS[j][0], dy = POINTS[i][1] - POINTS[j][1];
                d[i][j] = Math.sqrt(dx * dx + dy * dy);
            }
        return d;
    }

    private static String[] names(String dataset) {
        if (dataset.equals("readme")) return SampleClusterData.NAMES;
        String[] s = new String[POINTS.length];
        for (int i = 0; i < s.length; i++) s[i] = "p" + i;
        return s;
    }

    private static double[][] condensed(double[][] d) {
        int n = d.length;
        double[] c = new double[n * (n - 1) / 2];
        int k = 0;
        for (int i = 0; i < n; i++) for (int j = i + 1; j < n; j++) c[k++] = d[i][j];
        return new double[][]{c};
    }

    /** The library's class for a scipy method; Average and Weighted are swapped (HC-3). */
    private static LinkageStrategy strategy(String scipyMethod) {
        switch (scipyMethod) {
            case "single": return new SingleLinkageStrategy();
            case "complete": return new CompleteLinkageStrategy();
            case "weighted": return new AverageLinkageStrategy();
            case "average": return new WeightedLinkageStrategy();
            default: throw new IllegalArgumentException(scipyMethod);
        }
    }

    /** Leaves found by walking the children (not getLeafNames()), sorted, as "[a, b]". */
    private static List<String> walk(Cluster c, Map<String, Double> merges) {
        List<String> out = new ArrayList<>();
        if (c.isLeaf()) {
            out.add(c.getName());
            return out;
        }
        for (Cluster ch : c.getChildren()) out.addAll(walk(ch, merges));
        Collections.sort(out);
        if (merges != null) merges.put(out.toString(), c.getDistanceValue());
        return out;
    }

    private static void assertTree(Golden g, Cluster root, String where) {
        Map<String, Double> merges = new HashMap<>();
        walk(root, merges);
        assertEquals(g.merges.keySet(), merges.keySet(), where);
        for (Map.Entry<String, Double> e : g.merges.entrySet())
            assertEquals(e.getValue(), merges.get(e.getKey()), EPS, where + " " + e.getKey());
    }

    private static Set<String> flatKeys(List<Cluster> clusters) {
        Set<String> out = new HashSet<>();
        for (Cluster c : clusters) out.add(walk(c, null).toString());
        return out;
    }

    @ParameterizedTest(name = "{0} {1}")
    @CsvSource({"readme, single", "readme, complete", "readme, weighted", "readme, average",
            "points, single", "points, complete", "points, weighted", "points, average"})
    public void fullTreeMatchesScipy(String dataset, String method) {
        Golden g = GOLDEN.get(dataset + " " + method);
        assertNotNull(g);
        assertEquals(names(dataset).length - 1, g.merges.size());
        double[][] d = matrix(dataset);
        String[] names = names(dataset);
        double[] unit = new double[names.length];
        Arrays.fill(unit, 1);
        assertTree(g, new DefaultClusteringAlgorithm().performClustering(d, names, strategy(method)), "Default");
        assertTree(g, new PDistClusteringAlgorithm().performClustering(condensed(d), names, strategy(method)), "PDist");
        assertTree(g, new DefaultClusteringAlgorithm().performWeightedClustering(d, names, unit, strategy(method)),
                "Default weighted, unit weights");
    }

    @ParameterizedTest(name = "{0} {1}")
    @CsvSource({"readme, single", "readme, complete", "readme, weighted", "readme, average",
            "points, single", "points, complete", "points, weighted", "points, average"})
    public void flatClusteringMatchesScipyFcluster(String dataset, String method) {
        Golden g = GOLDEN.get(dataset + " " + method);
        assertFalse(g.flats.isEmpty());
        double[][] d = matrix(dataset);
        String[] names = names(dataset);
        for (Map.Entry<Double, Set<String>> e : g.flats.entrySet()) {
            double t = e.getKey();
            assertEquals(e.getValue(), flatKeys(new DefaultClusteringAlgorithm()
                    .performFlatClustering(d, names, strategy(method), t)), "Default t=" + t);
            assertEquals(e.getValue(), flatKeys(new PDistClusteringAlgorithm()
                    .performFlatClustering(condensed(d), names, strategy(method), t)), "PDist t=" + t);
        }
    }
}
