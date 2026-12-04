package com.apporiented.algorithm.clustering.visualization;

import com.apporiented.algorithm.clustering.*;
import org.junit.jupiter.api.Test;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.time.Duration;
import java.util.List;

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

    private static BufferedImage render(DendrogramPanel panel) {
        panel.setSize(400, 300);
        BufferedImage img = new BufferedImage(400, 300, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        try {
            panel.paint(g);
        } finally {
            g.dispose();
        }
        return img;
    }

    private static Cluster readmeTree() {
        return new DefaultClusteringAlgorithm().performClustering(
                SampleClusterData.DISTANCES, SampleClusterData.NAMES, new AverageLinkageStrategy());
    }

    /** HC-2: setShowDistances(true) used to throw IllegalFormatConversionException. */
    @Test
    public void testPaintWithAndWithoutDistanceLabels() {
        BufferedImage[] images = new BufferedImage[2];
        for (int i = 0; i < 2; i++) {
            DendrogramPanel panel = new DendrogramPanel();
            panel.setModel(tree(new double[][]{{0, 1, 2}, {1, 0, 3}, {2, 3, 0}}));
            panel.setShowDistances(i == 1);
            images[i] = assertTimeoutPreemptively(LIMIT, () -> render(panel));
        }
        boolean differ = false;
        for (int x = 0; x < 400 && !differ; x++)
            for (int y = 0; y < 300 && !differ; y++)
                differ = images[0].getRGB(x, y) != images[1].getRGB(x, y);
        assertTrue(differ, "setShowDistances(true) draws nothing extra");
    }

    /** HC-2: the label is the node's distance value with two decimals, and only on internal nodes. */
    @Test
    public void testDistanceLabelText() {
        Cluster root = readmeTree();
        ClusterComponent rootComp = new ClusterComponent(root, false, new VCoord(0, 0.5));
        assertEquals(String.format("%.2f", 10.75), rootComp.distanceLabel(true));
        assertNull(rootComp.distanceLabel(false));
        Cluster leaf = root.getChildren().get(0).isLeaf() ? root.getChildren().get(0) : root.getChildren().get(1);
        assertNull(new ClusterComponent(leaf, true, new VCoord(0, 0.5)).distanceLabel(true));
    }

    /** HC-26: ticks are measured from the right end, so they do not drift; the left end gets one. */
    @Test
    public void testTickPositions() {
        List<Integer> ticks = DendrogramPanel.tickPositions(380, 20, 2.5);
        // truncating at every step would give 380, 377, 374, 371, ...
        assertEquals(List.of(380, 377, 375, 372, 370), ticks.subList(0, 5));
        assertEquals(145, ticks.size());
        assertEquals(20, ticks.get(144));
        assertEquals(List.of(380, 344, 308, 272, 236, 200, 164, 128, 92, 56, 20),
                DendrogramPanel.tickPositions(380, 20, 36));
        assertEquals(List.of(380), DendrogramPanel.tickPositions(380, 20, Double.NaN));
        assertEquals(List.of(380), DendrogramPanel.tickPositions(380, 20, 0));
        assertEquals(List.of(), DendrogramPanel.tickPositions(10, 20, 2.5));
    }

    /** Ticks closer than 1 px are thinned, so at most one tick per pixel is drawn. */
    @Test
    public void testTickStride() {
        assertEquals(1, DendrogramPanel.tickStride(2.5));
        assertEquals(1, DendrogramPanel.tickStride(1));
        assertEquals(4, DendrogramPanel.tickStride(0.3));
        assertEquals(1, DendrogramPanel.tickStride(Double.NaN));
        assertEquals(1, DendrogramPanel.tickStride(0));
        for (double d : new double[]{1e-3, 1e-6, 1e-9, 1e-300})
            assertTrue(d * DendrogramPanel.tickStride(d) >= 1 - 1e-9, "stride for " + d);
    }

    /** A sub-pixel scaleValueInterval took 9 s per paint at 1e-6, linear in height / interval. */
    @Test
    public void testTinyScaleIntervalPaintsQuickly() {
        DendrogramPanel panel = new DendrogramPanel();
        panel.setModel(readmeTree());
        render(panel);  // load fonts outside the timed paint
        for (double interval : new double[]{1e-6, 1e-12}) {
            panel.setScaleValueInterval(interval);
            assertTimeoutPreemptively(Duration.ofMillis(1000), () -> render(panel), "interval " + interval);
        }
    }

    /**
     * HC-26: negative heights used to hang paint() in the scale loop; they are now rejected.
     * The clustering algorithms reject negative distances (HC-6), so the trees are edited by hand.
     */
    @Test
    public void testNegativeHeightsAreRejected() {
        Cluster negativeRoot = tree(new double[][]{{0, 1, 2}, {1, 0, 3}, {2, 3, 0}});
        negativeRoot.getDistance().setDistance(-2.0);
        Cluster negativeInner = tree(new double[3][3]);
        Cluster inner = negativeInner.getChildren().get(0).isLeaf()
                ? negativeInner.getChildren().get(1) : negativeInner.getChildren().get(0);
        inner.getDistance().setDistance(-1.0);
        for (Cluster t : new Cluster[]{negativeRoot, negativeInner}) {
            DendrogramPanel panel = new DendrogramPanel();
            assertTimeoutPreemptively(LIMIT, () -> assertThrows(IllegalArgumentException.class, () -> {
                panel.setModel(t);
                paint(panel);
            }));
        }
    }

    /** HC-11: setModel(null) threw NullPointerException; it now clears the panel back to "No data". */
    @Test
    public void testSetModelNullClearsPanel() {
        BufferedImage empty = render(new DendrogramPanel());
        DendrogramPanel panel = new DendrogramPanel();
        panel.setModel(readmeTree());
        BufferedImage drawn = render(panel);
        assertDoesNotThrow(() -> panel.setModel(null));
        assertNull(panel.getModel());
        BufferedImage cleared = render(panel);
        boolean drawnDiffers = false, clearedDiffers = false;
        for (int x = 0; x < 400; x++)
            for (int y = 0; y < 300; y++) {
                drawnDiffers |= drawn.getRGB(x, y) != empty.getRGB(x, y);
                clearedDiffers |= cleared.getRGB(x, y) != empty.getRGB(x, y);
            }
        assertTrue(drawnDiffers, "the tree draws nothing");
        assertFalse(clearedDiffers, "a cleared panel differs from a panel that never had a model");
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
