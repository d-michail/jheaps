/*
 * (C) Copyright 2026-2026, by Dimitrios Michail
 *
 * JHeaps Library
 * 
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.jheaps.tree;

import java.util.Comparator;

import org.jheaps.annotations.ConstantTime;

/**
 * Smooth heaps. The heap is sorted according to the {@linkplain Comparable
 * natural ordering} of its keys, or by a {@link Comparator} provided at heap
 * creation time, depending on which constructor is used.
 *
 * <p>
 * A smooth heap is a self-adjusting heap which during a {@code deleteMin} links
 * the children of the removed root using <em>leftmost locally maximum
 * linking</em>. Links are stable: the loser becomes the leftmost
 * or rightmost child of the winner, depending on whether it was to the left or
 * to the right of the winner.
 *
 * <p>
 * Operation {@code findMin} is worst-case O(1). The amortized time cost is
 * O(log(n)) for {@code deleteMin} and {@code delete}, O(log(log(n))) for
 * {@code decreaseKey}, and O(1) for {@code insert} and {@code meld}. These
 * bounds are proved in <a href="https://arxiv.org/abs/2307.02772">Efficiency of
 * self-adjusting heaps</a> by Sinnamon and Tarjan. Smooth heaps were introduced
 * by <a href="https://arxiv.org/abs/1802.05471">Kozma and Saranurak</a>, and
 * slim heaps by Hartmann, Kozma, Sinnamon and Tarjan.
 *
 * <p>
 * All the above bounds, however, assume that the user does not perform
 * cascading melds on heaps such as:
 * 
 * <pre>
 * d.meld(e);
 * c.meld(d);
 * b.meld(c);
 * a.meld(b);
 * </pre>
 * 
 * The above scenario, although efficiently supported by using union-find with
 * path compression, invalidates the claimed bounds.
 *
 * <p>
 * <strong>Note that this implementation is not synchronized.</strong> If
 * multiple threads access a heap concurrently, and at least one of the threads
 * modifies the heap structurally, it <em>must</em> be synchronized externally.
 *
 * @param <K>
 *            the type of keys maintained by this heap
 * @param <V>
 *            the type of values maintained by this heap
 *
 * @author Dimitrios Michail
 *
 * @see SlimHeap
 * @see PairingHeap
 */
public class SmoothHeap<K, V> extends AbstractLocalMaximumLinkingHeap<K, V> {

    private static final long serialVersionUID = 1;

    /**
     * Constructs a new, empty heap, using the natural ordering of its keys.
     */
    @ConstantTime
    public SmoothHeap() {
        this(null);
    }

    /**
     * Constructs a new, empty heap, ordered according to the given comparator.
     *
     * @param comparator
     *            the comparator that will be used to order this heap. If
     *            {@code null}, the {@linkplain Comparable natural ordering} of
     *            the keys will be used.
     */
    @ConstantTime
    public SmoothHeap(Comparator<? super K> comparator) {
        super(comparator);
    }

    @Override
    void addLoser(Node<K, V> winner, Node<K, V> loser, boolean loserWasRight) {
        if (loserWasRight) {
            addRightmost(winner, loser);
        } else {
            addLeftmost(winner, loser);
        }
    }

}
