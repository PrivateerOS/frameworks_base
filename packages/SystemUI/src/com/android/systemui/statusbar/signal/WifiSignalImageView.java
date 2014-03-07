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

import android.content.Context;
import android.graphics.Bitmap;
import android.net.wifi.WifiManager;
import android.util.AttributeSet;
import android.util.Log;

import com.android.systemui.statusbar.policy.NetworkController;
import com.android.systemui.statusbar.policy.NetworkController.NetworkSignalChangedCallback;
import com.android.systemui.R;

public class WifiSignalImageView extends AbstractRefreshableImageView {
    private static final String TAG = "WifiSignalImageView";
    private int mWifiLevel = -1;

    public WifiSignalImageView(Context context) {
        super(context);
    }

    public WifiSignalImageView(Context context, AttributeSet attrs) {
        super(context, attrs);
        setImageDrawable(context.getResources().getDrawable(
                R.drawable.sys_signal_wifi_level));
    }


    @Override
    protected void loadConfiguration() {
        super.loadConfiguration();
        setImageDrawable(mContext.getResources().getDrawable(
                R.drawable.sys_signal_wifi_level));
    }

    @Override
    protected void initRefreshReasonList() {
        mRefreshReason = NetworkController.REASON_WIFI_SIGNAL_CHANGED
                | NetworkController.REASON_MOBILE_DATA_TYPE_CHANGED
                | NetworkController.REASON_MOBILE_DATA_ACTIVITY_CHANGED
                | NetworkController.REASON_CONFIGURATION_CHANGED;
    }

    @Override
    protected void updateImageResource() {
        int newLevel = mNC.getWifiLevel();
        if (mWifiLevel != newLevel) {
            mWifiLevel = newLevel;
            setImageLevel(mWifiLevel);
        }
    }

    @Override
    protected boolean isVisible() {
        return mNC.isWifiConnected();
    }

    @Override
    protected void notifySignalsChangedCallbacks() {
        for (NetworkSignalChangedCallback cb : mNC.mSignalsChangedCallbacks) {
            boolean wifiEnabled = isVisible();
            String wifiSsid = mNC.getWifiSsid();
            String wifiDesc = wifiEnabled ? wifiSsid : null;
            Bitmap wifiBitmap = wifiEnabled ?
                                getCurrentBitmap(getDrawable(), mWifiLevel, null) : null;
            int wifiActivity = mNC.getWifiActivity();
            boolean wifiIn = wifiSsid != null
                             && (wifiActivity == WifiManager.DATA_ACTIVITY_INOUT
                             || wifiActivity == WifiManager.DATA_ACTIVITY_IN);
            boolean wifiOut = wifiSsid != null
                             && (wifiActivity == WifiManager.DATA_ACTIVITY_INOUT
                             || wifiActivity == WifiManager.DATA_ACTIVITY_OUT);
            cb.onWifiSignalChanged(wifiEnabled, wifiBitmap, wifiIn, wifiOut,
                    getWifiSignalContentDescription(mWifiLevel), wifiDesc);
        }
    }
}
