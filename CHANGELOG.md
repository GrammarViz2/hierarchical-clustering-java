# Changelog

Release notes for 2.0.0 and earlier are in the README ("What's new") and on the
[GitHub releases](https://github.com/GrammarViz2/hierarchical-clustering-java/releases) page.

## 2.1.0 (unreleased)

A minor release, not a patch: 2.1.0 rejects input that 2.0.0 accepted (see "Changed").

Master is now on 2.1.0-SNAPSHOT. It carried the released version 2.0.0 after the release,
so a local `mvn install` from master shadowed the Central artifact (HC-25).

### Changed

- `DefaultClusteringAlgorithm` and `PDistClusteringAlgorithm` check their input and throw
  `IllegalArgumentException` with a message that names the row, index or entry (HC-6):
  - a null name array or a null name: 2.0.0 threw `NullPointerException`, at once or later;
  - a matrix row that is null or has the wrong length: 2.0.0 threw `NullPointerException`
    for a null row and `ArrayIndexOutOfBoundsException` for a short one, and read a long row
    without complaint;
  - a NaN, infinite or negative distance: 2.0.0 built a tree from it; with negative distances
    `DendrogramPanel` then rejects the tree;
  - in `DefaultClusteringAlgorithm.performWeightedClustering`, a null weights array (2.0.0:
    `NullPointerException`) or a weight that is zero, negative, NaN or infinite (2.0.0 accepted
    it). With `WeightedLinkageStrategy`, merging two zero-weight clusters gave a 0/0 = NaN
    height. `PDistClusteringAlgorithm.performWeightedClustering` still ignores its weights and
    does not check them (HC-9);
  - in `performFlatClustering`, a null threshold (2.0.0: `NullPointerException`) or a NaN one
    (2.0.0 returned every item as its own cluster).

  `DefaultClusteringAlgorithm` reads only the upper triangle, `distances[i][j]` for `i < j`,
  as it always has; the diagonal and the lower triangle are neither read nor checked, so an
  upper triangle alone still works and the matrix need not be symmetric. GrammarViz and GI
  fill the whole square matrix, with zeros on the diagonal, and for finite input series their
  distances are finite and non-negative; a replay of their call pattern with only the upper triangle filled gives
  byte-identical trees (3,000 trees). Trees for valid input do not change. Input that 2.0.0
  accepted and that now fails: NaN, infinite or negative distances, rows longer than the
  matrix, zero, negative, NaN or infinite weights, and a NaN threshold.
- A time series that contains NaN or infinite values can give NaN or infinite distances, and
  clustering then throws `IllegalArgumentException`; 2.0.0 built a meaningless tree from them.
  Callers that let such values into their series should filter them first. For example,
  jmotif-sax's `TSProcessor.readFileColumn` reads "NaN", and any value it cannot parse, as NaN;
  GrammarViz's GUI loader rejects "NaN".
- `PDistClusteringAlgorithm` rejects duplicate names with `IllegalArgumentException`
  ("Duplicate names"), as `DefaultClusteringAlgorithm` does (HC-5). 2.0.0 accepted
  {a, a, b}, dropped one of the pairs with a message on stderr, and built a tree from the rest.
- `DistanceMap` finds a pair by its two `Cluster` objects, not by their names (HC-5), so
  `findByCodePair` given a new `Cluster` with the same name as one in the map returns null.
  The clustering algorithms pass the clusters they created, so their results do not change
  for inputs whose names do not collide (see "Fixed").
- `HierarchyBuilder` requires the pairs in its `DistanceMap` to hold the same `Cluster`
  objects as its cluster list (HC-5). On the first call, `agglomerate` and `flatAgg` check
  the list and every pair in the map, and throw `IllegalArgumentException`, before changing
  the list or the map, if:
  - the list holds the same `Cluster` object more than once (2.0.0 threw
    `NullPointerException`; without the check the tree gets a NaN height);
  - a pair holds a cluster that is not in the list, or holds the same cluster twice;
  - a pair's clusters were changed with `setlCluster` or `setrCluster` after it was added,
    so the map stores it under other clusters;
  - the same pair object was added again after such a change, so the map stores it under
    two pairs of clusters and lists it twice ("was added to the DistanceMap more than
    once"). The second entry can hide a missing pair: for a, b, c, d with (c, d) missing,
    average linkage gave a root at 2.0 instead of 4.0, with no error, and complete linkage
    threw `IndexOutOfBoundsException`; 2.0.0 threw `NullPointerException`. The check also
    rejects such a map when no pair is missing, where 2.0.0 could build a correct tree;
  - the map has no pair for two clusters of the list (HC-27). The message names the first
    missing pair, for example "The DistanceMap has no pair for Cluster a and Cluster c".
    2.0.0 threw `NullPointerException` from `findByCodePair` on the first merge that needed
    the missing pair, and did not throw when no merge needed it: with an empty map,
    `agglomerate` did nothing, so a loop until `isTreeComplete()` never ended, and
    `flatAgg` returned every cluster, as it also did for a threshold below every distance
    in the map. These now throw too. Without the check, a merge finds no link for a
    cluster and computes its linkage from the links it has, or from none: NaN heights for
    single, complete and weighted linkage, a height of 0 with a negative branch for average
    linkage, or a wrong height, with no error.

  A caller that built the pairs from other `Cluster` objects with the same names got a
  correct tree from 2.0.0, which matched pairs by name; without this check such a caller
  would get NaN heights, or wrong heights when only pairs that are never merged hold copies,
  with no error. For a pair of one cluster with itself, 2.0.0 built a tree that held that
  cluster twice. `flatAgg` checks even when its threshold allows no merge. Pairs a caller
  adds to or removes from the map, and clusters it adds to or removes from the list, after
  the first call are not checked. The clustering algorithms build the list and every pair from the same
  objects and are not affected.

### Fixed

- `performWeightedClustering` built its leaves without leaf names, so `getLeafNames()` returned
  an empty list on every node, the root included (HC-8). The weighted path has never set them;
  upstream added them to `performClustering` only, in 2.0.0. Every node now lists its leaves,
  as after `performClustering`. Names, heights, weights and child order do not change.
- `Cluster.toNewickString` wrote wrong branch lengths (HC-10, since the method was added in
  1.2.0): the first child got this node's height and the second this node's weight (its leaf
  count or summed weights), so only a first child that was a leaf got the right length. Each
  child's branch length is now this node's height minus the child's height. Leaf names that
  contain whitespace (including the no-break space) or one of `( ) [ ] ' : ; ,` or `_` are now
  single-quoted, with `'` doubled, as the Newick format requires, and an empty name is written
  as `''`; 2.0.0 wrote names as they were, which broke the output. A node
  with more than two children now gets a comma between every pair of children. The output now
  ends with `;`, as a Newick tree must; called on an inner node, it gives that subtree as a
  complete tree. For the README's single-linkage tree, 2.0.0 wrote
  `(O6:8.0,((O3:2.0,O5:2.0):4.0,(O4:3.0,(O1:1.0,O2:2.0):3.0):5.0):6.0)`; it now writes
  `(O6:8.0,((O3:2.0,O5:2.0):2.0,(O4:3.0,(O1:1.0,O2:1.0):2.0):1.0):4.0);`. On 2,000 random trees
  read back by a Newick parser and compared with scipy, none of the 2.0.0 trees had consistent
  heights; all 2,000 now match.
- `DendrogramPanel.setModel(null)` threw `NullPointerException` (HC-11). It now clears the
  panel, which paints "No data" again.
- `performFlatClustering` merged clusters whose distance was above the threshold, for every
  linkage, in both `DefaultClusteringAlgorithm` and `PDistClusteringAlgorithm` (HC-1).
  Since 2.0.0, `DistanceMap.remove` only flags a pair as removed, but `minDist()` still
  returned the flagged pair's distance, so the threshold check saw a smaller distance than
  the merge that followed. 1.2.0 was correct. On 2000 random matrices 2.0.0 gave a wrong
  result for 192 (single), 1331 (complete), 908 (average) and 866 (weighted); flat results
  now match a naive reference, so on the affected inputs they have more, smaller clusters
  than 2.0.0 returned.
  `performClustering` and `performWeightedClustering` were not affected, and their trees
  do not change.
- `DistanceMap.list()` and `toString()` included removed pairs, `minDist()` returned a
  removed pair's distance, and `findByCodePair` threw `NullPointerException` for a removed
  or unknown pair (HC-27). They now skip removed pairs, and `findByCodePair` returns null.
- `PDistClusteringAlgorithm.performClustering` and `performWeightedClustering` looped forever
  on empty input (HC-4). All three `PDistClusteringAlgorithm` methods now throw
  `IllegalArgumentException`, as `DefaultClusteringAlgorithm` already did;
  `performFlatClustering` used to return an empty list.
- `DendrogramPanel.setShowDistances(true)` made every repaint throw
  `IllegalFormatConversionException`, because `ClusterComponent.paint` formatted a
  `Distance` object with `%.2f` (HC-2, present since before the fork). Distance labels now
  draw.
- `DendrogramPanel.paint` never returned when the tree had negative heights, which nothing
  rejects at input, or when all heights were zero and `borderLeft` was 0 (HC-26).
  `setModel` now throws `IllegalArgumentException` for a tree with a negative height, and
  the scale loop stops after the first tick when the tick interval is zero or NaN. Tick
  positions are now measured from the right end of the scale instead of from the previous
  tick, so ticks that drifted left by up to a pixel per tick now sit at their values.
  The drift used to push the last tick past the left end of the scale; that tick is now
  drawn. With the default 0 decimals it is rounded, so the left end of the README tree
  (height 10.75) reads "11".
  When `setScaleValueInterval` puts ticks less than 1 px apart, only every n-th tick is
  drawn, so ticks stay at least 1 px apart and one paint costs at most one tick per pixel.
  2.0.0 also drew one tick per pixel there, but its labels no longer matched their
  positions.
- `ClusterComponent.paint` threw `NullPointerException` for a leaf built with the public
  constructor, because it read the lazily created children list directly (HC-30).
- A cluster's identity was its name, so some user names gave a wrong tree (HC-5). `DistanceMap`
  keyed each pair by the two names joined with `~~~`, and `HierarchyBuilder` removed merged
  clusters with `List.remove`, which compares names. A user name equal to a generated one
  (`clstr#1`, `clstr#2`, ...) collided with the merged cluster of that number, and names that
  contain `~~~` could give two pairs one key, as `a~~~b` + `c` and `a` + `b~~~c` do. The
  colliding pair was dropped with a "redundant link" message on stderr and the later lookups
  returned the wrong distance. For example, names {clstr#1, a, b, c} gave single-linkage
  heights [1, 5, 7] where {x, a, b, c} gives [1, 3, 5] (complete [1, 6, 7] for [1, 4, 7],
  average [1, 5.5, 7] for [1, 3.5, 6.25], weighted [1, 5.5, 7] for [1, 3.5, 6]). Pairs are now
  keyed by the `Cluster` objects and merged clusters are removed by identity; names are for
  display only. The `~~~` key dates from 1.0 (5019210, July 2014), the `clstr#` names from
  1.1.0 (0ebb6f0, February 2015). **Results change** for inputs with such names: the clustering
  algorithms now give the same tree as for the same matrix with other names. A
  `HierarchyBuilder` whose map holds copied clusters now throws on the first call to
  `agglomerate` or `flatAgg` (see "Changed"). On 300 random matrices (100 of
  them with many tied distances), all four linkages, square, condensed, weighted and flat
  clustering give byte-identical Newick trees and heights before and after. GrammarViz and
  jmotif-gi name their items `0` to `n-1` and are not affected. `Cluster.equals` and
  `hashCode` still compare names.

### Documentation

- The Javadoc of `AverageLinkageStrategy` and `WeightedLinkageStrategy` states what each
  computes: `AverageLinkageStrategy` is WPGMA (scipy "weighted", R "mcquitty") and
  `WeightedLinkageStrategy` is UPGMA (scipy and R "average"). The class names are unchanged
  (HC-3). The stale "TODO Not working correctly" comment on `AverageLinkageStrategy` is gone;
  a test pins both classes' merge heights for the README matrix (roots 10.75 and 11.0).
- The README says that `AverageLinkageStrategy` computes WPGMA (scipy "weighted") and
  `WeightedLinkageStrategy` computes UPGMA (scipy "average"), and that the names stay until
  3.0. It also says that only the upper triangle of the distance matrix is read.
- The Javadoc of `performFlatClustering` says it merges while the smallest distance is less
  than or equal to the threshold, as 1.2.0 did and as scipy's fcluster does; a test pins it.
- The Javadoc of `ClusterPair.setLinkageDistance` says to set the distance before adding the
  pair to a `DistanceMap`. The map orders pairs when they are added and does not reorder a
  pair whose distance changes later, so the clusters can merge in the wrong order with no
  error. 2.0.0 behaves the same way; the code does not change.
- The Javadoc of `Cluster.equals` and `hashCode` says that they compare names, and that this
  stays until 3.0. A leaf the caller names `clstr#1` equals the first merged cluster, which
  `HierarchyBuilder` names `clstr#1`, so a `HashSet` or `HashMap` of a tree's nodes,
  `List.indexOf`, `contains` and `remove` on a list of nodes, and `Cluster.contains` can take
  one for the other. Compare nodes with `==` or use an `IdentityHashMap` to tell them apart.

### Tests

- `ScipyGoldenTest` checks tree shapes and heights against scipy 1.18.1 for single, complete,
  WPGMA and UPGMA linkage, on the README matrix and on 10 random points: full trees from
  `DefaultClusteringAlgorithm`, `PDistClusteringAlgorithm` and `performWeightedClustering`
  with unit weights, and flat clusterings from both algorithms at every threshold between two
  merge heights (HC-12). Before, no test compared trees with an independent implementation:
  `NaiveReferenceTest` checks leaf sets and heights, but against the library's own update
  rules.
- `ClusterTest` checks `toConsole` against the README's single-linkage example, at indent 0
  and 1, and `getTotalDistance` to the exact value: 10.75 for the WPGMA root of the README
  matrix and 9.75 for its subtree `clstr#4`. Before, `toConsole` had no test and
  `getTotalDistance` was cast to `int` and compared with 10, which any value from 10 up to
  11 passed (HC-12).
