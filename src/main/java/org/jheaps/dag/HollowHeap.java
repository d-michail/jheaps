package org.jheaps.dag;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.lang.reflect.Array;
import java.util.Comparator;
import java.util.NoSuchElementException;

import org.jheaps.AddressableHeap;
import org.jheaps.MergeableAddressableHeap;
import org.jheaps.annotations.ConstantTime;
import org.jheaps.annotations.LogarithmicTime;
import org.jheaps.internal.Linked;
import org.jheaps.internal.Links;

/**
 * Hollow heaps. The heap is sorted according to the {@linkplain Comparable
 * natural ordering} of its keys, or by a {@link Comparator} provided at heap
 * creation time, depending on which constructor is used.
 *
 * <p>
 * This is the hollow heap described in detail in the following
 * <a href="https://doi.org/10.1145/3093240">paper</a>:
 * <ul>
 * <li>TD Hansen, H Kaplan, RE Tarjan and U Zwick. Hollow heaps. ACM
 * Transactions on Algorithms (TALG), 13(3), 42, 2017.</li>
 * </ul>
 *
 * <p>
 * This implementation provides amortized O(1) time for operations that do not
 * involve deleting an element such as {@code insert}, and {@code decreaseKey}.
 * Operations {@code deleteMin} and {@code delete} are amortized O(log(n)). The
 * operation {@code meld} is also amortized O(1).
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
 * Note that the ordering maintained by this heap, like any heap, and whether or
 * not an explicit comparator is provided, must be <em>consistent with
 * {@code equals}</em> if this heap is to correctly implement the
 * {@code AddressableHeap} interface. (See {@code Comparable} or
 * {@code Comparator} for a precise definition of <em>consistent with
 * equals</em>.) This is so because the {@code AddressableHeap} interface is
 * defined in terms of the {@code equals} operation, but this heap performs all
 * key comparisons using its {@code compareTo} (or {@code compare}) method, so
 * two keys that are deemed equal by this method are, from the standpoint of
 * this heap, equal. The behavior of a heap <em>is</em> well-defined even if its
 * ordering is inconsistent with {@code equals}; it just fails to obey the
 * general contract of the {@code AddressableHeap} interface.
 *
 * <p>
 * <strong>Note that this implementation is not synchronized.</strong> If
 * multiple threads access a heap concurrently, and at least one of the threads
 * modifies the heap structurally, it <em>must</em> be synchronized externally.
 * (A structural modification is any operation that adds or deletes one or more
 * elements or changing the key of some element.) This is typically accomplished
 * by synchronizing on some object that naturally encapsulates the heap.
 *
 * @param <K>
 *            the type of keys maintained by this heap
 * @param <V>
 *            the type of values maintained by this heap
 *
 * @author Dimitrios Michail
 *
 */
public class HollowHeap<K, V> implements MergeableAddressableHeap<K, V>, Serializable {

    private final static long serialVersionUID = 2;

    /**
     * Size of bucket array. Based on maximum rank.
     */
    private final static int AUX_BUCKET_ARRAY_SIZE = 128;

    /**
     * The comparator used to maintain order in this heap, or null if it uses
     * the natural ordering of its keys.
     *
     * @serial
     */
    private final Comparator<? super K> comparator;

    /**
     * The last node in the root list
     */
    private HollowNode<K, V> root;

    /**
     * Size of the heap
     */
    private long size;

    /**
     * Number of nodes (hollow or not). Useful for rebuilding.
     */
    private long nodes;

    /**
     * Auxiliary array for performing links.
     */
    private HollowNode<K, V>[] aux;

    /**
     * Used to reference the current heap or some other pairing heap in case of
     * melding, so that handles remain valid even after a meld, without having
     * to iterate over them.
     * 
     * In order to avoid maintaining a full-fledged union-find data structure,
     * we disallow a heap to be used in melding more than once. We use however,
     * path-compression in case of cascading melds, that it, a handle moves from
     * one heap to another and then another.
     */
    private HollowHeap<K, V> other;

