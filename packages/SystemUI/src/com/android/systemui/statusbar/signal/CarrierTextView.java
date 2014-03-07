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
import android.telephony.ServiceState;
import android.util.AttributeSet;
import android.util.Log;
import android.widget.TextView;

import com.android.systemui.R;
import com.android.systemui.statusbar.policy.NetworkController;
import com.android.systemui.statusbar.policy.NetworkController.RefreshCallback;

public class CarrierTextView extends TextView implements RefreshCallback {
    private static final String TAG = "CarrierTextView";
    NetworkController mNC;
    int mRefreshReason;

    public CarrierTextView(Context context) {
        super(context);
        initRefreshReasonList();
    }

    public CarrierTextView(Context context, AttributeSet attrs) {
        super(context, attrs);
        initRefreshReasonList();
    }

    private void initRefreshReasonList() {
        mRefreshReason = NetworkController.REASON_AIRPLANEMODE_CHANGED
                | NetworkController.REASON_SERVICE_STATE_CHANGED
                | NetworkController.REASON_SPN_CHANGED
                | NetworkController.REASON_CONFIGURATION_CHANGED;
    }

    public void onRefresh(int reason) {
        if ((mRefreshReason & reason) == 0) {
            return;
        }
        String label = null;
        if (mNC.hasMobileDataFeature() || mNC.hasVoiceCallingFeature()) {
            label = getMobileLabelText();
        } else {
            label = getCombineLabelText();
        }

        if (getText() != label) {
            setText(label);
            Log.d(TAG, "CarrierLabel :" + label);
        }
    }

    private String getMobileLabelText() {
        String mobileLabel;
        if (mNC.isAirplaneMode()) {
            mobileLabel = mContext.getString(R.string.accessibility_airplane_mode);
        } else {
            mobileLabel = mNC.getNetworkName();
        }
        return mobileLabel;
    }

    private String getCombineLabelText() {
        //For Tablets device
        String combinedLabel;
        int resId = 0;
        if (mNC.isAirplaneMode()) {
            resId = R.string.accessibility_airplane_mode;
        } else {
            resId = R.string.status_bar_settings_signal_meter_disconnected;
        }
        if (mNC.isWifiConnected()) {
            String wifiLabel = mNC.getWifiSsid();
            if (wifiLabel == null) {
                resId = R.string.status_bar_settings_signal_meter_wifi_nossid;
            } else {
                resId = 0;
            }
        }

        if (mNC.isBluetoothTethered()) {
            resId = R.string.bluetooth_tethered;
        }

        if (mNC.isEthernetConnected()) {
            resId = R.string.ethernet_label;
        }
        combinedLabel = mContext.getString(resId);
        return combinedLabel;
    }

    public void setNetworkController(NetworkController nc) {
        mNC = nc;
    }
}
