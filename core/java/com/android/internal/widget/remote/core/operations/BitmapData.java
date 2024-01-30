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
package com.android.internal.widget.remote.core.operations;

import com.android.internal.widget.remote.core.CompanionOperation;
import com.android.internal.widget.remote.core.Context;
import com.android.internal.widget.remote.core.Operation;
import com.android.internal.widget.remote.core.Operations;
import com.android.internal.widget.remote.core.WireBuffer;

import java.util.ArrayList;

/**
 * Operation to deal with bitmap data
 * On getting an Image during a draw call the bitmap is compressed and saved
 * in playback the image is decompressed
 */
public class BitmapData implements Operation {
    int imageId;
    int imageWidth;
    int imageHeight;
    byte[] bitmap;
    public static final int MAX_IMAGE_DIMENSION = 6000;

    public static Companion companion = new Companion();

    public BitmapData(int imageId, int width, int height, byte[] bitmap) {
        this.imageId = imageId;
        this.imageWidth = width;
        this.imageHeight = height;
        this.bitmap = bitmap;
    }

    @Override
    public void write(WireBuffer buffer) {
        companion.apply(buffer, imageId, imageWidth, imageHeight, bitmap);
    }

    @Override
    public String toString() {
        return "BITMAP DATA $imageId";
    }

    public static class Companion implements CompanionOperation {
        @Override
        public String name() {
            return "BitmapData";
        }

        @Override
        public int id() {
            return Operations.DATA_BITMAP;
        }

        public void apply(WireBuffer buffer, int imageId, int width, int height, byte[] bitmap) {
            buffer.start(Operations.DATA_BITMAP);
            buffer.writeInt(imageId);
            buffer.writeInt(width);
            buffer.writeInt(height);
            buffer.writeBuffer(bitmap);
        }

        @Override
        public void read(WireBuffer buffer, ArrayList<Operation> operations) {
            int imageId = buffer.readInt();
            int width = buffer.readInt();
            int height = buffer.readInt();
            if (width < 1 ||
                    height < 1 ||
                    height > MAX_IMAGE_DIMENSION ||
                    width > MAX_IMAGE_DIMENSION) {
                throw new RuntimeException("Dimension of image is invalid "+width+"x"+height);
            }
            byte[] bitmap = buffer.readBuffer();
            operations.add(new BitmapData(imageId, width, height, bitmap));
        }
    }

    @Override
    public void apply(Context context) {
        context.loadBitmap(imageId, imageWidth, imageHeight, bitmap);
    }

    @Override
    public String deepToString(String indent) {
        return indent + toString();
    }

}
