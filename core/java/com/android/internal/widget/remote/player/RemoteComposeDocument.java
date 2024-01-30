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
package com.android.internal.widget.remote.player;

import com.android.internal.widget.remote.core.Context;
import com.android.internal.widget.remote.core.CoreDocument;
import com.android.internal.widget.remote.core.RemoteComposeBuffer;

import java.io.InputStream;

/**
 * Public API to create a new RemoteComposeDocument coming from an input stream
 */
public class RemoteComposeDocument {

    CoreDocument document = new CoreDocument();

    public RemoteComposeDocument(InputStream inputStream) {
        RemoteComposeBuffer buffer =
                RemoteComposeBuffer.fromInputStream(inputStream, document.getRemoteComposeState());
        document.initFromBuffer(buffer);
    }

    public CoreDocument getDocument() {
        return document;
    }

    public void setDocument(CoreDocument document) {
        this.document = document;
    }

    /**
     * Called when an initialization is needed, allowing the document to eg load
     * resources / cache them.
     */
    public void initializeContext(Context context) {
        document.initializeContext(context);
    }

    /**
     * Returns the width of the document in pixels
     */
    public int getWidth() {
        return document.getWidth();
    }

    /**
     * Returns the height of the document in pixels
     */
    public int getHeight() {
        return document.getHeight();
    }

    ///////////////////////////////////////////////////////////////////////////////////////////////
    // Painting
    ///////////////////////////////////////////////////////////////////////////////////////////////

    /**
     * Paint the document
     *
     * @param context the provided PaintContext
     * @param theme   the theme we want to use for this document.
     */
    public void paint(Context context, int theme) {
        document.paint(context, theme);
    }

    /**
     * Returns true if the document can be displayed given this version of the player
     *
     * @param majorVersion the max major version supported by the player
     * @param minorVersion the max minor version supported by the player
     * @param capabilities a bitmask of capabilities the player supports (unused for now)
     */
    public boolean canBeDisplayed(int majorVersion, int minorVersion, long capabilities) {
        return document.canBeDisplayed(majorVersion, minorVersion, capabilities);
    }

}