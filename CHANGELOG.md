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
