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
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

public class WeightedClusteringAlgorithmTest {
	public static final double[][] DISTANCES = new double[][] { // A--B-C--D
	{ 0, 2, 3, 5 }, { 2, 0, 1, 3 }, { 3, 1, 0, 2 }, { 5, 3, 2, 0 } };
	public static final String[] NAMES = new String[] { "A", "B", "C", "D" };
	public static final double[] WEIGHTSA = new double[] { 1, 100, 1, 1 }; // weight on B, D should be alone
	public static final double[] WEIGHTSD = new double[] { 1, 1, 100, 1 };// weight on C, A should be alone

	@Test
	public void testClusteringAvgLink() {
		ClusteringAlgorithm alg = new DefaultClusteringAlgorithm();
		Cluster ca = alg.performWeightedClustering(DISTANCES, NAMES, WEIGHTSA, new WeightedLinkageStrategy());
		Assertions.assertEquals("D", ca.getChildren().get(0).getName());
		Cluster cd = alg.performWeightedClustering(DISTANCES, NAMES, WEIGHTSD, new WeightedLinkageStrategy());
		Assertions.assertEquals("A", cd.getChildren().get(0).getName());
	}

	/** The leaves below a node, found by walking the tree; sorted. */
	private static List<String> walk(Cluster c) {
		List<String> out = new ArrayList<>();
		if (c.isLeaf()) out.add(c.getName());
		for (Cluster ch : c.getChildren()) out.addAll(walk(ch));
		Collections.sort(out);
		return out;
	}

	private static void assertLeafNames(Cluster c) {
		List<String> names = new ArrayList<>(c.getLeafNames());
		Collections.sort(names);
		Assertions.assertEquals(walk(c), names, "getLeafNames() of " + c.getName());
		for (Cluster ch : c.getChildren()) assertLeafNames(ch);
	}

	/** HC-8: performWeightedClustering built leaves without leaf names, so getLeafNames() was empty everywhere. */
	@Test
	public void testLeafNames() {
		ClusteringAlgorithm alg = new DefaultClusteringAlgorithm();
		for (LinkageStrategy s : new LinkageStrategy[] { new WeightedLinkageStrategy(), new AverageLinkageStrategy() }) {
			Cluster root = alg.performWeightedClustering(DISTANCES, NAMES, WEIGHTSA, s);
			Assertions.assertEquals(4, root.getLeafNames().size());
			assertLeafNames(root);
		}
	}
}
