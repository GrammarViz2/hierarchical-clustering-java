/*******************************************************************************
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

import java.util.Arrays;
import java.util.HashSet;

/**
 * Argument checks shared by the clustering algorithms. Each throws
 * {@link IllegalArgumentException} with a message that names the offending item.
 */
final class InputChecks
{

    private InputChecks()
    {
    }

    static void checkNamesNotNull(String[] clusterNames)
    {
        if (clusterNames == null)
        {
            throw new IllegalArgumentException("Invalid cluster name array: null");
        }
        for (int i = 0; i < clusterNames.length; i++)
        {
            if (clusterNames[i] == null)
            {
                throw new IllegalArgumentException("Cluster name at index " + i + " is null");
            }
        }
    }

    static void checkNamesUnique(String[] clusterNames)
    {
        if (new HashSet<String>(Arrays.asList(clusterNames)).size() != clusterNames.length)
        {
            throw new IllegalArgumentException("Duplicate names");
        }
    }

    /** Checks {@code distances[row][col]} of a square matrix. */
    static void checkDistance(double distance, int row, int col)
    {
        if (!isFiniteNonNegative(distance))
        {
            throw new IllegalArgumentException("Distance [" + row + "][" + col + "] is " + distance
                    + "; distances must be finite and non-negative");
        }
    }

    /** Checks entry {@code index} of a condensed (pdist) matrix. */
    static void checkDistance(double distance, int index)
    {
        if (!isFiniteNonNegative(distance))
        {
            throw new IllegalArgumentException("Distance at index " + index + " of the condensed matrix is "
                    + distance + "; distances must be finite and non-negative");
        }
    }

    private static boolean isFiniteNonNegative(double value)
    {
        // value >= 0 is false for NaN
        return value >= 0 && value != Double.POSITIVE_INFINITY;
    }

    static void checkWeights(double[] weights, int count)
    {
        if (weights == null)
        {
            throw new IllegalArgumentException("Invalid weights array: null");
        }
        if (weights.length != count)
        {
            throw new IllegalArgumentException("Invalid weights array: " + weights.length
                    + " weights for " + count + " items");
        }
        for (int i = 0; i < weights.length; i++)
        {
            // a merge of two zero-weight clusters would divide 0 by 0
            if (!(weights[i] > 0) || weights[i] == Double.POSITIVE_INFINITY)
            {
                throw new IllegalArgumentException("Weight at index " + i + " is " + weights[i]
                        + "; weights must be finite and positive");
            }
        }
    }

    static void checkThreshold(Double threshold)
    {
        if (threshold == null || threshold.isNaN())
        {
            throw new IllegalArgumentException("Invalid threshold: " + threshold);
        }
    }
}