    /**
     * Constructs a new, empty heap, using the natural ordering of its keys. All
     * keys inserted into the heap must implement the {@link Comparable}
     * interface. Furthermore, all such keys must be <em>mutually
     * comparable</em>: {@code k1.compareTo(k2)} must not throw a
     * {@code ClassCastException} for any keys {@code k1} and {@code k2} in the
     * heap. If the user attempts to put a key into the heap that violates this
     * constraint (for example, the user attempts to put a string key into a
     * heap whose keys are integers), the {@code insert(Object key)} call will
     * throw a {@code ClassCastException}.
     */
    @ConstantTime
    public HollowHeap() {
        this(null);
    }

    /**
     * Constructs a new, empty heap, ordered according to the given comparator.
     * All keys inserted into the heap must be <em>mutually comparable</em> by
     * the given comparator: {@code comparator.compare(k1,
     * k2)} must not throw a {@code ClassCastException} for any keys {@code k1}
     * and {@code k2} in the heap. If the user attempts to put a key into the
     * heap that violates this constraint, the {@code insert(Object key)} call
     * will throw a {@code ClassCastException}.
     *
     * @param comparator
     *            the comparator that will be used to order this heap. If
     *            {@code null}, the {@linkplain Comparable natural ordering} of
     *            the keys will be used.
     */
    @ConstantTime
    @SuppressWarnings("unchecked")
    public HollowHeap(Comparator<? super K> comparator) {
        this.root = null;
        this.comparator = comparator;
        this.size = 0;
        this.nodes = 0;
        this.aux = (HollowNode<K, V>[]) Array.newInstance(HollowNode.class, AUX_BUCKET_ARRAY_SIZE);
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

        Item<K, V> e = new Item<K, V>(key, value);
        HollowNode<K, V> u = new HollowNode<K, V>(this, key);
        u.item = e;
        e.node = u;
        nodes++;

        if (root == null) {
            root = u;
        } else {
            root = link(root, u);
        }

        size++;
        return e;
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
        return root.item;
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
        Item<K, V> item = root.item;
        item.delete();
        return item;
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
        nodes = 0;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @ConstantTime
    public void meld(MergeableAddressableHeap<K, V> other) {
        HollowHeap<K, V> h = (HollowHeap<K, V>) other;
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

        // meld
        if (root == null) {
            root = h.root;
        } else if (h.root != null) {
            root = link(root, h.root);
        }
        size += h.size;
        nodes += h.nodes;

        // clear other
        h.size = 0;
        h.nodes = 0;
        h.root = null;

        // take ownership
        h.other = this;
    }

    // --------------------------------------------------------------------
    static class Item<K, V> implements AddressableHeap.Handle<K, V>, Serializable {

        private final static long serialVersionUID = 2;

        private HollowNode<K, V> node;
        private K key;
        private V value;

        public Item(K key, V value) {
            this.key = key;
            this.value = value;
            this.node = null;
        }

        @Override
        public K getKey() {
            return key;
        }

        @Override
        public V getValue() {
            return value;
        }

        @Override
        public void setValue(V value) {
            this.value = value;
        }

        @Override
        public void decreaseKey(K newKey) {
            checkInvalid();
            getOwner().decreaseKey(this, newKey);
        }

        @Override
        public void delete() {
            checkInvalid();
            getOwner().delete(this);
        }

        HollowHeap<K, V> getOwner() {
            return node.getOwner();
        }

        private void checkInvalid() {
            if (node == null) {
                throw new IllegalArgumentException("Invalid handle!");
            }
        }

    }

    static class HollowNode<K, V> implements Linked {

        private final static long serialVersionUID = 2;

        /*
         * We maintain explicitly the belonging heap, instead of using an inner
         * class due to possible cascading melding.
         */
        HollowHeap<K, V> heap;

        K key;
        transient HollowNode<K, V> child; // child
        transient HollowNode<K, V> next; // next sibling in list of children of first
                               // parent
        transient HollowNode<K, V> sp; // second parent
        int rank;

        /*
         * The item inside the node. If null the node is hollow.
         */
        Item<K, V> item;

        HollowNode(HollowHeap<K, V> heap, K key) {
            this.heap = heap;
            this.key = key;
            this.item = null;
            this.child = null;
            this.next = null;
            this.sp = null;
            this.rank = 0;
        }

        /*
         * Get the owner heap of the handle. This is union-find with
         * path-compression between heaps.
         */
        HollowHeap<K, V> getOwner() {
            if (heap.other != heap) {
                // find root
                HollowHeap<K, V> root = heap;
                while (root != root.other) {
                    root = root.other;
                }
                // path-compression
                HollowHeap<K, V> cur = heap;
                while (cur.other != root) {
                    HollowHeap<K, V> next = cur.other;
                    cur.other = root;
                    cur = next;
                }
                heap = root;
            }
            return heap;
        }

    }

    /**
     * Decrease the key of an item.
     * 
     * @param n
     *            the item
     * @param newKey
     *            the new key
     */
    @SuppressWarnings("unchecked")
    private void decreaseKey(Item<K, V> e, K newKey) {
        assert e.node != null;
        int c;
        if (comparator == null) {
            c = ((Comparable<? super K>) newKey).compareTo(e.getKey());
        } else {
            c = comparator.compare(newKey, e.getKey());
        }
        if (c > 0) {
            throw new IllegalArgumentException("Keys can only be decreased!");
        }

        HollowNode<K, V> u = e.node;
        if (c == 0 || u == root) {
            e.key = newKey;
            u.key = newKey;
            return;
        }

        // move item to new node
        HollowNode<K, V> v = new HollowNode<K, V>(this, newKey);
        nodes++;
        u.item = null;
        v.item = e;
        e.node = v;
        e.key = newKey;

        if (u.rank > 2) {
            v.rank = u.rank - 2;
        }
        v.child = u;
        u.sp = v;

        // link new node with root
        root = link(root, v);
    }

    /**
     * Delete an item
     * 
     * @param e
     *            the item
     */
    private void delete(Item<K, V> e) {
        assert e.node != null;
        assert e.node.item == e;

        // delete item
        e.node.item = null;
        e.node = null;
        size--;

        if (root.item != null) {
            // non-minimum deletion
            return;
        }

        // minimum deletion
        int maxRank = -1;
        while (root != null) {
            HollowNode<K, V> v = root;
            root = root.next;

            HollowNode<K, V> w = v.child;
            while (w != null) {
                HollowNode<K, V> u = w;
                w = w.next;
                u.next = null;

                if (u.item == null) { // hollow
                    if (u.sp == null) { // v is the only parent
                        u.next = root;
                        root = u;
                    } else { // two parents
                        if (u.sp == v) { // v is the second parent
                            u.sp = null;
                        } else { // v is the first parent
                            u.sp = null;
                            u.next = null;
                        }
                    }
                } else {
                    maxRank = Math.max(maxRank, doRankedLinks(u));
                }
            }
            nodes--; // garbage collect v
            v.next = null;
            v.child = null;
            v.sp = null;
            v.item = null;
        }
        doUnrankedLinks(maxRank);
    }

    private int doRankedLinks(HollowNode<K, V> u) {
        while (aux[u.rank] != null) {
            u = link(u, aux[u.rank]);
            aux[u.rank] = null;
            u.rank += 1;
        }
        aux[u.rank] = u;
        return u.rank;
    }

    private void doUnrankedLinks(int maxRank) {
        assert root == null;
        for (int i = 0; i <= maxRank; i++) {
            HollowNode<K, V> u = aux[i];
            if (u != null) {
                if (root == null) {
                    root = u;
                } else {
                    root = link(root, u);
                }
                aux[i] = null;
            }
        }
    }

    @SuppressWarnings("unchecked")
    private HollowNode<K, V> link(HollowNode<K, V> v, HollowNode<K, V> w) {
        int c;
        if (comparator == null) {
            c = ((Comparable<? super K>) v.key).compareTo(w.key);
        } else {
            c = comparator.compare(v.key, w.key);
        }
        if (c > 0) {
            // v a child of w
            v.next = w.child;
            w.child = v;
            return w;
        } else {
            // w a child of v
            w.next = v.child;
            v.child = w;
            return v;
        }
    }

    private void writeObject(ObjectOutputStream out) throws IOException {
        out.defaultWriteObject();
        Links.write(out, root);
    }

    private void readObject(ObjectInputStream in) throws IOException, ClassNotFoundException {
        in.defaultReadObject();
        Links.read(in);
    }

}
