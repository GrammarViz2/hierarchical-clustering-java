# hierarchical-clustering-java — agglomerative clustering and dendrograms in Java

[![Java CI with Maven](https://github.com/GrammarViz2/hierarchical-clustering-java/actions/workflows/maven.yml/badge.svg)](https://github.com/GrammarViz2/hierarchical-clustering-java/actions/workflows/maven.yml)
[![Maven Central](https://img.shields.io/maven-central/v/net.seninp/hierarchical-clustering)](https://central.sonatype.com/artifact/net.seninp/hierarchical-clustering)
[![License](https://img.shields.io/github/license/GrammarViz2/hierarchical-clustering-java)](LICENSE)

An agglomerative hierarchical clustering algorithm in Java, with a Swing dendrogram
component. It supports single (`SingleLinkageStrategy`), complete
(`CompleteLinkageStrategy`), average (`AverageLinkageStrategy`), and weighted
(`WeightedLinkageStrategy`) linkage. The last two names are swapped relative to scipy and R:
`AverageLinkageStrategy` computes WPGMA (scipy `method="weighted"`, R `"mcquitty"`), and
`WeightedLinkageStrategy` computes UPGMA (scipy and R `"average"`). The classes keep their
names until 3.0. This is a maintained fork of
[lbehnke/hierarchical-clustering-java](https://github.com/lbehnke/hierarchical-clustering-java),
whose last release was `com.apporiented:hierarchical-clustering:1.2.0` (2018). Version 2.x
requires Java 21 and has no runtime dependencies. Released under the Apache License 2.0.

**Used by:** [GI](https://github.com/jMotif/GI) (`net.seninp:jmotif-gi`) · [GrammarViz](https://github.com/GrammarViz2/grammarviz2_src)

## Install

From Maven Central (also on [GitHub Packages](https://github.com/GrammarViz2/hierarchical-clustering-java/packages)):

```xml
<dependency>
  <groupId>net.seninp</groupId>
  <artifactId>hierarchical-clustering</artifactId>
  <version>2.0.0</version>
</dependency>
```

Gradle: `implementation("net.seninp:hierarchical-clustering:2.0.0")`

**Migrating from `com.apporiented:hierarchical-clustering`:** change only the dependency
coordinates. The Java package (`com.apporiented.algorithm.clustering`) and the API are
unchanged.

## Usage

### Clustering a distance matrix

Pass a square distance matrix, the cluster names, and a linkage strategy:

```java
import com.apporiented.algorithm.clustering.*;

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
```

Only the upper triangle, `distances[i][j]` for `i < j`, is read; the diagonal and the lower
triangle are ignored, so the matrix need not be symmetric. From 2.1.0 (see the
[changelog](CHANGELOG.md)), the algorithms throw `IllegalArgumentException` for a NaN,
infinite or negative distance, a row of the wrong length, or a null name.

To pass the same distances as a one-row condensed matrix, in the layout of MATLAB's
[pdist](https://www.mathworks.com/help/stats/pdist.html), use `PDistClusteringAlgorithm`:

```java
import com.apporiented.algorithm.clustering.*;

String[] names = new String[] { "O1", "O2", "O3", "O4", "O5", "O6" };
double[][] pdist = new double[][] {
    { 1, 9, 7, 11, 14, 4, 3, 8, 10, 9, 2, 8, 6, 13, 10 }
};
ClusteringAlgorithm alg = new PDistClusteringAlgorithm();
Cluster cluster = alg.performClustering(pdist, names, new SingleLinkageStrategy());
```

### The result

`performClustering` returns the root `Cluster` of the hierarchy. `cluster.toConsole(0)`
prints the tree; for the single-linkage `PDistClusteringAlgorithm` example above, it prints:

```
clstr#5  distance: distance : 8.00, weight : 6.00
  O6 (leaf)  distance: distance : 0.00, weight : 1.00
  clstr#4  distance: distance : 4.00, weight : 5.00
    clstr#2  distance: distance : 2.00, weight : 2.00
      O3 (leaf)  distance: distance : 0.00, weight : 1.00
      O5 (leaf)  distance: distance : 0.00, weight : 1.00
    clstr#3  distance: distance : 3.00, weight : 3.00
      O4 (leaf)  distance: distance : 0.00, weight : 1.00
      clstr#1  distance: distance : 1.00, weight : 2.00
        O1 (leaf)  distance: distance : 0.00, weight : 1.00
        O2 (leaf)  distance: distance : 0.00, weight : 1.00
```

To draw the dendrogram, give the cluster to the Swing component `DendrogramPanel`:

```java
import com.apporiented.algorithm.clustering.*;
import com.apporiented.algorithm.clustering.visualization.DendrogramPanel;

String[] names = new String[] { "O1", "O2", "O3", "O4", "O5", "O6" };
double[][] pdist = new double[][] {
    { 1, 9, 7, 11, 14, 4, 3, 8, 10, 9, 2, 8, 6, 13, 10 }
};
Cluster cluster = new PDistClusteringAlgorithm().performClustering(pdist, names,
    new SingleLinkageStrategy());

DendrogramPanel dp = new DendrogramPanel();
dp.setModel(cluster);
```

Embedded in a `JFrame`, the panel shows the single-linkage result:

![Screenshot](etc/screenshot2.png "Single linkage")

## Building

```sh
mvn verify
```

Releases go to Maven Central through the Sonatype Central Portal:
`mvn -P release deploy -DperformRelease=true` signs the artifacts with GPG, uploads them,
and validates them; the final Publish is a manual step in the Portal.

## What's new

**2.0.0** (2026-12-02), the first release as `net.seninp:hierarchical-clustering`:

- Includes upstream changes merged after the 1.2.0 release that were never published:
  clustering performance work ([upstream #29](https://github.com/lbehnke/hierarchical-clustering-java/pull/29)),
  cluster naming ([#28](https://github.com/lbehnke/hierarchical-clustering-java/pull/28)), and
  leaf-name fixes ([#35](https://github.com/lbehnke/hierarchical-clustering-java/pull/35)).
- Java 21 (`--release 21`), current Maven plugins, JUnit 5; no runtime dependencies (the
  commons-io test dependency is gone).
- `VCoord` gains a `hashCode()` consistent with `equals()`; its fields are now `final`.
- `Automatic-Module-Name: com.apporiented.algorithm.clustering`.
- GitHub Actions CI replaces Azure Pipelines.

Release notes: [GitHub releases](https://github.com/GrammarViz2/hierarchical-clustering-java/releases).

## License

Licensed under the [Apache License, Version 2.0](LICENSE); see
https://www.apache.org/licenses/LICENSE-2.0. Unless required by applicable law or agreed to
in writing, software distributed under the License is distributed on an "AS IS" BASIS,
WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. See the License for
the specific language governing permissions and limitations under the License.
