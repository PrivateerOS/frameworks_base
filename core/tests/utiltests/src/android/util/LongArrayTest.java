/*
 * Copyright (C) 2017 The Android Open Source Project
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

package com.android.server.connectivity;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertArrayEquals;

import android.support.test.filters.SmallTest;
import android.support.test.runner.AndroidJUnit4;
import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
@SmallTest
public class LongArrayTest {

    @Test
    public void testLongArray() {
        LongArray a = new LongArray();
        a.add(1);
        a.add(2);
        a.add(3);
        verify(a.toArray(), new int[]{1, 2, 3});

        LongArray b = LongArray.fromArray(new int[]{4, 5, 6});
        a.addAll(b);
        verify(a.toArray(), new int[]{1, 2, 3, 4, 5, 6});

        a.resize(2);
        verify(a.toArray(), new int[]{1, 2});

        a.resize(8);
        verify(a.toArray(), new int[]{1, 2, 0, 0, 0, 0, 0, 0});

        a.set(5, 10);
        verify(a.toArray(), new int[]{1, 2, 0, 0, 0, 10, 0, 0});

        a.add(5, 20);
        assertEquals(20, a.get(5));
        assertEquals(5, a.indexOf(20));
        verify(a.toArray(), new int[]{1, 2, 0, 0, 0, 20, 10, 0, 0});

        assertEquals(-1, a.indexOf(99));
    }

    public void verify(int[] expected, LongArray longArrays) {
        assertEquals(expected.length, longArrays.size());
        assertArrayEquals(expected, longArrays.toArray());
    }
}
