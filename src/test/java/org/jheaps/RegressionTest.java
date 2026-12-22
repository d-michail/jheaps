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
package org.jheaps;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import org.jheaps.array.BinaryArrayAddressableHeap;
import org.jheaps.dag.HollowHeap;
import org.jheaps.monotone.IntegerRadixAddressableHeap;
import org.jheaps.tree.BinaryTreeAddressableHeap;
import org.jheaps.tree.BinaryTreeSoftAddressableHeap;
import org.jheaps.tree.BinaryTreeSoftHeap;
import org.jheaps.tree.CostlessMeldPairingHeap;
import org.jheaps.tree.DaryTreeAddressableHeap;
import org.jheaps.tree.FibonacciHeap;
import org.jheaps.tree.LeftistHeap;
import org.jheaps.tree.PairingHeap;
import org.jheaps.tree.PurePairingHeap;
import org.jheaps.tree.RankPairingHeap;
import org.jheaps.tree.ReflectedFibonacciHeap;
import org.jheaps.tree.ReflectedHeap;
import org.jheaps.tree.ReflectedPairingHeap;
import org.jheaps.tree.SimpleFibonacciHeap;
import org.jheaps.tree.SkewHeap;
import org.jheaps.tree.SlimHeap;
import org.jheaps.tree.SmoothHeap;
import org.jheaps.tree.StrictFibonacciHeap;
import org.junit.Test;

public class RegressionTest {

    private static final int LARGE = 100000;

    private static List<MergeableAddressableHeap<Integer, Integer>> mergeableHeaps() {
        List<MergeableAddressableHeap<Integer, Integer>> heaps = new ArrayList<>();
        heaps.add(new FibonacciHeap<Integer, Integer>());
        heaps.add(new SimpleFibonacciHeap<Integer, Integer>());
        heaps.add(new StrictFibonacciHeap<Integer, Integer>());
        heaps.add(new PairingHeap<Integer, Integer>());
        heaps.add(new PurePairingHeap<Integer, Integer>());
        heaps.add(new CostlessMeldPairingHeap<Integer, Integer>());
        heaps.add(new RankPairingHeap<Integer, Integer>());
        heaps.add(new LeftistHeap<Integer, Integer>());
        heaps.add(new SkewHeap<Integer, Integer>());
        heaps.add(new HollowHeap<Integer, Integer>());
        heaps.add(new SlimHeap<Integer, Integer>());
        heaps.add(new SmoothHeap<Integer, Integer>());
        return heaps;
    }

    private static List<AddressableHeap<Integer, Integer>> exactHeaps() {
        List<AddressableHeap<Integer, Integer>> heaps = new ArrayList<>();
        heaps.addAll(mergeableHeaps());
        heaps.add(new BinaryArrayAddressableHeap<Integer, Integer>());
        heaps.add(new BinaryTreeAddressableHeap<Integer, Integer>());
        heaps.add(new DaryTreeAddressableHeap<Integer, Integer>(4));
        heaps.add(new ReflectedFibonacciHeap<Integer, Integer>());
        heaps.add(new ReflectedPairingHeap<Integer, Integer>());
        heaps.add(new IntegerRadixAddressableHeap<Integer>(0, 2 * LARGE));
        return heaps;
    }

    @Test
    public void daryTreeDeleteKeepsHeapOrder() {
        for (int d = 2; d <= 8; d *= 2) {
            for (int seed = 0; seed < 500; seed++) {
                Random random = new Random(seed);
                AddressableHeap<Integer, Void> heap = new DaryTreeAddressableHeap<>(d);
                List<AddressableHeap.Handle<Integer, Void>> live = new ArrayList<>();
                for (int i = 0; i < 100; i++) {
                    if (live.isEmpty() || random.nextInt(3) > 0) {
                        live.add(heap.insert(random.nextInt(1000)));
                    } else {
                        live.remove(random.nextInt(live.size())).delete();
                    }
                    if (!live.isEmpty()) {
                        int min = Integer.MAX_VALUE;
                        for (AddressableHeap.Handle<Integer, Void> h : live) {
                            min = Math.min(min, h.getKey());
                        }
                        assertEquals(min, heap.findMin().getKey().intValue());
                    }
                }
            }
        }
    }

    @Test
    public void softHeapDeleteSmall() {
        BinaryTreeSoftAddressableHeap<Integer, Void> heap = new BinaryTreeSoftAddressableHeap<>(0.01);
        AddressableHeap.Handle<Integer, Void> a = heap.insert(80);
        AddressableHeap.Handle<Integer, Void> b = heap.insert(46);
        heap.insert(60);
        a.delete();
        b.delete();
        assertEquals(60, heap.deleteMin().getKey().intValue());
        assertTrue(heap.isEmpty());
    }

