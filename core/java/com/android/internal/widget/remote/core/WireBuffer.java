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
package com.android.internal.widget.remote.core;

import java.util.Arrays;

/**
 * The base communication buffer capable of encoding and decoding various types
 */
public class WireBuffer {
    private static final int BUFFER_SIZE = 1024 * 1024 * 1;
    int max_size;
    byte[] buffer;
    int index = 0;
    int startingIndex = 0;
    int size = 0;

    public WireBuffer(int size) {
        max_size = size;
        buffer = new byte[max_size];
    }

    public WireBuffer() {
        this(BUFFER_SIZE);
    }

    private void resize(int need) {
        if (size + need >= max_size) {
            max_size = Math.max(max_size * 2, size + need);
            buffer = Arrays.copyOf(buffer, max_size);
        }
    }

    public byte[] getBuffer() {
        return buffer;
    }

    public int getMax_size() {
        return max_size;
    }

    public int getIndex() {
        return index;
    }

    public int getSize() {
        return size;
    }

    public void setIndex(int index) {
        this.index = index;
    }

    public void start(int type) {
        startingIndex = index;
        writeByte(type);
    }

    public void startWithSize(int type) {
        startingIndex = index;
        writeByte(type);
        index += 4; // skip ahead for the future size
    }

    public void endWithSize() {
        int size = index - startingIndex;
        int currentIndex = index;
        index = startingIndex + 1; // (type)
        writeInt(size);
        index = currentIndex;
    }

    public void reset() {
        index = 0;
        startingIndex = 0;
        size = 0;
    }

    public int size() {
        return size;
    }

    public boolean available() {
        return size - index > 0;
    }

    ///////////////////////////////////////////////////////////////////////////
    // Read values
    ///////////////////////////////////////////////////////////////////////////

    public int readOperationType() {
        return readByte();
    }

    public boolean readBoolean() {
        byte value = buffer[index];
        index++;
        return (value == 1);
    }

    public int readByte() {
        byte value = buffer[index];
        index++;
        return value;
    }

    public int readShort() {
        int v1 = (buffer[index++] & 0xFF) << 8;
        int v2 = (buffer[index++] & 0xFF) << 0;
        return v1 + v2;
    }

    public int readInt() {
        int v1 = (buffer[index++] & 0xFF) << 24;
        int v2 = (buffer[index++] & 0xFF) << 16;
        int v3 = (buffer[index++] & 0xFF) << 8;
        int v4 = (buffer[index++] & 0xFF) << 0;
        return v1 + v2 + v3 + v4;
    }

    public long readLong() {
        long v1 = (buffer[index++] & 0xFFL) << 56;
        long v2 = (buffer[index++] & 0xFFL) << 48;
        long v3 = (buffer[index++] & 0xFFL) << 40;
        long v4 = (buffer[index++] & 0xFFL) << 32;
        long v5 = (buffer[index++] & 0xFFL) << 24;
        long v6 = (buffer[index++] & 0xFFL) << 16;
        long v7 = (buffer[index++] & 0xFFL) << 8;
        long v8 = (buffer[index++] & 0xFFL) << 0;
        return v1 + v2 + v3 + v4 + v5 + v6 + v7 + v8;
    }

    public float readFloat() {
        return java.lang.Float.intBitsToFloat(readInt());
    }

    public double readDouble() {
        return java.lang.Double.longBitsToDouble(readLong());
    }

    public byte[] readBuffer() {
        int count = readInt();
        byte[] b = Arrays.copyOfRange(buffer, index, index + count);
        index += count;
        return b;
    }

    public byte[] readBuffer(int max_size) {
        int count = readInt();
        if (count < 0 || count > max_size) {
            throw new RuntimeException("attempt read a buff of invalid size 0 <= "
                    + count + " > " + max_size);
        }
        byte[] b = Arrays.copyOfRange(buffer, index, index + count);
        index += count;
        return b;
    }

    public String readUTF8() {
        byte[] stringBuffer = readBuffer();
        return new String(stringBuffer);
    }

    public String readUTF8(int max_size) {
        byte[] stringBuffer = readBuffer(max_size);
        return new String(stringBuffer);
    }

    ///////////////////////////////////////////////////////////////////////////
    // Write values
    ///////////////////////////////////////////////////////////////////////////

    public void writeBoolean(boolean value) {
        resize(1);
        buffer[index++] = (byte) ((value) ? 1 : 0);
        size++;
    }

    public void writeByte(int value) {
        resize(1);
        buffer[index++] = (byte) value;
        size++;
    }

    public void writeShort(int value) {
        int need = 2;
        resize(need);
        buffer[index++] = (byte) (value >>> 8 & 0xFF);
        buffer[index++] = (byte) (value & 0xFF);
        size += need;
    }

    public void writeInt(int value) {
        int need = 4;
        resize(need);
        buffer[index++] = (byte) (value >>> 24 & 0xFF);
        buffer[index++] = (byte) (value >>> 16 & 0xFF);
        buffer[index++] = (byte) (value >>> 8 & 0xFF);
        buffer[index++] = (byte) (value & 0xFF);
        size += need;
    }

    public void writeLong(long value) {
        int need = 8;
        resize(need);
        buffer[index++] = (byte) (value >>> 56 & 0xFF);
        buffer[index++] = (byte) (value >>> 48 & 0xFF);
        buffer[index++] = (byte) (value >>> 40 & 0xFF);
        buffer[index++] = (byte) (value >>> 32 & 0xFF);
        buffer[index++] = (byte) (value >>> 24 & 0xFF);
        buffer[index++] = (byte) (value >>> 16 & 0xFF);
        buffer[index++] = (byte) (value >>> 8 & 0xFF);
        buffer[index++] = (byte) (value & 0xFF);
        size += need;
    }

    public void writeFloat(float value) {
        writeInt(Float.floatToRawIntBits(value));
    }

    public void writeDouble(double value) {
        writeLong(Double.doubleToRawLongBits(value));
    }

    public void writeBuffer(byte[] b) {
        resize(b.length + 4);
        writeInt(b.length);
        for (int i = 0; i < b.length; i++) {
            buffer[index++] = b[i];

        }
        size += b.length;
    }

    public void writeUTF8(String content) {
        byte[] buffer = content.getBytes();
        writeBuffer(buffer);
    }

}