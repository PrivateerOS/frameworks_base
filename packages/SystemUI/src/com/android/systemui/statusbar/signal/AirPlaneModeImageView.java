/*
 * Copyright (C) 2014 The Android Open Source Project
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

package com.android.systemui.statusbar.signal;

import com.android.systemui.statusbar.policy.NetworkController;
import com.android.systemui.statusbar.policy.NetworkController.NetworkSignalChangedCallback;

import android.content.Context;
import android.util.AttributeSet;
import android.util.Log;
import com.android.systemui.R;

public class AirPlaneModeImageView extends AbstractRefreshableImageView {
    private static final String TAG = "AirPlaneModeImageView";

    public AirPlaneModeImageView(Context context) {
        super(context);
    }

    public AirPlaneModeImageView(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    @Override
    protected void initRefreshReasonList() {
        mRefreshReason = NetworkController.REASON_AIRPLANEMODE_CHANGED
                | NetworkController.REASON_CONFIGURATION_CHANGED;
    }

    @Override
    protected boolean isVisible() {
        // TODO We can add code here to judge the subscription.
        return mNC.isAirplaneMode();
    }

    @Override
    protected void updateImageResource() {
        setImageResource(R.drawable.stat_sys_signal_flightmode);
    }

    @Override
    protected void notifySignalsChangedCallbacks() {
        for (NetworkSignalChangedCallback cb : mNC.mSignalsChangedCallbacks) {
            cb.onAirplaneModeChanged(mNC.isAirplaneMode());
        }
    }
}