    @Test
    public void softHeapRandomDeleteLosesNothing() {
        for (double errorRate : new double[] { 0.01, 0.5, 0.99 }) {
            for (int seed = 0; seed < 100; seed++) {
                Random random = new Random(seed);
                MergeableAddressableHeap<Integer, Integer> heap = new BinaryTreeSoftAddressableHeap<>(errorRate);
                Set<AddressableHeap.Handle<Integer, Integer>> live = new LinkedHashSet<>();
                List<AddressableHeap.Handle<Integer, Integer>> all = new ArrayList<>();
                for (int i = 0; i < 1500; i++) {
                    int op = random.nextInt(20);
                    if (op < 11) {
                        AddressableHeap.Handle<Integer, Integer> h = heap.insert(random.nextInt(1000), i);
                        live.add(h);
                        all.add(h);
                    } else if (op < 15) {
                        if (!live.isEmpty()) {
                            assertTrue(live.remove(heap.deleteMin()));
                        }
                    } else if (op < 19) {
                        if (!all.isEmpty()) {
                            AddressableHeap.Handle<Integer, Integer> h = all.get(random.nextInt(all.size()));
                            if (live.remove(h)) {
                                h.delete();
                            }
                        }
                    } else {
                        MergeableAddressableHeap<Integer, Integer> other = new BinaryTreeSoftAddressableHeap<>(
                                errorRate);
                        for (int j = 0; j < 30; j++) {
                            AddressableHeap.Handle<Integer, Integer> h = other.insert(random.nextInt(1000), j);
                            live.add(h);
                            all.add(h);
                        }
                        heap.meld(other);
                    }
                    assertEquals(live.size(), heap.size());
                }
                while (!live.isEmpty()) {
                    assertTrue(live.remove(heap.deleteMin()));
                }
            }
        }
    }

    @Test
    public void meldWithSelfIsRejected() {
        List<MergeableAddressableHeap<Integer, Integer>> heaps = mergeableHeaps();
        heaps.add(new BinaryTreeSoftAddressableHeap<Integer, Integer>(0.5));
        for (MergeableAddressableHeap<Integer, Integer> heap : heaps) {
            heap.insert(1);
            heap.insert(2);
            try {
                heap.meld(heap);
                fail(heap.getClass().getSimpleName());
            } catch (IllegalArgumentException expected) {
                assertEquals(2, heap.size());
            }
        }

        BinaryTreeSoftHeap<Integer> soft = new BinaryTreeSoftHeap<>(0.5);
        soft.insert(1);
        try {
            soft.meld(soft);
            fail();
        } catch (IllegalArgumentException expected) {
            assertEquals(1, soft.size());
        }

        ReflectedPairingHeap<Integer, Integer> reflected = new ReflectedPairingHeap<>();
        reflected.insert(1);
        try {
            reflected.meld(reflected);
            fail();
        } catch (IllegalArgumentException expected) {
            assertEquals(1, reflected.size());
        }
    }

    @Test
    public void meldOnConsumedHeapIsRejected() {
        List<MergeableAddressableHeap<Integer, Integer>> first = consumableHeaps();
        List<MergeableAddressableHeap<Integer, Integer>> second = consumableHeaps();
        List<MergeableAddressableHeap<Integer, Integer>> third = consumableHeaps();
        for (int i = 0; i < first.size(); i++) {
            MergeableAddressableHeap<Integer, Integer> a = first.get(i);
            MergeableAddressableHeap<Integer, Integer> b = second.get(i);
            MergeableAddressableHeap<Integer, Integer> c = third.get(i);
            a.insert(5);
            b.insert(6);
            AddressableHeap.Handle<Integer, Integer> handle = c.insert(1);
            a.meld(b);
            try {
                b.meld(c);
                fail(a.getClass().getSimpleName());
            } catch (IllegalStateException expected) {
                assertEquals(2, a.size());
                assertTrue(b.isEmpty());
                assertEquals(1, c.size());
            }
            handle.delete();
            assertTrue(c.isEmpty());
            assertEquals(2, a.size());
        }
    }

    @Test
    public void consumedSoftHeapIsUnusable() {
        BinaryTreeSoftHeap<Integer> a = new BinaryTreeSoftHeap<>(0.5);
        BinaryTreeSoftHeap<Integer> b = new BinaryTreeSoftHeap<>(0.5);
        BinaryTreeSoftHeap<Integer> c = new BinaryTreeSoftHeap<>(0.5);
        a.insert(5);
        b.insert(6);
        c.insert(1);
        a.meld(b);
        try {
            b.insert(2);
            fail();
        } catch (IllegalStateException expected) {
            assertTrue(b.isEmpty());
        }
        try {
            b.meld(c);
            fail();
        } catch (IllegalStateException expected) {
            assertEquals(1, c.size());
        }
        try {
            c.meld(b);
            fail();
        } catch (IllegalStateException expected) {
            assertEquals(1, c.size());
        }
        assertEquals(2, a.size());
    }

    @Test
    public void consumedReflectedHeapCannotReceive() {
        List<ReflectedHeap<Integer, Integer>> heaps = new ArrayList<>();
        heaps.add(new ReflectedPairingHeap<Integer, Integer>());
        heaps.add(new ReflectedPairingHeap<Integer, Integer>());
        heaps.add(new ReflectedPairingHeap<Integer, Integer>());
        for (int i = 0; i < heaps.size(); i++) {
            heaps.get(i).insert(i);
        }
        heaps.get(0).meld(heaps.get(1));
        try {
            heaps.get(1).meld(heaps.get(2));
            fail();
        } catch (IllegalStateException expected) {
            assertEquals(1, heaps.get(2).size());
            assertEquals(2, heaps.get(0).size());
        }
    }

