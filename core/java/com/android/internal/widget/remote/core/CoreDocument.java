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

import com.android.internal.widget.remote.core.operations.RootContentBehavior;
import com.android.internal.widget.remote.core.operations.Theme;
import java.util.ArrayList;
import java.util.HashSet;

/**
 * Represents a platform independent RemoteCompose document,
 * containing RemoteCompose operations + state
 */
public class CoreDocument {

    ArrayList<Operation> operations;
    RemoteComposeState remoteComposeState = new RemoteComposeState();

    // Semantic version of the document
    Version version = new Version(0, 1, 0);

    String contentDescription; // text description of the document (used for accessibility)

    long requiredCapabilities = 0L; // bitmask indicating needed capabilities of the player (unused)
    int width = 0; // horizontal dimension of the document in pixels
    int height = 0; // vertical dimension of the document in pixels

    int contentScroll = RootContentBehavior.NONE;
    int contentSizing = RootContentBehavior.NONE;
    int contentMode = RootContentBehavior.NONE;

    int contentAlignment = RootContentBehavior.ALIGNMENT_CENTER;


    public String getContentDescription() { return contentDescription; }

    public void setContentDescription(String contentDescription) {
        this.contentDescription = contentDescription;
    }

    public long getRequiredCapabilities() {
        return requiredCapabilities;
    }

    public void setRequiredCapabilities(long requiredCapabilities) {
        this.requiredCapabilities = requiredCapabilities;
    }

    public int getWidth() {
        return width;
    }

    public void setWidth(int width) {
        this.width = width;
    }

    public int getHeight() {
        return height;
    }

    public void setHeight(int height) {
        this.height = height;
    }

    public RemoteComposeBuffer getBuffer() {
        return buffer;
    }

    public void setBuffer(RemoteComposeBuffer buffer) {
        this.buffer = buffer;
    }

    public RemoteComposeState getRemoteComposeState() {
        return remoteComposeState;
    }

    public void setRemoteComposeState(RemoteComposeState remoteComposeState) {
        this.remoteComposeState = remoteComposeState;
    }

    RemoteComposeBuffer buffer = new RemoteComposeBuffer(remoteComposeState);

    public int getContentScroll() { return contentScroll; }
    public int getContentSizing() { return contentSizing; }
    public int getContentMode() { return contentMode; }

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
    public void setRootContentBehavior(int scroll, int alignment, int sizing, int mode) {
        this.contentScroll = scroll;
        this.contentAlignment = alignment;
        this.contentSizing = sizing;
        this.contentMode = mode;
    }

    /**
     * Given dimensions w x h of where to paint the content, returns the corresponding scale factor
     * according to the contentSizing information
     *
     * @param w horizontal dimension of the rendering area
     * @param h vertical dimension of the rendering area
     * @param scaleOutput will contain the computed scale factor
     */
    public void computeScale(float w, float h, float[] scaleOutput) {
        float contentScaleX = 1f;
        float contentScaleY = 1f;
        if (contentSizing == RootContentBehavior.SIZING_SCALE) {
            // we need to add canvas transforms ops here
            switch (contentMode) {
                case RootContentBehavior.SCALE_INSIDE: {
                    float scaleX = w / width;
                    float scaleY = h / height;
                    float scale = Math.min(1f, Math.min(scaleX, scaleY));
                    contentScaleX = scale;
                    contentScaleY = scale;
                }
                break;
                case RootContentBehavior.SCALE_FIT: {
                    float scaleX = w / width;
                    float scaleY = h / height;
                    float scale = Math.min(scaleX, scaleY);
                    contentScaleX = scale;
                    contentScaleY = scale;
                }
                break;
                case RootContentBehavior.SCALE_FILL_WIDTH: {
                    float scale = w / width;
                    contentScaleX = scale;
                    contentScaleY = scale;
                }
                break;
                case RootContentBehavior.SCALE_FILL_HEIGHT: {
                    float scale = h / height;
                    contentScaleX = scale;
                    contentScaleY = scale;
                }
                break;
                case RootContentBehavior.SCALE_CROP: {
                    float scaleX = w / width;
                    float scaleY = h / height;
                    float scale = Math.max(scaleX, scaleY);
                    contentScaleX = scale;
                    contentScaleY = scale;
                }
                break;
                case RootContentBehavior.SCALE_FILL_BOUNDS: {
                    float scaleX = w / width;
                    float scaleY = h / height;
                    contentScaleX = scaleX;
                    contentScaleY = scaleY;
                }
            }
        }
        scaleOutput[0] = contentScaleX;
        scaleOutput[1] = contentScaleY;
    }

