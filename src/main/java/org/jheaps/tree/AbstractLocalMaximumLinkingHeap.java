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

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.util.Comparator;
import java.util.NoSuchElementException;

import org.jheaps.AddressableHeap;
import org.jheaps.MergeableAddressableHeap;
import org.jheaps.annotations.ConstantTime;
import org.jheaps.annotations.LogLogTime;
import org.jheaps.annotations.LogarithmicTime;
import org.jheaps.internal.Linked;
import org.jheaps.internal.Links;

/**
 * Base class of the self-adjusting heaps which, during a delete-min, combine
 * trees using leftmost locally maximum linking. It is a single heap-ordered
 * tree where the children of each node form a list. The only difference between
 * the subclasses is where the loser of such a link is placed.
 *
 * @param <K>
 *            the type of keys maintained by this heap
 * @param <V>
 *            the type of values maintained by this heap
 *
 * @author Dimitrios Michail
 */
abstract class AbstractLocalMaximumLinkingHeap<K, V> implements MergeableAddressableHeap<K, V>, Serializable {

    private static final long serialVersionUID = 1;

    /**
     * The comparator used to maintain order in this heap, or null if it uses
     * the natural ordering of its keys.
     *
     * @serial
     */
    private final Comparator<? super K> comparator;

    /**
     * The root of the heap
     */
    transient Node<K, V> root;

    /**
     * Size of the heap
     */
    private long size;

    /**
     * Used to reference the current heap or some other heap in case of melding,
     * so that handles remain valid even after a meld, without having to iterate
     * over them.
     */
    private AbstractLocalMaximumLinkingHeap<K, V> other;

    AbstractLocalMaximumLinkingHeap(Comparator<? super K> comparator) {
        this.comparator = comparator;
        this.other = this;
    }

    /**
     * {@inheritDoc}
     * 
     * @throws IllegalStateException
     *             if the heap has already been used in the right hand side of a
     *             meld
     */
    @Override
    @ConstantTime(amortized = true)
    public AddressableHeap.Handle<K, V> insert(K key, V value) {
        if (other != this) {
            throw new IllegalStateException("A heap cannot be used after a meld");
        }
        if (key == null) {
            throw new NullPointerException("Null keys not permitted");
        }
        Node<K, V> n = new Node<K, V>(this, key, value);
        root = link(root, n);
        size++;
        return n;
    }

