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
import com.android.internal.widget.remote.core.Operation;
import com.android.internal.widget.remote.core.Operations;
import com.android.internal.widget.remote.core.PaintContext;
import com.android.internal.widget.remote.core.PaintOperation;
import com.android.internal.widget.remote.core.WireBuffer;

import java.util.ArrayList;

/**
 * Operation to draw a given cached bitmap
 */
public class DrawBitmapInt extends PaintOperation {
    int imageId;
    int srcLeft;
    int srcTop;
    int srcRight;
    int srcBottom;
    int dstLeft;
    int dstTop;
    int dstRight;
    int dstBottom;
    int cdId = 0;
    public static Companion companion = new Companion();

    public DrawBitmapInt(int imageId,
                         int srcLeft,
                         int srcTop,
                         int srcRight,
                         int srcBottom,
                         int dstLeft,
                         int dstTop,
                         int dstRight,
                         int dstBottom,
                         int cdId) {
        this.imageId = imageId;
        this.srcLeft = srcLeft;
        this.srcTop = srcTop;
        this.srcRight = srcRight;
        this.srcBottom = srcBottom;
        this.dstLeft = dstLeft;
        this.dstTop = dstTop;
        this.dstRight = dstRight;
        this.dstBottom = dstBottom;
        this.cdId = cdId;
    }

    @Override
    public void write(WireBuffer buffer) {
        companion.apply(buffer, imageId, srcLeft, srcTop, srcRight, srcBottom,
                dstLeft, dstTop, dstRight, dstBottom, cdId);
    }

    @Override
    public String toString() {
        return "DRAW_BITMAP_INT "+imageId+" on "+srcLeft+" "+srcTop+" "+srcRight+" "+srcBottom+" " +
                "-  "+dstLeft+" "+dstTop+" "+dstRight+" "+dstBottom+";";
    }

    public static class Companion implements CompanionOperation {
        @Override
        public String name() {
            return "DrawBitmapInt";
        }

        @Override
        public int id() {
            return Operations.DRAW_BITMAP;
        }

        public void apply(WireBuffer buffer, int imageId,
                   int srcLeft, int srcTop, int srcRight, int srcBottom,
                   int dstLeft, int dstTop, int dstRight, int dstBottom,
                   int cdId) {
            buffer.start(Operations.DRAW_BITMAP_INT);
            buffer.writeInt(imageId);
            buffer.writeInt(srcLeft);
            buffer.writeInt(srcTop);
            buffer.writeInt(srcRight);
            buffer.writeInt(srcBottom);
            buffer.writeInt(dstLeft);
            buffer.writeInt(dstTop);
            buffer.writeInt(dstRight);
            buffer.writeInt(dstBottom);
            buffer.writeInt(cdId);
        }

        @Override
        public void read(WireBuffer buffer, ArrayList<Operation> operations) {
            int imageId = buffer.readInt();
            int sLeft = buffer.readInt();
            int srcTop = buffer.readInt();
            int srcRight = buffer.readInt();
            int srcBottom = buffer.readInt();
            int dstLeft = buffer.readInt();
            int dstTop = buffer.readInt();
            int dstRight = buffer.readInt();
            int dstBottom = buffer.readInt();
            int cdId = buffer.readInt();
            DrawBitmapInt op = new DrawBitmapInt(imageId, sLeft, srcTop, srcRight, srcBottom,
                    dstLeft, dstTop, dstRight, dstBottom, cdId);

            operations.add(op);
        }
    }

    @Override
    public void paint(PaintContext context) {
        context.drawBitmap(imageId ,srcLeft, srcTop, srcRight, srcBottom,
                dstLeft, dstTop, dstRight, dstBottom, cdId);
    }
}
