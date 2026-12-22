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
package org.jheaps.internal;

import java.io.IOException;
import java.io.InvalidObjectException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * Serialization of linked data structures without recursion.
 *
 * <p>
 * Default serialization follows links recursively and therefore overflows the
 * stack on large heaps. Instead, all nodes are written first, one after the
 * other, followed by the links of each node, which at that point are only
 * references to already written objects.
 */
public final class Links {

    private static final ClassValue<List<Field>> LINKS = new ClassValue<List<Field>>() {
        @Override
        protected List<Field> computeValue(Class<?> type) {
            return findLinks(type);
        }
    };

    private Links() {
    }

    /**
     * Write all nodes reachable from the entry points, followed by their links.
     * 
     * @param out
     *            the stream
     * @param entries
     *            nodes or arrays of nodes, possibly {@code null}
     * @throws IOException
     *             in case of an I/O error
     */
    public static void write(ObjectOutputStream out, Object... entries) throws IOException {
        List<Object> nodes = new ArrayList<Object>();
        Map<Object, Boolean> seen = new IdentityHashMap<Object, Boolean>();
        for (Object entry : entries) {
            collect(entry, nodes, seen);
        }
        // the list grows while being traversed
        for (int i = 0; i < nodes.size(); i++) {
            Object node = nodes.get(i);
            for (Field field : LINKS.get(node.getClass())) {
                collect(get(field, node), nodes, seen);
            }
        }

        out.writeInt(nodes.size());
        for (Object node : nodes) {
            out.writeObject(node);
        }
        for (Object node : nodes) {
            for (Field field : LINKS.get(node.getClass())) {
                out.writeObject(get(field, node));
            }
        }
    }

    /**
     * Restore the links of the nodes written using
     * {@link #write(ObjectOutputStream, Object...)}.
     * 
     * @param in
     *            the stream
     * @throws IOException
     *             in case of an I/O error
     * @throws ClassNotFoundException
     *             if the class of a serialized object cannot be found
     */
    public static void read(ObjectInputStream in) throws IOException, ClassNotFoundException {
        int size = in.readInt();
        if (size < 0) {
            throw new InvalidObjectException("Negative number of nodes");
        }
        List<Object> nodes = new ArrayList<Object>();
        for (int i = 0; i < size; i++) {
            nodes.add(in.readObject());
        }
        for (Object node : nodes) {
            for (Field field : LINKS.get(node.getClass())) {
                try {
                    field.set(node, in.readObject());
                } catch (IllegalAccessException e) {
                    throw new IllegalStateException(e);
                }
            }
        }
    }

    private static void collect(Object value, List<Object> nodes, Map<Object, Boolean> seen) {
        if (value instanceof Object[]) {
            for (Object element : (Object[]) value) {
                collect(element, nodes, seen);
            }
        } else if (value instanceof Linked && seen.put(value, Boolean.TRUE) == null) {
            nodes.add(value);
        }
    }

    private static Object get(Field field, Object node) {
        try {
            return field.get(node);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    /*
     * The link fields of a class, in an order which does not depend on the JVM.
     */
    private static List<Field> findLinks(Class<?> type) {
        List<Field> result = new ArrayList<Field>();
        for (Class<?> c = type; c != null; c = c.getSuperclass()) {
            Field[] fields = c.getDeclaredFields();
            Arrays.sort(fields, new Comparator<Field>() {
                @Override
                public int compare(Field a, Field b) {
                    return a.getName().compareTo(b.getName());
                }
            });
            for (Field field : fields) {
                int modifiers = field.getModifiers();
                if (Modifier.isTransient(modifiers) && !Modifier.isStatic(modifiers)) {
                    field.setAccessible(true);
                    result.add(field);
                }
            }
        }
        return Collections.unmodifiableList(result);
    }

}
