/*
 * Copyright (C) 2022 The Android Open Source Project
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

package com.android.test.hwui;

import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Paint;
import android.graphics.RenderEffect;
import android.graphics.Shader;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ScrollView;

@SuppressWarnings({"UnusedDeclaration"})
public class BackdropBlurActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        final ScrollView scrollView = new ScrollView(this);
        final FrameLayout innerFrame = new FrameLayout(this);
        final View backgroundView = new View(this);
        backgroundView.setBackgroundResource(R.drawable.robot_repeated);
        innerFrame.addView(backgroundView, ViewGroup.LayoutParams.MATCH_PARENT, 5000);
        scrollView.addView(innerFrame,
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);

        final FrameLayout layout = new FrameLayout(this);
        layout.addView(scrollView,
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        layout.addView(new BackdropBlurView(this),
                ViewGroup.LayoutParams.MATCH_PARENT, 280);
        setContentView(layout);
    }

    private static class BackdropBlurView extends View {
        private final float mBlurRadius = 50f;
        private final float mSaturation = 1.8f;
        private final Paint mPaint;

        BackdropBlurView(Context c) {
            super(c);
            mPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

            // init RenderEffect.
            final RenderEffect blurEffect = RenderEffect.createBlurEffect(
                    mBlurRadius, mBlurRadius,
                    null, Shader.TileMode.MIRROR // MIRROR is the right choice for blur.
            );

            final ColorMatrix colorMatrix = new ColorMatrix();
            colorMatrix.setSaturation(mSaturation);
            final RenderEffect saturationEffect = RenderEffect.createColorFilterEffect(
                    new ColorMatrixColorFilter(colorMatrix), blurEffect
            );

            mPaint.setRenderEffect(saturationEffect);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);

            int layer = canvas.saveLayer(0, 0, getWidth(), getHeight(), mPaint, true);
            canvas.restoreToCount(layer);
            canvas.drawColor(0xAAFFFFFF);
        }
    }
}
