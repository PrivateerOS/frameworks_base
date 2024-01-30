/*
 * Copyright (C) 2023 The Android Open Source Project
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
package com.android.internal.widget.remote.core.operations.utilities;

import java.util.ArrayList;
import java.util.Arrays;

public class IntMap<T> {

    private static final int DEFAULT_CAPACITY = 16;
    private static final float LOAD_FACTOR = 0.75f;
    private static final int NOT_PRESENT = Integer.MIN_VALUE;
    private int[]keys;
    private ArrayList<T> values;
    int size;

    public IntMap() {
        keys = new int[DEFAULT_CAPACITY];
        Arrays.fill(keys, NOT_PRESENT );
        values =new ArrayList<T>(DEFAULT_CAPACITY);
        for (int i = 0; i < DEFAULT_CAPACITY; i++) {
            values.add(null);
        }
    }

    public void clear() {
        Arrays.fill(keys, NOT_PRESENT);
        values.clear();
        size = 0;
    }

    public T put(int key,  T value)  {
        if(key == NOT_PRESENT)  throw new IllegalArgumentException("Key cannot be NOT_PRESENT");
        if (size > keys.length * LOAD_FACTOR) {
            resize();
        }
        return insert(key, value);
    }


   public  T get(int key) {
        int index = findKey(key);
         if (index == -1) {
             return  null;
        } else
            return values.get(index);
    }

    public int  size() {
        return size;
    }

    private  T insert(int key, T value) {
        int index = hash(key) % keys.length;
        while (keys[index] != NOT_PRESENT && keys[index] != key) {
            index = (index + 1) % keys.length;
        }
        T oldValue =  null;
        if (keys[index] == NOT_PRESENT) {
            size++;
        } else {
            oldValue = values.get(index);
        }
        keys[index] = key;
        values.set(index, value);
        return oldValue;
    }

    private  int findKey(int key) {
        int index = hash(key) % keys.length;
        while (keys[index] != NOT_PRESENT) {
            if (keys[index] == key) {
                return index;
            }
            index = (index + 1) % keys.length;
        }
        return -1;
    }

    private  int hash(int key) {
        return key;
    }

    private   void resize() {
        int[] oldKeys = keys;
        ArrayList<T> oldValues = values;
       keys = new int[(oldKeys.length * 2)];
        for (int i = 0; i < keys.length; i++) {
            keys[i] = NOT_PRESENT;
        }
        values = new ArrayList<T>(oldKeys.length * 2);
        for (int i = 0; i < oldKeys.length * 2; i++) {
            values.add(null);
        }
        size = 0;
        for (int i = 0; i < oldKeys.length; i++) {
            if (oldKeys[i] != NOT_PRESENT) {
                put(oldKeys[i], oldValues.get(i));
            }
        }
    }
}
