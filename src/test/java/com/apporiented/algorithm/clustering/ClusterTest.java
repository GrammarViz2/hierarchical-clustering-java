/*******************************************************************************
 * Copyright 2013 Lars Behnke
 * 
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 * 
 *   http://www.apache.org/licenses/LICENSE-2.0
 * 
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 ******************************************************************************/

package com.apporiented.algorithm.clustering;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class ClusterTest {

    private Cluster cluster;
    
    @BeforeEach
    public void setup() {
        ClusteringAlgorithm alg = new DefaultClusteringAlgorithm();
        cluster = alg.performClustering(SampleClusterData.DISTANCES, SampleClusterData.NAMES,
                new AverageLinkageStrategy());
    }
    
    @Test
    public void testCountLeafs() throws Exception {
        int leafs = cluster.countLeafs();
        assertEquals(6, leafs);
        assertEquals("clstr#5", cluster.getName());
    }
    
    @Test
    public void testGetTotalDistance() throws Exception {
        // getTotalDistance adds the heights down the first-child chain. The root (WPGMA height
        // 10.75) has the leaf O6 first; clstr#4 (7.75) has clstr#2 (2.0) first, then O3 (0.0).
        // The heights are exact in binary, so the sums compare exactly.
        assertEquals(10.75, cluster.getTotalDistance(), 0.0);
        assertEquals("clstr#5", cluster.getName());
        Cluster clstr4 = cluster.getChildren().get(1);
        assertEquals("clstr#4", clstr4.getName());
        assertEquals(9.75, clstr4.getTotalDistance(), 0.0);
    }

    @Test
    public void testToConsolePrintsReadmeTree() {
        // The README's toConsole example: single linkage on the condensed README matrix.
        double[][] pdist = new double[][] { { 1, 9, 7, 11, 14, 4, 3, 8, 10, 9, 2, 8, 6, 13, 10 } };
        Cluster single = new PDistClusteringAlgorithm().performClustering(pdist,
                SampleClusterData.NAMES, new SingleLinkageStrategy());
        String expected = String.join(System.lineSeparator(),
                "clstr#5  distance: distance : 8.00, weight : 6.00",
                "  O6 (leaf)  distance: distance : 0.00, weight : 1.00",
                "  clstr#4  distance: distance : 4.00, weight : 5.00",
                "    clstr#2  distance: distance : 2.00, weight : 2.00",
                "      O3 (leaf)  distance: distance : 0.00, weight : 1.00",
                "      O5 (leaf)  distance: distance : 0.00, weight : 1.00",
                "    clstr#3  distance: distance : 3.00, weight : 3.00",
                "      O4 (leaf)  distance: distance : 0.00, weight : 1.00",
                "      clstr#1  distance: distance : 1.00, weight : 2.00",
                "        O1 (leaf)  distance: distance : 0.00, weight : 1.00",
                "        O2 (leaf)  distance: distance : 0.00, weight : 1.00",
                "");
        assertEquals(expected, console(single, 0));
        // A starting indent of 1 puts two more spaces before every line.
        assertEquals(expected.replaceAll("(?m)^(?=.)", "  "), console(single, 1));
    }

    /** Runs toConsole with System.out redirected and returns what it printed. */
    private static String console(Cluster c, int indent) {
        PrintStream saved = System.out;
        ByteArrayOutputStream buf = new ByteArrayOutputStream();
        try (PrintStream out = new PrintStream(buf, true, StandardCharsets.UTF_8)) {
            System.setOut(out);
            c.toConsole(indent);
        } finally {
            System.setOut(saved);
        }
        return buf.toString(StandardCharsets.UTF_8);
    }
}
