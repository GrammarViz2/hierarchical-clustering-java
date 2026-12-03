hierarchical-clustering-java
============================

[![Java CI with Maven](https://github.com/GrammarViz2/hierarchical-clustering-java/actions/workflows/maven.yml/badge.svg)](https://github.com/GrammarViz2/hierarchical-clustering-java/actions/workflows/maven.yml)
[![Maven Central](https://img.shields.io/maven-central/v/net.seninp/hierarchical-clustering)](https://central.sonatype.com/artifact/net.seninp/hierarchical-clustering)
[![License](https://img.shields.io/github/license/GrammarViz2/hierarchical-clustering-java)](LICENSE)

Implementation of an agglomerative hierarchical clustering algorithm in Java, with a Swing dendrogram component. Supported linkage strategies:
* Single linkage (`SingleLinkageStrategy`)
* Complete linkage (`CompleteLinkageStrategy`)
* Average linkage (`AverageLinkageStrategy`)
* Weighted linkage (`WeightedLinkageStrategy`)

This is a maintained fork of [lbehnke/hierarchical-clustering-java](https://github.com/lbehnke/hierarchical-clustering-java) (last release `com.apporiented:hierarchical-clustering:1.2.0`, 2021), used by [GrammarViz](https://github.com/GrammarViz2/grammarviz2_src). Version 2.x requires Java 21 and has no runtime dependencies.

Installation
------------

From Maven Central (also on [GitHub Packages](https://github.com/GrammarViz2/hierarchical-clustering-java/packages)):

```xml
<dependency>
  <groupId>net.seninp</groupId>
  <artifactId>hierarchical-clustering</artifactId>
  <version>2.0.0</version>
</dependency>
```

Gradle: `implementation("net.seninp:hierarchical-clustering:2.0.0")`

**Migrating from `com.apporiented:hierarchical-clustering`**: change only the dependency coordinates. The Java packages (`com.apporiented.algorithm.clustering`) and API are unchanged.

What you put in
---------------

Pass a distance matrix and a cluster name array along with a linkage strategy to the clustering algorithm:

    String[] names = new String[] { "O1", "O2", "O3", "O4", "O5", "O6" };
    double[][] distances = new double[][] { 
        { 0, 1, 9, 7, 11, 14 },
        { 1, 0, 4, 3, 8, 10 }, 
        { 9, 4, 0, 9, 2, 8 },
        { 7, 3, 9, 0, 6, 13 }, 
        { 11, 8, 2, 6, 0, 10 },
        { 14, 10, 8, 13, 10, 0 }};

    ClusteringAlgorithm alg = new DefaultClusteringAlgorithm();
    Cluster cluster = alg.performClustering(distances, names,
        new AverageLinkageStrategy());

Alternatively, you can pass a [pdist](http://www.mathworks.com/help/stats/pdist.html)-like matrix containing one row:

    String[] names = new String[] { "O1", "O2", "O3", "O4", "O5", "O6" };
    double[][] pdist = new double[][] {
				{1, 9, 7, 11 ,14 ,4 ,3 ,8 ,10 ,9 ,2 ,8 ,6 ,13 ,10}
		};
    ClusteringAlgorithm alg = new PDistClusteringAlgorithm();
    Cluster cluster = alg.performClustering(pdist, names, new SingleLinkageStrategy());

What you get out
----------------

The algorithm creates a *Cluster* instance representing an hierachy of cluster nodes based on their distances.
You may want to visualize the result using the Swing component *DendrogramPanel*:

    DendrogramPanel dp = new DendrogramPanel();
    dp.setModel(cluster);

When embedded into a JFrame the dendrogram panel should display this:

![Screenshot](etc/screenshot2.png "Single linkage")

License
-------
Licensed under the Apache License, Version 2.0 (the "License"); 
you may not use this file except in compliance with the License. 
You may obtain a copy of the License at (http://www.apache.org/licenses/LICENSE-2.0).
Unless required by applicable law or agreed to in writing, software distributed under the License is distributed on an "AS IS" BASIS, 
WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. 
See the License for the specific language governing permissions and limitations under the License.

Building
--------

    mvn verify

Releases go to Maven Central through the Sonatype Central Portal: `mvn -P release deploy -DperformRelease=true` (signs with GPG, uploads and validates; the final Publish is a manual step in the Portal).

Changes
-------

**2.0.0**: first release as `net.seninp:hierarchical-clustering`.
- Includes upstream changes merged after the 1.2.0 release that were never published: clustering performance work (#29), cluster naming (#28), and leaf-name fixes (#35).
- Java 21 (`--release 21`), current Maven plugins, JUnit 5; no runtime dependencies (commons-io test dependency dropped).
- `VCoord`: added `hashCode()` consistent with `equals()`; fields are now `final`.
- `Automatic-Module-Name: com.apporiented.algorithm.clustering`.
- GitHub Actions CI replaces Azure Pipelines.
