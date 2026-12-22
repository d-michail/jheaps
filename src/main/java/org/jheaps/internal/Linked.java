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

import java.io.Serializable;

/**
 * A node of a linked data structure. Every {@code transient} instance field of
 * such a node is a link: it must contain either {@code null}, another node or
 * an array of nodes. Links are not part of the default serialized form of a
 * node, and are saved and restored using {@link Links}.
 */
public interface Linked extends Serializable {
}
