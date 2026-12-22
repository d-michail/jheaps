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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import org.junit.Test;

/**
 * Compare the trees built by a delete-min with a direct, quadratic time,
 * implementation of the definition of leftmost locally maximum linking.
 */
public class LocalMaximumLinkingTest {

    @Test
    public void slimLinking() {
        check(false);
    }

    @Test
    public void smoothLinking() {
        check(true);
    }

    @Test(expected = ClassCastException.class)
    public void cannotMeldDifferentTypes() {
        new SlimHeap<Integer, Void>().meld(new SmoothHeap<Integer, Void>());
    }

    private static void check(boolean stable) {
        Random random = new Random(5);
        for (int iteration = 0; iteration < 20000; iteration++) {
            int n = 1 + random.nextInt(12);
            int bound = 1 + random.nextInt(20);

            AbstractLocalMaximumLinkingHeap<Integer, Void> heap = stable ? new SmoothHeap<Integer, Void>()
                    : new SlimHeap<Integer, Void>();
            heap.insert(-1);
            int[] keys = new int[n];
            for (int i = 0; i < n; i++) {
                keys[i] = random.nextInt(bound);
            }
            // each insert becomes the leftmost child of the root
            List<Tree> roots = new ArrayList<>();
            for (int i = n - 1; i >= 0; i--) {
                heap.insert(keys[i]);
                roots.add(0, new Tree(keys[i]));
            }
            heap.deleteMin();

            assertEquals(link(roots, stable).toString(), describe(heap.root));
        }
    }

    private static Tree link(List<Tree> roots, boolean stable) {
        while (roots.size() > 1) {
            int v = 0;
            while (v + 1 < roots.size() && roots.get(v + 1).key > roots.get(v).key) {
                v++;
            }
            boolean useLeft = v > 0 && (v + 1 == roots.size() || roots.get(v - 1).key >= roots.get(v + 1).key);
            Tree winner = roots.get(useLeft ? v - 1 : v + 1);
            Tree loser = roots.remove(v);
            if (stable && useLeft) {
                winner.children.add(loser);
            } else {
                winner.children.add(0, loser);
            }
        }
        return roots.get(0);
    }

    private static String describe(AbstractLocalMaximumLinkingHeap.Node<Integer, Void> node) {
        List<String> children = new ArrayList<>();
        AbstractLocalMaximumLinkingHeap.Node<Integer, Void> last = null;
        for (AbstractLocalMaximumLinkingHeap.Node<Integer, Void> c = node.child; c != null; c = c.next) {
            assertSame(node, c.parent);
            if (last != null) {
                assertSame(last, c.prev);
            }
            children.add(describe(c));
            last = c;
        }
        if (node.child != null) {
            assertSame(last, node.child.prev);
        }
        return node.key + children.toString();
    }

    private static class Tree {
        final int key;
        final List<Tree> children = new ArrayList<>();

        Tree(int key) {
            this.key = key;
        }

        @Override
        public String toString() {
            return key + children.toString();
        }
    }

}