    /**
     * Given dimensions w x h of where to paint the content, returns the corresponding translation
     * according to the contentAlignment information
     *
     * @param w horizontal dimension of the rendering area
     * @param h vertical dimension of the rendering area
     * @param contentScaleX the horizontal scale we are going to use for the content
     * @param contentScaleY the vertical scale we are going to use for the content
     * @param translateOutput will contain the computed translation
     */
    private void computeTranslate(float w, float h, float contentScaleX, float contentScaleY,
                                  float[] translateOutput) {
        int horizontalContentAlignment = contentAlignment & 0xF0;
        int verticalContentAlignnment = contentAlignment & 0xF;
        float translateX = 0f;
        float translateY = 0f;
        float contentWidth = width * contentScaleX;
        float contentHeight = height * contentScaleY;

        switch (horizontalContentAlignment) {
            case RootContentBehavior.ALIGNMENT_START: {
                // nothing
            } break;
            case RootContentBehavior.ALIGNMENT_HORIZONTAL_CENTER: {
                translateX = (w - contentWidth) / 2f;
            } break;
            case RootContentBehavior.ALIGNMENT_END: {
                translateX = w - contentWidth;
            } break;
        }
        switch (verticalContentAlignnment) {
            case RootContentBehavior.ALIGNMENT_TOP: {
                // nothing
            } break;
            case RootContentBehavior.ALIGNMENT_VERTICAL_CENTER: {
                translateY = (h - contentHeight) / 2f;
            } break;
            case RootContentBehavior.ALIGNMENT_BOTTOM: {
                translateY = h - contentHeight;
            } break;
        }

        translateOutput[0] = translateX;
        translateOutput[1] = translateY;
    }

    public  HashSet<ClickAreaRepresentation> getClickAreas() {
        return clickAreas;
    }

    public static interface ClickCallbacks {
        void click(int id, String metadata);
    }

    HashSet<ClickCallbacks> clickListeners = new HashSet<>();
    HashSet<ClickAreaRepresentation> clickAreas = new HashSet<>();

    class Version {
        public final int major;
        public final int minor;
        public final int patchLevel;

        public Version(int major, int minor, int patchLevel) {
            this.major = major;
            this.minor = minor;
            this.patchLevel = patchLevel;
        }
    }

    public class ClickAreaRepresentation {
        int id;
        String contentDescription;
        float left;
        float top;
        float right;
        float bottom;
        String metadata;

        public ClickAreaRepresentation(int id,
                                       String contentDescription,
                                       float left,
                                       float top,
                                       float right,
                                       float bottom,
                                       String metadata) {
            this.id = id;
            this.contentDescription = contentDescription;
            this.left = left;
            this.top = top;
            this.right = right;
            this.bottom = bottom;
            this.metadata = metadata;
        }

        public boolean contains(float x,float y)  {
            return x >= left && x < right
                    && y >= top && y < bottom;
        }

        public float getLeft() { return left; }
        public float getTop() { return top; }
        public float width() {
            return Math.max(0, right - left);
        }

        public float height() {
            return Math.max(0, bottom - top);
        }

        public int getId() {
            return id;
        }

        public String getContentDescription() {
            return contentDescription;
        }
        public String getMetadata() {
            return metadata;
        }
    }

    /**
     * Load operations from the given buffer
     */
    public void initFromBuffer(RemoteComposeBuffer buffer) {
        operations = new ArrayList < Operation > ();
        buffer.inflateFromBuffer(operations);
    }

    /**
     * Called when an initialization is needed, allowing the document to eg load
     * resources / cache them.
     */
    public void initializeContext(Context context) {
        remoteComposeState.reset();
        clickAreas.clear();

        context.document = this;
        context.remoteComposeState = remoteComposeState;

        // mark context to be in DATA mode, which will skip the painting ops.
        context.mode = Context.ContextMode.DATA;
        for (Operation op: operations) {
            op.apply(context);
        }
        context.mode = Context.ContextMode.UNSET;
    }

    ///////////////////////////////////////////////////////////////////////////////////////////////
    // Document infos
    ///////////////////////////////////////////////////////////////////////////////////////////////