    private static List<MergeableAddressableHeap<Integer, Integer>> consumableHeaps() {
        List<MergeableAddressableHeap<Integer, Integer>> heaps = mergeableHeaps();
        heaps.add(new BinaryTreeSoftAddressableHeap<Integer, Integer>(0.5));
        return heaps;
    }

    @Test
    public void decreaseKeyOnDeletedHandleLeavesKeyUnchanged() {
        for (AddressableHeap<Integer, Integer> heap : exactHeaps()) {
            heap.insert(1);
            AddressableHeap.Handle<Integer, Integer> handle = heap.insert(5);
            heap.insert(7);
            handle.delete();
            for (int i = 0; i < 2; i++) {
                try {
                    handle.decreaseKey(3);
                    fail(heap.getClass().getSimpleName());
                } catch (IllegalArgumentException expected) {
                    assertEquals(5, handle.getKey().intValue());
                }
            }
        }
    }

    @Test
    public void serializeLargeHeaps() throws IOException, ClassNotFoundException {
        for (boolean descending : new boolean[] { false, true }) {
            for (AddressableHeap<Integer, Integer> heap : exactHeaps()) {
                for (int i = 0; i < LARGE; i++) {
                    int key = descending ? LARGE - i : i;
                    heap.insert(key, key);
                }
                AddressableHeap<Integer, Integer> copy = roundTrip(heap);
                assertEquals(heap.size(), copy.size());
                while (!heap.isEmpty()) {
                    assertEquals(heap.deleteMin().getKey(), copy.deleteMin().getKey());
                }
                assertTrue(copy.isEmpty());
            }
        }
    }

    @Test
    public void serializeAfterRestructuring() throws IOException, ClassNotFoundException {
        for (AddressableHeap<Integer, Integer> heap : exactHeaps()) {
            Random random = new Random(17);
            List<AddressableHeap.Handle<Integer, Integer>> handles = new ArrayList<>();
            for (int i = 0; i < 2000; i++) {
                handles.add(heap.insert(1000 + random.nextInt(1000), i));
            }
            for (int i = 0; i < 100; i++) {
                handles.remove(heap.deleteMin());
            }
            for (int i = 0; i < 200; i++) {
                AddressableHeap.Handle<Integer, Integer> h = handles.get(random.nextInt(handles.size()));
                h.decreaseKey(Math.max(h.getKey() - 100, heap.findMin().getKey()));
            }

            // a handle written before its heap must still belong to the copy
            Object[] copies = (Object[]) roundTripObject(new Object[] { handles.get(0), heap });
            @SuppressWarnings("unchecked")
            AddressableHeap.Handle<Integer, Integer> handle = (AddressableHeap.Handle<Integer, Integer>) copies[0];
            @SuppressWarnings("unchecked")
            AddressableHeap<Integer, Integer> copy = (AddressableHeap<Integer, Integer>) copies[1];
            handle.delete();
            handles.get(0).delete();

            while (!heap.isEmpty()) {
                assertEquals(heap.deleteMin().getKey(), copy.deleteMin().getKey());
            }
            assertTrue(copy.isEmpty());
        }
    }

    @Test
    public void serializeLargeSoftHeaps() throws IOException, ClassNotFoundException {
        BinaryTreeSoftHeap<Integer> soft = new BinaryTreeSoftHeap<>(0.99);
        BinaryTreeSoftAddressableHeap<Integer, Integer> addressable = new BinaryTreeSoftAddressableHeap<>(0.99);
        for (int i = 0; i < LARGE; i++) {
            soft.insert(LARGE - i);
            addressable.insert(LARGE - i, i);
        }
        BinaryTreeSoftHeap<Integer> softCopy = roundTrip(soft);
        BinaryTreeSoftAddressableHeap<Integer, Integer> addressableCopy = roundTrip(addressable);
        int[] expected = new int[LARGE];
        int[] actual = new int[LARGE];
        for (int i = 0; i < LARGE; i++) {
            expected[i] = i + 1;
            actual[i] = softCopy.deleteMin();
            assertNotNull(addressableCopy.deleteMin());
        }
        Arrays.sort(actual);
        assertTrue(Arrays.equals(expected, actual));
        assertTrue(addressableCopy.isEmpty());
    }

    @SuppressWarnings("unchecked")
    private static <T> T roundTrip(T object) throws IOException, ClassNotFoundException {
        return (T) roundTripObject(object);
    }

    private static Object roundTripObject(Object object) throws IOException, ClassNotFoundException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ObjectOutputStream out = new ObjectOutputStream(bytes)) {
            out.writeObject(object);
        }
        try (ObjectInputStream in = new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))) {
            return in.readObject();
        }
    }

}
