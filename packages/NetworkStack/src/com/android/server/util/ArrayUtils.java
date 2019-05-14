/*
 * Copyright (C) 2018 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.android.server.util;

import java.util.Collection;

/**
 * Various array utilities for the network stack.
 */
public class ArrayUtils {
    /**
     * Merges several collections into an array. The array must be already passed in argument
     * and big enough to contain all elements, else IndexOutOfBounds.
     * @param dest The destination array
     * @param collections The collections to merge
     * @return The destination array
     */
    public static <T> T[] mergeCollectionsIntoArray(T[] dest, Collection<T>... collections) {
        int index = 0;
        for (Collection<T> c : collections) {
            for (T elem : c) {
                dest[index++] = elem;
            }
        }
        return dest;
    }
}
