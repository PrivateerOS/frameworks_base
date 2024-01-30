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
package com.android.internal.widget.remote.player.platform;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Point;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;

import com.android.internal.widget.remote.core.CoreDocument;
import com.android.internal.widget.remote.core.operations.RootContentBehavior;
import com.android.internal.widget.remote.core.operations.Theme;
import com.android.internal.widget.remote.player.RemoteComposeDocument;

import java.util.HashSet;

/**
 * Internal view handling the actual painting / interactions
 */
public class RemoteComposeCanvas extends FrameLayout implements View.OnAttachStateChangeListener {

    boolean USE_VIEW_AREA_CLICK = true; // Use views to represent click areas
    RemoteComposeDocument document = null;
    int theme = Theme.LIGHT;
    boolean inActionDown = false;
    boolean debug = false;
    Point actionDownPoint = new Point(0, 0);

    public RemoteComposeCanvas(Context context) {
        super(context);
        if (USE_VIEW_AREA_CLICK) {
            addOnAttachStateChangeListener(this);
        }
    }

    public RemoteComposeCanvas(Context context, AttributeSet attrs) {
        super(context, attrs);
        if (USE_VIEW_AREA_CLICK) {
            addOnAttachStateChangeListener(this);
        }
    }

    public RemoteComposeCanvas(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        setBackgroundColor(Color.WHITE);
        if (USE_VIEW_AREA_CLICK) {
            addOnAttachStateChangeListener(this);
        }
    }

    public void setDebug(boolean value) {
        if (debug != value) {
            debug = value;
            if (USE_VIEW_AREA_CLICK) {
                for (int i = 0; i < getChildCount(); i++) {
                    View child = getChildAt(i);
                    if (child instanceof ClickAreaView) {
                        ((ClickAreaView) child).setDebug(debug);
                    }
                }
            }
            invalidate();
        }
    }

    public void setDocument(RemoteComposeDocument value) {
        document = value;
        document.initializeContext(apContext);
        setContentDescription(document.getDocument().getContentDescription());
        requestLayout();
    }

    AndroidContext apContext = new AndroidContext();

    @Override
    public void onViewAttachedToWindow(View view) {
        HashSet<CoreDocument.ClickAreaRepresentation> clickAreas = document
                .getDocument().getClickAreas();
        removeAllViews();
        for (CoreDocument.ClickAreaRepresentation area : clickAreas) {
            ClickAreaView viewArea = new ClickAreaView(getContext(), debug,
                    area.getId(), area.getContentDescription(),
                    area.getMetadata());
            int w = (int) area.width();
            int h = (int) area.height();
            FrameLayout.LayoutParams param = new FrameLayout.LayoutParams(w, h);
            param.width = w;
            param.height = h;
            param.leftMargin = (int) area.getLeft();
            param.topMargin = (int) area.getTop();
            viewArea.setOnClickListener(view1 -> document.getDocument().performClick(area.getId()));
            addView(viewArea, param);
        }
    }

    @Override
    public void onViewDetachedFromWindow(View view) {
        removeAllViews();
    }


    public  interface ClickCallbacks {
        void click(int id, String metadata);
    }

    public void addClickListener(ClickCallbacks callback) {
        if (document == null) {
            return;
        }
        document.getDocument().addClickListener((id, metadata) -> callback.click(id, metadata));
    }

    public int getTheme() {
        return theme;
    }

    public void setTheme(int theme) {
        this.theme = theme;
    }

    public boolean onTouchEvent(MotionEvent event) {
        if (USE_VIEW_AREA_CLICK) {
            return super.onTouchEvent(event);
        }
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN: {
                actionDownPoint.x = (int) event.getX();
                actionDownPoint.y = (int) event.getY();
                inActionDown = true;
                return true;
            }
            case MotionEvent.ACTION_CANCEL: {
                inActionDown = false;
                return true;
            }
            case MotionEvent.ACTION_UP: {
                inActionDown = false;
                performClick();
                return true;
            }
            case MotionEvent.ACTION_MOVE: {
            }
        }
        return false;
    }

    @Override
    public boolean performClick() {
        if (USE_VIEW_AREA_CLICK) {
            return super.performClick();
        }
        document.getDocument().onClick((float) actionDownPoint.x, (float) actionDownPoint.y);
        super.performClick();
        return true;
    }

    public int measureDimension(int measureSpec, int intrinsicSize) {
        int result = intrinsicSize;
        int mode = MeasureSpec.getMode(measureSpec);
        int size = MeasureSpec.getSize(measureSpec);
        switch (mode) {
            case MeasureSpec.EXACTLY:
                result = size;
                break;
            case MeasureSpec.AT_MOST:
                result = Integer.min(size, intrinsicSize);
                break;
            case MeasureSpec.UNSPECIFIED:
                result = intrinsicSize;
        }
        return result;
    }

    private final static float[] scaleOutput = new float[2];

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        super.onMeasure(widthMeasureSpec, heightMeasureSpec);
        if (document == null) {
            return;
        }
        int w = measureDimension(widthMeasureSpec, document.getWidth());
        int h = measureDimension(heightMeasureSpec, document.getHeight());

        if (!USE_VIEW_AREA_CLICK) {
            if (document.getDocument().getContentSizing() == RootContentBehavior.SIZING_SCALE) {
                document.getDocument().computeScale(w, h, scaleOutput);
                w = (int) (document.getWidth() * scaleOutput[0]);
                h = (int) (document.getHeight() * scaleOutput[1]);
            }
        }
        setMeasuredDimension(w, h);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (document == null) {
            return;
        }
        apContext.setDebug(debug);
        apContext.useCanvas(canvas);
        apContext.width = getWidth();
        apContext.height = getHeight();
        document.paint(apContext, theme);
    }

}
