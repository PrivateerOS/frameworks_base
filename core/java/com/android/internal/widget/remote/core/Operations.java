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

import com.android.internal.widget.remote.core.operations.BitmapData;
import com.android.internal.widget.remote.core.operations.ClickArea;
import com.android.internal.widget.remote.core.operations.RootContentDescription;
import com.android.internal.widget.remote.core.operations.DrawBitmapInt;
import com.android.internal.widget.remote.core.operations.Header;
import com.android.internal.widget.remote.core.operations.RootContentBehavior;
import com.android.internal.widget.remote.core.operations.TextData;
import com.android.internal.widget.remote.core.operations.Theme;
import com.android.internal.widget.remote.core.operations.utilities.IntMap;

/**
 * List of operations supported in a RemoteCompose document
 */
public class Operations {

    ////////////////////////////////////////
    // Protocol
    ////////////////////////////////////////
    public final static int HEADER = 0;
    public final static int LOAD_BITMAP = 4;
    public final static int THEME = 63;
    public final static int CLICK_AREA = 64;
    public final static int ROOT_CONTENT_BEHAVIOR = 65;
    public final static int ROOT_CONTENT_DESCRIPTION = 103;

    ////////////////////////////////////////
    // Draw commands
    ////////////////////////////////////////
    public final static int DRAW_BITMAP = 44;
    public final static int DRAW_BITMAP_INT = 66;
    public final static int DATA_BITMAP = 101;
    public final static int DATA_TEXT = 102;


    public static IntMap<CompanionOperation> map = new IntMap<>();

    static {
        map.put(HEADER, Header.companion);
        map.put(DRAW_BITMAP_INT, DrawBitmapInt.companion);
        map.put(DATA_BITMAP, BitmapData.companion);
        map.put(DATA_TEXT, TextData.companion);
        map.put(THEME, Theme.companion);
        map.put(CLICK_AREA, ClickArea.companion);
        map.put(ROOT_CONTENT_BEHAVIOR, RootContentBehavior.companion);
        map.put(ROOT_CONTENT_DESCRIPTION, RootContentDescription.companion);
    }

}
