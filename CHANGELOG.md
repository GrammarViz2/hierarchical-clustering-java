# Changelog

Release notes for 2.0.0 and earlier are in the README ("What's new") and on the
[GitHub releases](https://github.com/GrammarViz2/hierarchical-clustering-java/releases) page.

## Unreleased

Master is now on 2.0.1-SNAPSHOT. It carried the released version 2.0.0 after the release,
so a local `mvn install` from master shadowed the Central artifact (HC-25).

### Fixed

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
- The Javadoc of `performFlatClustering` says it merges while the smallest distance is less
  than or equal to the threshold, as 1.2.0 did and as scipy's fcluster does; a test pins it.
