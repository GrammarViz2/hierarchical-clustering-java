package com.apporiented.algorithm.clustering.visualization;

import com.apporiented.algorithm.clustering.*;
import org.junit.jupiter.api.Test;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;

/** Paints into a BufferedImage; surefire runs with java.awt.headless=true. */
public class DendrogramPanelTest {

    private static final Duration LIMIT = Duration.ofSeconds(5);
    private static final String[] NAMES = {"A", "B", "C"};

    private static Cluster tree(double[][] d) {
        return new DefaultClusteringAlgorithm().performClustering(d, NAMES, new SingleLinkageStrategy());
    }

    private static void paint(DendrogramPanel panel) {
        panel.setSize(400, 300);
        BufferedImage img = new BufferedImage(400, 300, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        try {
            panel.paint(g);
        } finally {
            g.dispose();
        }
    }

    /** HC-2: setShowDistances(true) used to throw IllegalFormatConversionException. */
    @Test
    public void testPaintWithAndWithoutDistanceLabels() {
        for (boolean show : new boolean[]{false, true}) {
            DendrogramPanel panel = new DendrogramPanel();
            panel.setModel(tree(new double[][]{{0, 1, 2}, {1, 0, 3}, {2, 3, 0}}));
            panel.setShowDistances(show);
            assertTimeoutPreemptively(LIMIT, () -> paint(panel));
        }
    }

    /** HC-26: negative heights used to hang paint() in the scale loop; they are now rejected. */
    @Test
    public void testNegativeHeightsAreRejected() {
        double[][] negative = {{0, -1, -2}, {-1, 0, -3}, {-2, -3, 0}};
        double[][] zeroMixed = {{0, 0, 0}, {0, 0, -1}, {0, -1, 0}};
        for (double[][] d : new double[][][]{negative, zeroMixed}) {
            DendrogramPanel panel = new DendrogramPanel();
            assertTimeoutPreemptively(LIMIT, () -> assertThrows(IllegalArgumentException.class, () -> {
                panel.setModel(tree(d));
                paint(panel);
            }));
        }
    }

    /** HC-26: an all-zero tree gives a NaN tick interval, which used to hang when borderLeft is 0. */
    @Test
    public void testZeroHeightsTerminate() {
        for (int borderLeft : new int[]{20, 0}) {
            DendrogramPanel panel = new DendrogramPanel();
            panel.setBorderLeft(borderLeft);
            panel.setModel(tree(new double[3][3]));
            assertTimeoutPreemptively(LIMIT, () -> paint(panel));
        }
    }

    /** HC-30: a leaf built with the public constructor used to throw NullPointerException in paint(). */
    @Test
    public void testLeafComponentPaints() {
        Graphics2D g = new BufferedImage(100, 100, BufferedImage.TYPE_INT_ARGB).createGraphics();
        try {
            ClusterComponent leaf = new ClusterComponent(new Cluster("A"), true, new VCoord(0.5, 0.5));
            assertDoesNotThrow(() -> leaf.paint(g, 10, 10, 50, 50, false));
        } finally {
            g.dispose();
        }
    }
}
