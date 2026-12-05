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
import java.util.Collection;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

public class HierarchyBuilder {

    private DistanceMap distances;
    private List<Cluster> clusters;
    private int globalClusterIndex = 0;
    private boolean pairsChecked = false;

    public DistanceMap getDistances() {
        return distances;
    }

    public List<Cluster> getClusters() {
        return clusters;
    }

    public HierarchyBuilder(List<Cluster> clusters, DistanceMap distances) {
        this.clusters = clusters;
        this.distances = distances;
    }

    /**
     * Returns flattened clusters: agglomerates while the smallest linkage distance is
     * less than or equal to the threshold
     * @param linkageStrategy
     * @param threshold
     * @return flat list of clusters
     */
    public List<Cluster> flatAgg(LinkageStrategy linkageStrategy, Double threshold)
    {
        checkPairsOnce();
        while((!isTreeComplete()) && (distances.minDist() != null) && (distances.minDist() <= threshold))
        {
            //System.out.println("Cluster Distances: " + distances.toString());
            //System.out.println("Cluster Size: " + clusters.size());
            agglomerate(linkageStrategy);
        }

        //System.out.println("Final MinDistance: " + distances.minDist());
        //System.out.println("Tree complete: " + isTreeComplete());
        return clusters;
    }

    public void agglomerate(LinkageStrategy linkageStrategy) {
        checkPairsOnce();
        ClusterPair minDistLink = distances.removeFirst();
        if (minDistLink != null) {
            clusters.remove(indexOfSame(minDistLink.getrCluster()));
            clusters.remove(indexOfSame(minDistLink.getlCluster()));

            Cluster oldClusterL = minDistLink.getlCluster();
            Cluster oldClusterR = minDistLink.getrCluster();
            Cluster newCluster = minDistLink.agglomerate(++globalClusterIndex);

            for (Cluster iClust : clusters) {
                ClusterPair link1 = findByClusters(iClust, oldClusterL);
                ClusterPair link2 = findByClusters(iClust, oldClusterR);
                ClusterPair newLinkage = new ClusterPair();
                newLinkage.setlCluster(iClust);
                newLinkage.setrCluster(newCluster);
                Collection<Distance> distanceValues = new ArrayList<Distance>();

                if (link1 != null) {
                    Double distVal = link1.getLinkageDistance();
                    Double weightVal = link1.getOtherCluster(iClust).getWeightValue();
                    distanceValues.add(new Distance(distVal, weightVal));
                    distances.remove(link1);
                }
                if (link2 != null) {
                    Double distVal = link2.getLinkageDistance();
                    Double weightVal = link2.getOtherCluster(iClust).getWeightValue();
                    distanceValues.add(new Distance(distVal, weightVal));
                    distances.remove(link2);
                }

                Distance newDistance = linkageStrategy.calculateDistance(distanceValues);

                newLinkage.setLinkageDistance(newDistance.getDistance());
                distances.add(newLinkage);
            }
            clusters.add(newCluster);
        }
    }

    /**
     * The position of {@code cluster} itself in the list, or -1. List.indexOf would use
     * Cluster.equals, which compares names, and could find a different cluster with the same
     * name (HC-5).
     */
    private int indexOfSame(Cluster cluster) {
        for (int i = 0; i < clusters.size(); i++) {
            if (clusters.get(i) == cluster) {
                return i;
            }
        }
        return -1;
    }

    /**
     * On the first call, checks that the list holds each Cluster object once and that every
     * pair in the map is listed once, holds two different clusters of the list, by identity,
     * and is stored under those clusters; throws IllegalArgumentException otherwise, before the
     * list or the map changes. Pairs are found by their Cluster objects, so a pair holding an equal-named
     * copy of a list entry, or one whose clusters were changed after it was added, would be
     * missed and give wrong heights (HC-5). It also checks that the map holds a pair for every
     * two clusters of the list: with one missing, a merge found no link for a cluster and gave
     * a NaN height, or a wrong one, with no error (HC-27). The pairs this builder adds itself
     * are always valid, so one scan is enough; pairs and clusters a caller adds or removes
     * after the first call are not checked.
     */
    private void checkPairsOnce() {
        if (pairsChecked) {
            return;
        }
        Set<Cluster> inList = Collections.newSetFromMap(new IdentityHashMap<Cluster, Boolean>());
        inList.addAll(clusters);
        if (inList.size() != clusters.size()) {
            throw new IllegalArgumentException("The cluster list holds the same Cluster object more"
                    + " than once");
        }
        List<ClusterPair> pairs = distances.list();
        // A pair object added, changed with setlCluster or setrCluster and added again is
        // stored under two keys and listed twice; each copy passes the checks below.
        Set<ClusterPair> seen = Collections.newSetFromMap(new IdentityHashMap<ClusterPair, Boolean>());
        for (ClusterPair pair : pairs) {
            if (!seen.add(pair)) {
                throw new IllegalArgumentException("Cluster pair " + pair + " was added to the"
                        + " DistanceMap more than once; change a pair's clusters only before"
                        + " adding it to the map");
            }
            Cluster l = pair.getlCluster();
            Cluster r = pair.getrCluster();
            if (l == r) {
                throw new IllegalArgumentException("Cluster pair " + pair
                        + " holds the same cluster twice");
            }
            for (Cluster c : new Cluster[]{l, r}) {
                if (!inList.contains(c)) {
                    throw new IllegalArgumentException("Cluster pair " + pair + " holds " + c
                            + ", which is not in the cluster list; the DistanceMap pairs must hold"
                            + " the same Cluster objects as the list, not copies with the same names");
                }
            }
            if (distances.findByCodePair(l, r) != pair) {
                throw new IllegalArgumentException("Cluster pair " + pair + " is stored in the"
                        + " DistanceMap under other clusters; change a pair's clusters only before"
                        + " adding it to the map");
            }
        }
        // Each pair object above is listed once and stored under its own two list clusters, so
        // the map holds pairs.size() different pairs of the list; fewer than n(n-1)/2 means some
        // are missing.
        long n = clusters.size();
        if (pairs.size() < n * (n - 1) / 2) {
            for (int i = 0; i < clusters.size(); i++) {
                for (int j = i + 1; j < clusters.size(); j++) {
                    if (distances.findByCodePair(clusters.get(i), clusters.get(j)) == null) {
                        throw new IllegalArgumentException("The DistanceMap has no pair for "
                                + clusters.get(i) + " and " + clusters.get(j) + "; it needs a pair"
                                + " for every two clusters in the list");
                    }
                }
            }
        }
        pairsChecked = true;
    }

    private ClusterPair findByClusters(Cluster c1, Cluster c2) {
        return distances.findByCodePair(c1, c2);
    }

    public boolean isTreeComplete() {
        return clusters.size() == 1;
    }

    public Cluster getRootCluster() {
        if (!isTreeComplete()) {
            throw new RuntimeException("No root available");
        }
        return clusters.get(0);
    }

}
