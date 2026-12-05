package com.apporiented.algorithm.clustering;

import java.util.*;

/**
 * Container for linkages
 * with the minimal methods needed in the package
 * Created by Alexandre Masselot on 7/18/14.
 * <p>
 * Pairs are keyed by the two {@link Cluster} objects, not by their names, so a user name such
 * as {@code clstr#1} or one that contains {@code ~~~} cannot collide with a generated name or
 * with another pair (HC-5). {@link #findByCodePair} therefore finds a pair only when given the
 * same Cluster objects that the pair holds.
 */
public class DistanceMap {

    private Map<PairKey, Item> pairHash;
    private PriorityQueue<Item> data;

    /** An unordered pair of clusters, compared by object identity. */
    private static final class PairKey {
        private final Cluster a;
        private final Cluster b;

        PairKey(Cluster a, Cluster b) {
            this.a = a;
            this.b = b;
        }

        @Override
        public boolean equals(Object obj) {
            if (!(obj instanceof PairKey)) {
                return false;
            }
            PairKey o = (PairKey) obj;
            return (a == o.a && b == o.b) || (a == o.b && b == o.a);
        }

        @Override
        public int hashCode() {
            // symmetric in a and b
            return System.identityHashCode(a) ^ System.identityHashCode(b);
        }
    }

    private class Item implements Comparable<Item> {
        final ClusterPair pair;
        final PairKey key;
        boolean removed = false;

        Item(ClusterPair p) {
            pair = p;
            key = keyOf(p);
        }

        @Override
        public int compareTo(Item o) {
            return pair.compareTo(o.pair);
        }

        @Override
        public String toString() {
            return displayName(pair.getlCluster().getName(), pair.getrCluster().getName());
        }
    }

    public DistanceMap() {
        data = new PriorityQueue<Item>();
        pairHash = new HashMap<PairKey, Item>();
    }

    public List<ClusterPair> list() {
        List<ClusterPair> l = new ArrayList<ClusterPair>(data.size());
        for (Item clusterPair : data) {
            if (!clusterPair.removed) {
                l.add(clusterPair.pair);
            }
        }
        return l;
    }

    public ClusterPair findByCodePair(Cluster c1, Cluster c2) {
        Item item = pairHash.get(new PairKey(c1, c2));
        return item == null ? null : item.pair;
    }

    public ClusterPair removeFirst() {
        Item poll = data.poll();
        while (poll != null && poll.removed) {
            poll = data.poll();
        }
        if (poll == null) {
            return null;
        }
        ClusterPair link = poll.pair;
        pairHash.remove(poll.key);
        return link;
    }

    public boolean remove(ClusterPair link) {
        Item remove = pairHash.remove(keyOf(link));
        if (remove == null) {
            return false;
        }
        remove.removed = true;
        // data.remove(remove);  // bottleneck
        return true;
    }


    public boolean add(ClusterPair link) {
        Item e = new Item(link);
        Item existingItem = pairHash.get(e.key);
        if (existingItem != null) {
            System.err.println("hashCode = " + existingItem +
                    " adding redundant link:" + link + " (exist:" + existingItem + ")");
            return false;
        } else {
            pairHash.put(e.key, e);
            data.add(e);
            return true;
        }
    }

    /**
     * Peek at the minimum distance among the pairs that have not been removed.
     * @return the minimum distance, or null if no pair is left
     */
    public Double minDist()
    {
        // remove() only flags items (lazy deletion), so drop flagged items from the head first,
        // as removeFirst() does; otherwise the distance of a removed pair is returned.
        Item peek = data.peek();
        while (peek != null && peek.removed) {
            data.poll();
            peek = data.peek();
        }
        if (peek != null)
            return peek.pair.getLinkageDistance();
        else
            return null;
    }

    private static PairKey keyOf(ClusterPair link) {
        return new PairKey(link.getlCluster(), link.getrCluster());
    }

    /** The pair's names, in sorted order, for messages and {@link #toString()} only. */
    private static String displayName(String lName, String rName) {
        if (lName.compareTo(rName) < 0) {
            return lName + "~~~" + rName;
        } else {
            return rName + "~~~" + lName;
        }
    }

    @Override
    public String toString() {
        List<Item> live = new ArrayList<Item>(pairHash.size());
        for (Item item : data) {
            if (!item.removed) {
                live.add(item);
            }
        }
        return live.toString();
    }
}