    /**
     * {@inheritDoc}
     * 
     * @throws IllegalStateException
     *             if the heap has already been used in the right hand side of a
     *             meld
     */
    @Override
    @ConstantTime(amortized = true)
    public AddressableHeap.Handle<K, V> insert(K key) {
        return insert(key, null);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @ConstantTime(amortized = false)
    public AddressableHeap.Handle<K, V> findMin() {
        if (size == 0) {
            throw new NoSuchElementException();
        }
        return root;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @LogarithmicTime(amortized = true)
    public AddressableHeap.Handle<K, V> deleteMin() {
        if (size == 0) {
            throw new NoSuchElementException();
        }
        Node<K, V> oldRoot = root;
        root = combine(cutChildren(oldRoot));
        size--;
        return oldRoot;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @ConstantTime
    public boolean isEmpty() {
        return size == 0;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @ConstantTime
    public long size() {
        return size;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Comparator<? super K> comparator() {
        return comparator;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @ConstantTime(amortized = false)
    public void clear() {
        root = null;
        size = 0;
    }

    /**
     * {@inheritDoc}
     * 
     * @throws ClassCastException
     *             if the other heap is of a different type
     */
    @Override
    @ConstantTime(amortized = true)
    public void meld(MergeableAddressableHeap<K, V> other) {
        if (other.getClass() != getClass()) {
            throw new ClassCastException("Cannot meld heaps of different types!");
        }
        AbstractLocalMaximumLinkingHeap<K, V> h = (AbstractLocalMaximumLinkingHeap<K, V>) other;
        if (h == this) {
            throw new IllegalArgumentException("Cannot meld a heap with itself!");
        }
        if (this.other != this) {
            throw new IllegalStateException("A heap cannot be used after a meld.");
        }

        // check same comparator
        if (comparator != null) {
            if (h.comparator == null || !h.comparator.equals(comparator)) {
                throw new IllegalArgumentException("Cannot meld heaps using different comparators!");
            }
        } else if (h.comparator != null) {
            throw new IllegalArgumentException("Cannot meld heaps using different comparators!");
        }

        if (h.other != h) {
            throw new IllegalStateException("A heap cannot be used after a meld.");
        }

        size += h.size;
        root = link(root, h.root);

        h.size = 0;
        h.root = null;
        h.other = this;
    }

    /**
     * Add the loser of a link, done during a delete-min, to the children of the
     * winner.
     * 
     * @param winner
     *            the winner of the link
     * @param loser
     *            the loser of the link
     * @param loserWasRight
     *            whether the loser was to the right of the winner on the list of
     *            roots
     */
    abstract void addLoser(Node<K, V> winner, Node<K, V> loser, boolean loserWasRight);

    // --------------------------------------------------------------------
    static class Node<K, V> implements AddressableHeap.Handle<K, V>, Linked {

        private static final long serialVersionUID = 1;

        AbstractLocalMaximumLinkingHeap<K, V> heap;

        K key;
        V value;

        transient Node<K, V> parent;
        transient Node<K, V> child; // leftmost child
        transient Node<K, V> next; // right sibling, null for the rightmost
        transient Node<K, V> prev; // left sibling, rightmost for the leftmost

        Node(AbstractLocalMaximumLinkingHeap<K, V> heap, K key, V value) {
            this.heap = heap;
            this.key = key;
            this.value = value;
        }

        /**
         * {@inheritDoc}
         */
        @Override
        public K getKey() {
            return key;
        }

        /**
         * {@inheritDoc}
         */
        @Override
        public V getValue() {
            return value;
        }

        /**
         * {@inheritDoc}
         */
        @Override
        public void setValue(V value) {
            this.value = value;
        }

        /**
         * {@inheritDoc}
         */
        @Override
        @LogLogTime(amortized = true)
        public void decreaseKey(K newKey) {
            getOwner().decreaseKey(this, newKey);
        }

        /**
         * {@inheritDoc}
         */
        @Override
        @LogarithmicTime(amortized = true)
        public void delete() {
            getOwner().delete(this);
        }

        /*
         * Get the owner heap of the handle. This is union-find with
         * path-compression between heaps.
         */
        AbstractLocalMaximumLinkingHeap<K, V> getOwner() {
            if (heap.other != heap) {
                // find root
                AbstractLocalMaximumLinkingHeap<K, V> root = heap;
                while (root != root.other) {
                    root = root.other;
                }
                // path-compression
                AbstractLocalMaximumLinkingHeap<K, V> cur = heap;
                while (cur.other != root) {
                    AbstractLocalMaximumLinkingHeap<K, V> next = cur.other;
                    cur.other = root;
                    cur = next;
                }
                heap = root;
            }
            return heap;
        }
    }

    /**
     * Add a node as the leftmost child of another node.
     */
    final void addLeftmost(Node<K, V> p, Node<K, V> n) {
        n.parent = p;
        Node<K, V> first = p.child;
        if (first == null) {
            n.prev = n;
            n.next = null;
        } else {
            n.prev = first.prev;
            n.next = first;
            first.prev = n;
        }
        p.child = n;
    }

    /**
     * Add a node as the rightmost child of another node.
     */
    final void addRightmost(Node<K, V> p, Node<K, V> n) {
        Node<K, V> first = p.child;
        if (first == null) {
            addLeftmost(p, n);
            return;
        }
        n.parent = p;
        n.prev = first.prev;
        n.next = null;
        first.prev.next = n;
        first.prev = n;
    }

    /*
     * Remove a non-root node from the children of its parent.
     */
    private void cut(Node<K, V> n) {
        Node<K, V> p = n.parent;
        if (p.child == n) {
            p.child = n.next;
            if (n.next != null) {
                n.next.prev = n.prev;
            }
        } else {
            n.prev.next = n.next;
            if (n.next != null) {
                n.next.prev = n.prev;
            } else {
                p.child.prev = n.prev;
            }
        }
        n.parent = null;
        n.prev = null;
        n.next = null;
    }

    /*
     * Turn the children of a node into a list of roots, returning the leftmost.
     * The list is linear, meaning that the leftmost root has no previous one.
     */
    private Node<K, V> cutChildren(Node<K, V> n) {
        Node<K, V> first = n.child;
        n.child = null;
        if (first != null) {
            first.prev = null;
            for (Node<K, V> c = first; c != null; c = c.next) {
                c.parent = null;
            }
        }
        return first;
    }

    /*
     * Leftmost locally maximum linking. Keys strictly increase from the leftmost
     * root up to the current one, thus the current root is a local maximum if
     * its right neighbor is not larger.
     */
    private Node<K, V> combine(Node<K, V> cur) {
        if (cur == null) {
            return null;
        }
        while (true) {
            Node<K, V> left = cur.prev;
            Node<K, V> right = cur.next;
            if (right != null && compare(right.key, cur.key) > 0) {
                cur = right;
            } else if (left != null && (right == null || compare(left.key, right.key) >= 0)) {
                // right link, remove current root
                left.next = right;
                if (right != null) {
                    right.prev = left;
                }
                addLoser(left, cur, true);
                cur = left;
            } else if (right != null) {
                // left link, remove current root
                right.prev = left;
                if (left != null) {
                    left.next = right;
                }
                addLoser(right, cur, false);
                cur = right;
            } else {
                return cur;
            }
        }
    }

    /*
     * Link two trees, the loser becoming the leftmost child of the winner.
     */
    private Node<K, V> link(Node<K, V> f, Node<K, V> s) {
        if (s == null) {
            return f;
        }
        if (f == null) {
            return s;
        }
        if (compare(f.key, s.key) <= 0) {
            addLeftmost(f, s);
            return f;
        }
        addLeftmost(s, f);
        return s;
    }

    @SuppressWarnings("unchecked")
    private int compare(K a, K b) {
        if (comparator == null) {
            return ((Comparable<? super K>) a).compareTo(b);
        }
        return comparator.compare(a, b);
    }

    private void decreaseKey(Node<K, V> n, K newKey) {
        int c = compare(newKey, n.key);
        if (c > 0) {
            throw new IllegalArgumentException("Keys can only be decreased!");
        }
        if (n != root && n.parent == null) {
            throw new IllegalArgumentException("Invalid handle!");
        }
        n.key = newKey;
        if (c == 0 || n == root) {
            return;
        }
        cut(n);
        root = link(root, n);
    }

    private void delete(Node<K, V> n) {
        if (n == root) {
            deleteMin();
            return;
        }
        if (n.parent == null) {
            throw new IllegalArgumentException("Invalid handle!");
        }
        cut(n);
        root = link(root, combine(cutChildren(n)));
        size--;
    }

    private void writeObject(ObjectOutputStream out) throws IOException {
        out.defaultWriteObject();
        Links.write(out, root);
        out.writeObject(root);
    }

    @SuppressWarnings("unchecked")
    private void readObject(ObjectInputStream in) throws IOException, ClassNotFoundException {
        in.defaultReadObject();
        Links.read(in);
        root = (Node<K, V>) in.readObject();
    }

}
