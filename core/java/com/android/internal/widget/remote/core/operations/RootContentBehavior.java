/*
 * Copyright (C) 2024 The Android Open Source Project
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
import com.android.internal.widget.remote.core.RemoteComposeOperation;
import com.android.internal.widget.remote.core.WireBuffer;

import java.util.ArrayList;

/**
 * Describe some basic information for a RemoteCompose document
 *
 * It encodes the version of the document (following semantic versioning) as well
 * as the dimensions of the document in pixels.
 */
public class RootContentBehavior implements RemoteComposeOperation {

    int scroll = NONE;
    int sizing = NONE;

    int alignment = ALIGNMENT_CENTER;

    int mode = NONE;

    public final static int NONE = 0;

    ///////////////////////////////////////////////////////////////////////////////////////////////
    // Scrolling
    ///////////////////////////////////////////////////////////////////////////////////////////////
    public final static int SCROLL_HORIZONTAL = 1;
    public final static int SCROLL_VERTICAL = 2;

    ///////////////////////////////////////////////////////////////////////////////////////////////
    // Sizing
    ///////////////////////////////////////////////////////////////////////////////////////////////
    public final static int SIZING_LAYOUT = 1;
    public final static int SIZING_SCALE = 2;

    ///////////////////////////////////////////////////////////////////////////////////////////////
    // Sizing
    ///////////////////////////////////////////////////////////////////////////////////////////////
    public final static int ALIGNMENT_TOP = 1;
    public final static int ALIGNMENT_VERTICAL_CENTER = 2;
    public final static int ALIGNMENT_BOTTOM = 4;
    public final static int ALIGNMENT_START = 16;
    public final static int ALIGNMENT_HORIZONTAL_CENTER = 32;
    public final static int ALIGNMENT_END = 64;
    public final static int ALIGNMENT_CENTER = ALIGNMENT_HORIZONTAL_CENTER
            + ALIGNMENT_VERTICAL_CENTER;

    ///////////////////////////////////////////////////////////////////////////////////////////////
    // Layout mode
    ///////////////////////////////////////////////////////////////////////////////////////////////
    public final static int LAYOUT_HORIZONTAL_MATCH_PARENT = 1;
    public final static int LAYOUT_HORIZONTAL_WRAP_CONTENT = 2;
    public final static int LAYOUT_HORIZONTAL_FIXED = 4;
    public final static int LAYOUT_VERTICAL_MATCH_PARENT = 8;
    public final static int LAYOUT_VERTICAL_WRAP_CONTENT = 16;
    public final static int LAYOUT_VERTICAL_FIXED = 32;
    public final static int LAYOUT_MATCH_PARENT =
            LAYOUT_HORIZONTAL_MATCH_PARENT + LAYOUT_VERTICAL_MATCH_PARENT;
    public final static int LAYOUT_WRAP_CONTENT =
            LAYOUT_HORIZONTAL_WRAP_CONTENT + LAYOUT_VERTICAL_WRAP_CONTENT;

    ///////////////////////////////////////////////////////////////////////////////////////////////
    // Sizing mode
    ///////////////////////////////////////////////////////////////////////////////////////////////

    public final static int SCALE_INSIDE = 1;
    public final static int SCALE_FILL_WIDTH = 2;
    public final static int SCALE_FILL_HEIGHT = 3;
    public final static int SCALE_FIT = 4;
    public final static int SCALE_CROP = 5;
    public final static int SCALE_FILL_BOUNDS = 6;


    public static Companion companion = new Companion();

    /**
     * Sets the way the player handles the content
     *
     * @param scroll set the horizontal behavior (NONE|SCROLL_HORIZONTAL|SCROLL_VERTICAL)
     * @param alignment set the alignment of the content (TOP|CENTER|BOTTOM|START|END)
     * @param sizing set the type of sizing for the content (NONE|SIZING_LAYOUT|SIZING_SCALE)
     * @param mode set the mode of sizing, either LAYOUT modes or SCALE modes
     *             the LAYOUT modes are:
     *             - LAYOUT_MATCH_PARENT
     *             - LAYOUT_WRAP_CONTENT
     *             or adding an horizontal mode and a vertical mode:
     *             - LAYOUT_HORIZONTAL_MATCH_PARENT
     *             - LAYOUT_HORIZONTAL_WRAP_CONTENT
     *             - LAYOUT_HORIZONTAL_FIXED
     *             - LAYOUT_VERTICAL_MATCH_PARENT
     *             - LAYOUT_VERTICAL_WRAP_CONTENT
     *             - LAYOUT_VERTICAL_FIXED
     *             The LAYOUT_*_FIXED modes will use the intrinsic document size
     */
    public RootContentBehavior(int scroll, int alignment, int sizing, int mode) {
        this.scroll = scroll;
        this.alignment = alignment;
        this.sizing = sizing;
        this.mode = mode;
    }

    @Override
    public void write(WireBuffer buffer) {
        write(buffer);
    }

    @Override
    public String toString() {
        return "ROOT_CONTENT_BEHAVIOR scroll: " + scroll + " sizing: " + sizing + " mode: " + mode;
    }

    @Override
    public void apply(Context context) {
        context.setRootContentBehavior(scroll, alignment, sizing, mode);
    }

    @Override
    public String deepToString(String indent) {
        return toString();
    }

    public static class Companion implements CompanionOperation {

        @Override
        public String name() {
            return "RootContentBehavior";
        }

        @Override
        public int id() {
            return Operations.ROOT_CONTENT_BEHAVIOR;
        }

        public void apply(WireBuffer buffer, int scroll, int alignment, int sizing, int mode) {
            buffer.start(Operations.ROOT_CONTENT_BEHAVIOR);
            buffer.writeInt(scroll);
            buffer.writeInt(alignment);
            buffer.writeInt(sizing);
            buffer.writeInt(mode);
        }

        @Override
        public void read(WireBuffer buffer, ArrayList<Operation> operations) {
            int scroll = buffer.readInt();
            int alignment = buffer.readInt();
            int sizing = buffer.readInt();
            int mode = buffer.readInt();
            RootContentBehavior rootContentBehavior =
                    new RootContentBehavior(scroll, alignment, sizing, mode);
            operations.add(rootContentBehavior);
        }
    }
}
