/*******************************************************************************
 * Copyright 2013 Lars Behnke
 * <p/>
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 * <p/>
 * http://www.apache.org/licenses/LICENSE-2.0
 * <p/>
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 ******************************************************************************/

package com.apporiented.algorithm.clustering;

import java.util.ArrayList;
import java.util.List;

public class Cluster
{

    private String name;

    private Cluster parent;

    private List<Cluster> children;

    private List<String> leafNames;

    private Distance distance = new Distance();


    public Cluster(String name)
    {
        this.name = name;
        leafNames = new ArrayList<String>();
    }

    public Distance getDistance()
    {
        return distance;
    }

    public Double getWeightValue()
    {
        return distance.getWeight();
    }

    public Double getDistanceValue()
    {
        return distance.getDistance();
    }

    public void setDistance(Distance distance)
    {
        this.distance = distance;
    }

    public List<Cluster> getChildren()
    {
        if (children == null)
        {
            children = new ArrayList<Cluster>();
        }

        return children;
    }

    public void addLeafName(String lname)
    {
        leafNames.add(lname);
    }

    public void appendLeafNames(List<String> lnames)
    {
        leafNames.addAll(lnames);
    }

    public List<String> getLeafNames()
    {
        return leafNames;
    }

    public void setChildren(List<Cluster> children)
    {
        this.children = children;
    }

    public Cluster getParent()
    {
        return parent;
    }

    public void setParent(Cluster parent)
    {
        this.parent = parent;
    }


    public String getName()
    {
        return name;
    }

    public void setName(String name)
    {
        this.name = name;
    }

    public void addChild(Cluster cluster)
    {
        getChildren().add(cluster);

    }

    public boolean contains(Cluster cluster)
    {
        return getChildren().contains(cluster);
    }

    @Override
    public String toString()
    {
        return "Cluster " + name;
    }

    /**
     * Two clusters are equal when they are of the same class and their names are equal (two
     * null names count as equal), so a subclass instance never equals a {@code Cluster} of the
     * same name. This stays until 3.0, and it has a pitfall: a leaf named {@code clstr#1} by the
     * caller equals the first merged cluster, which {@link HierarchyBuilder} names {@code clstr#1}. A
     * {@code HashSet} or {@code HashMap} of a tree's nodes, {@code List.indexOf}, {@code contains} and
     * {@code remove} on a list of nodes, and {@link #contains}, can then take one for the other.
     * The clustering code compares clusters by identity; to tell nodes apart, compare them with
     * {@code ==} or use an {@code IdentityHashMap}.
     */
    @Override
    public boolean equals(Object obj)
    {
        if (this == obj)
        {
            return true;
        }
        if (obj == null)
        {
            return false;
        }
        if (getClass() != obj.getClass())
        {
            return false;
        }
        Cluster other = (Cluster) obj;
        if (name == null)
        {
            if (other.name != null)
            {
                return false;
            }
        } else if (!name.equals(other.name))
        {
            return false;
        }
        return true;
    }

    /**
     * The hash of the name, so clusters with the same name share it; see {@link #equals} for
     * the pitfall this brings.
     */
    @Override
    public int hashCode()
    {
        return (name == null) ? 0 : name.hashCode();
    }

    public boolean isLeaf()
    {
        return getChildren().size() == 0;
    }

    public int countLeafs()
    {
        return countLeafs(this, 0);
    }

    public int countLeafs(Cluster node, int count)
    {
        if (node.isLeaf()) count++;
        for (Cluster child : node.getChildren())
        {
            count += child.countLeafs();
        }
        return count;
    }

    public void toConsole(int indent)
    {
        for (int i = 0; i < indent; i++)
        {
            System.out.print("  ");

        }
        String name = getName() + (isLeaf() ? " (leaf)" : "") + (distance != null ? "  distance: " + distance : "");
        System.out.println(name);
        for (Cluster child : getChildren())
        {
            child.toConsole(indent + 1);
        }
    }
    
    /**
     * Writes this subtree as a Newick tree, ending with ';'. A child's branch
     * length is this node's height ({@link #getDistanceValue()}) minus the child's height; this
     * node gets none. Inner nodes are unlabelled. A leaf name that contains whitespace
     * (including the no-break space) or one of {@code ( ) [ ] ' : ; , _} is put in single
     * quotes, with each ' doubled, as the Newick format requires; an empty name is written as
     * {@code ''}. {@code indent} spaces go inside each pair of parentheses and around each
     * leaf name.
     */
    public String toNewickString(int indent)
    {
        return newickSubtree(" ".repeat(Math.max(0, indent))) + ";";
    }

    private String newickSubtree(String pad)
    {
        if (isLeaf())
        {
            return pad + newickLabel(getName()) + pad;
        }
        StringBuilder sb = new StringBuilder("(").append(pad);
        boolean firstChild = true;
        for (Cluster child : getChildren())
        {
            if (!firstChild)
            {
                sb.append(',');
            }
            firstChild = false;
            sb.append(child.newickSubtree(pad)).append(':')
                    .append(getDistanceValue() - child.getDistanceValue());
        }
        return sb.append(pad).append(')').toString();
    }

    private static String newickLabel(String name)
    {
        if (name == null)
        {
            return "";
        }
        if (name.isEmpty())
        {
            return "''";
        }
        for (int i = 0; i < name.length(); i++)
        {
            char ch = name.charAt(i);
            // isSpaceChar adds the no-break spaces, which isWhitespace leaves out
            if (Character.isWhitespace(ch) || Character.isSpaceChar(ch) || "()[]':;,_".indexOf(ch) >= 0)
            {
                return "'" + name.replace("'", "''") + "'";
            }
        }
        return name;
    }

    public double getTotalDistance()
    {
        Double dist = getDistance() == null ? 0 : getDistance().getDistance();
        if (getChildren().size() > 0)
        {
            dist += children.get(0).getTotalDistance();
        }
        return dist;

    }

}
