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

import java.util.ArrayList;
import java.util.List;

/**
 * Clusters a condensed distance matrix: one row holding the n(n-1)/2 pairwise distances in the
 * order of MATLAB's pdist and scipy's squareform. Each method throws
 * {@link IllegalArgumentException} for a null or empty matrix, a row of the wrong length, a null
 * or empty name array, a null or duplicate name, a missing linkage strategy, or a NaN, infinite or negative
 * distance. Only the first row is read and checked; further rows are ignored.
 * {@link #performWeightedClustering} ignores the weights and does not check them (HC-9).
 */
public class PDistClusteringAlgorithm implements ClusteringAlgorithm {

    @Override
    public Cluster performClustering(double[][] distances,
                                     String[] clusterNames, LinkageStrategy linkageStrategy) {

        checkArguments(distances, clusterNames, linkageStrategy);

        /* Setup model */
        List<Cluster> clusters = createClusters(clusterNames);
        DistanceMap linkages = createLinkages(distances, clusters);

        /* Process */
        HierarchyBuilder builder = new HierarchyBuilder(clusters, linkages);
        while (!builder.isTreeComplete()) {
            builder.agglomerate(linkageStrategy);
        }

        return builder.getRootCluster();
    }

    @Override
    public List<Cluster> performFlatClustering(double[][] distances,
                                     String[] clusterNames, LinkageStrategy linkageStrategy, Double threshold) {

        checkArguments(distances, clusterNames, linkageStrategy);
        InputChecks.checkThreshold(threshold);

        /* Setup model */
        List<Cluster> clusters = createClusters(clusterNames);
        DistanceMap linkages = createLinkages(distances, clusters);

        /* Process */
        HierarchyBuilder builder = new HierarchyBuilder(clusters, linkages);
        return builder.flatAgg(linkageStrategy, threshold);
    }

    private static void checkArguments(double[][] distances, String[] clusterNames,
                                       LinkageStrategy linkageStrategy) {
        if (distances == null || distances.length == 0) {
            throw new IllegalArgumentException("Invalid distance matrix");
        }
        if (distances[0] == null) {
            throw new IllegalArgumentException("Invalid distance matrix: row 0 is null");
        }
        InputChecks.checkNamesNotNull(clusterNames);
        if (clusterNames.length == 0) {
            throw new IllegalArgumentException("No items to cluster");
        }
        int expected = clusterNames.length * (clusterNames.length - 1) / 2;
        if (distances[0].length != expected) {
            throw new IllegalArgumentException("Invalid cluster name array: " + clusterNames.length
                    + " names need " + expected + " distances, got " + distances[0].length);
        }
        if (linkageStrategy == null) {
            throw new IllegalArgumentException("Undefined linkage strategy");
        }
        InputChecks.checkNamesUnique(clusterNames);
        for (int k = 0; k < distances[0].length; k++) {
            InputChecks.checkDistance(distances[0][k], k);
        }
    }

    @Override
    public Cluster performWeightedClustering(double[][] distances, String[] clusterNames,
                                             double[] weights, LinkageStrategy linkageStrategy) {
        return performClustering(distances, clusterNames, linkageStrategy);
    }

    private DistanceMap createLinkages(double[][] distances,
                                       List<Cluster> clusters) {
        DistanceMap linkages = new DistanceMap();
        for (int col = 0; col < clusters.size(); col++) {
            Cluster cluster_col = clusters.get(col);
            for (int row = col + 1; row < clusters.size(); row++) {
                ClusterPair link = new ClusterPair();
                Double d = distances[0][accessFunction(row, col,
                        clusters.size())];
                link.setLinkageDistance(d);
                link.setlCluster(cluster_col);
                link.setrCluster(clusters.get(row));
                linkages.add(link);
            }
        }
        return linkages;
    }

    private List<Cluster> createClusters(String[] clusterNames) {
        List<Cluster> clusters = new ArrayList<Cluster>();
        for (String clusterName : clusterNames) {
            Cluster cluster = new Cluster(clusterName);
            cluster.addLeafName(clusterName);
            clusters.add(cluster);
        }
        return clusters;
    }

    // Credit to this function goes to
    // http://stackoverflow.com/questions/13079563/how-does-condensed-distance-matrix-work-pdist
    private static int accessFunction(int i, int j, int n) {
        return n * j - j * (j + 1) / 2 + i - 1 - j;
    }

}
