package com.apporiented.algorithm.clustering;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class DistanceMapTest {
    DistanceMap map = new DistanceMap();
    ClusterPair ab = new ClusterPair(new Cluster("a"), new Cluster("b"), 1.0);
    ClusterPair bc = new ClusterPair(new Cluster("b"), new Cluster("c"), 2.0);
    ClusterPair ca = new ClusterPair(new Cluster("c"), new Cluster("a"), 3.0);

    @Test
    public void testMapWorksWithSameDistance() throws Exception {
        this.map.add(ab);
        this.map.add(ab);  //add the same link twice. This seems to be an error case
        assertEquals(1,this.map.list().size());
        ClusterPair remove = this.map.removeFirst();
        assertNotNull(remove);
        assertEquals(0,this.map.list().size());  //still exists in the map(even though removeFirst will return null now)
        ClusterPair remove2 = this.map.removeFirst();
        assertNull(remove2);
    }
    @Test
    public void testMapRemovalFront() throws Exception {
        this.map.add(ca);
        this.map.add(bc);
        this.map.add(ab);

        ClusterPair removeFirst = this.map.removeFirst();
        assertEquals(ab, removeFirst);
    }
    @Test
    public void testMapRemovalByObjectPollLoop() throws Exception {
        this.map.add(ca);
        this.map.add(bc);
        this.map.add(ab);

        assertTrue(this.map.remove(ab)); //Doesn't actually remove from prioQueue
        ClusterPair removeFirst = this.map.removeFirst();
        assertEquals(bc, removeFirst);  //removeFirst should now skip the ab
    }
    @Test
    public void testMapRemovalByObjectPollLoopHandlesAllEmpty() throws Exception {
        this.map.add(ca);
        this.map.add(bc);
        this.map.add(ab);

        assertTrue(this.map.remove(ab)); //Doesn't actually remove from prioQueue
        assertTrue(this.map.remove(bc)); //Doesn't actually remove from prioQueue
        assertTrue(this.map.remove(ca)); //Doesn't actually remove from prioQueue
        assertFalse(this.map.remove(ab)); //Doesn't actually remove from prioQueue
        ClusterPair removeFirst = this.map.removeFirst();
        assertNull(removeFirst);  //removeFirst should now skip the ab
    }

    /** HC-27: a removed pair must not show in list(), toString(), minDist() or findByCodePair(). */
    @Test
    public void testRemovedPairIsInvisible() throws Exception {
        this.map.add(ab);
        this.map.add(bc);
        this.map.add(ca);

        assertTrue(this.map.remove(ab));
        assertEquals(2, this.map.list().size());
        assertFalse(this.map.list().contains(ab));
        assertFalse(this.map.toString().contains("a~~~b"), this.map.toString());
        assertEquals(2.0, this.map.minDist());
        assertNull(this.map.findByCodePair(ab.getlCluster(), ab.getrCluster()));
        assertSame(bc, this.map.findByCodePair(bc.getrCluster(), bc.getlCluster()));
        assertEquals(bc, this.map.removeFirst());
    }

    /** HC-5: pairs are keyed by the Cluster objects, not by their names. */
    @Test
    public void testPairsAreKeyedByClusterNotName() throws Exception {
        Cluster user = new Cluster("clstr#1");
        Cluster generated = new Cluster("clstr#1");
        Cluster c = new Cluster("c");
        ClusterPair userPair = new ClusterPair(c, user, 1.0);
        ClusterPair generatedPair = new ClusterPair(generated, c, 2.0);
        assertTrue(this.map.add(userPair));
        assertTrue(this.map.add(generatedPair), "a pair with a same-named cluster is a new pair");
        assertSame(userPair, this.map.findByCodePair(user, c));
        assertSame(generatedPair, this.map.findByCodePair(c, generated));
        assertNull(this.map.findByCodePair(new Cluster("c"), new Cluster("clstr#1")));

        // 'a~~~b' + 'c' and 'a' + 'b~~~c' had the same key, 'a~~~b~~~c'
        ClusterPair p1 = new ClusterPair(new Cluster("a~~~b"), new Cluster("c"), 3.0);
        ClusterPair p2 = new ClusterPair(new Cluster("a"), new Cluster("b~~~c"), 4.0);
        assertTrue(this.map.add(p1));
        assertTrue(this.map.add(p2));
        assertEquals(4, this.map.list().size());
        assertTrue(this.map.remove(userPair));
        assertSame(generatedPair, this.map.findByCodePair(generated, c));
    }
}