    /**
     * Returns true if the document can be displayed given this version of the player
     *
     * @param majorVersion the max major version supported by the player
     * @param minorVersion the max minor version supported by the player
     * @param capabilities a bitmask of capabilities the player supports (unused for now)
     */
    public boolean canBeDisplayed(int majorVersion,int minorVersion,long capabilities) {
        return version.major <= majorVersion && minorVersion <= minorVersion;
    }

    /**
     * Set the document version, following semantic versioning.
     *
     * @param majorVersion major version number, increased upon changes breaking the compatibility
     * @param minorVersion minor version number, increased when adding new features
     * @param patch        patch level, increased upon bugfixes
     */
    void  setVersion(int majorVersion, int minorVersion,int  patch) {
        version = new Version(majorVersion, minorVersion, patch);
    }

    ///////////////////////////////////////////////////////////////////////////////////////////////
    // Click handling
    ///////////////////////////////////////////////////////////////////////////////////////////////

    /**
     * Add a click area to the document, in root coordinates. We are not doing any specific sorting
     * through the declared areas on click detections, which means that the first one containing
     * the click coordinates will be the one reported; the order of addition of those click areas
     * is therefore meaningful.
     *
     * @param id       the id of the area, which will be reported on click
     * @param contentDescription the content description (used for accessibility)
     * @param left     the left coordinate of the click area (in pixels)
     * @param top      the top coordinate of the click area (in pixels)
     * @param right    the right coordinate of the click area (in pixels)
     * @param bottom   the bottom coordinate of the click area (in pixels)
     * @param metadata arbitrary metadata associated with the are, also reported on click
     */
    public void addClickArea(int id, String contentDescription,
                             float left,float top,float right,float bottom, String metadata) {
        clickAreas.add(new ClickAreaRepresentation(id, contentDescription, left, top, right, bottom, metadata));
    }

    /**
     * Add a click listener. This will get called when a click is detected on the document
     *
     * @param callback called when a click area has been hit, passing the click are id and metadata.
     */
    public void addClickListener(ClickCallbacks callback) {
        clickListeners.add(callback);
    }

    /**
     * Passing a click event to the document. This will possibly result in calling the click
     * listeners.
     */
    public void onClick(float x,float y) {
        for (ClickAreaRepresentation clickArea: clickAreas) {
            if (clickArea.contains(x, y)) {
                warnClickListeners(clickArea);
            }
        }
    }

    /**
     * Programmatically trigger the click response for the given id
     *
     * @param id the click area id
     */
    public void performClick(int id) {
        for (ClickAreaRepresentation clickArea: clickAreas) {
            if (clickArea.id == id) {
                warnClickListeners(clickArea);
            }
        }
    }

    /**
     * Warn click listeners when a click area is activated
     */
    private void warnClickListeners(ClickAreaRepresentation clickArea) {
        for (ClickCallbacks listener: clickListeners) {
            listener.click(clickArea.id, clickArea.metadata);
        }
    }

    ///////////////////////////////////////////////////////////////////////////////////////////////
    // Painting
    ///////////////////////////////////////////////////////////////////////////////////////////////

    private final float[] scaleOutput = new float[2];
    private final float[] translateOutput = new float[2];

    /**
     * Paint the document
     *
     * @param context the provided PaintContext
     * @param theme   the theme we want to use for this document.
     */
    public void paint(Context context, int theme) {
        context.mode = Context.ContextMode.PAINT;

        // current theme starts as UNSPECIFIED, until a Theme setter
        // operation gets executed and modify it.
        context.setTheme(Theme.UNSPECIFIED);

        context.remoteComposeState = remoteComposeState;
        if (contentSizing == RootContentBehavior.SIZING_SCALE) {
            // we need to add canvas transforms ops here
            computeScale(context.width, context.height, scaleOutput);
            computeTranslate(context.width, context.height,
                    scaleOutput[0], scaleOutput[1], translateOutput);
            context.paintContext.translate(translateOutput[0], translateOutput[1]);
            context.paintContext.scale(scaleOutput[0], scaleOutput[1]);
        }
        for (Operation op : operations) {
            // operations will only be executed if no theme is set (ie UNSPECFIED)
            // or the theme is equal as the one passed in argument to paint.
            boolean apply = true;
            if (theme != Theme.UNSPECIFIED) {
                apply = op instanceof Theme // always apply a theme setter
                        || context.getTheme() == theme
                        || context.getTheme() == Theme.UNSPECIFIED;
            }
            if (apply) {
                op.apply(context);
            }
        }
        context.mode = Context.ContextMode.UNSET;
    }

}
