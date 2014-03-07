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
import android.util.AttributeSet;
import android.util.Log;

import com.android.systemui.statusbar.policy.NetworkController;
import com.android.systemui.statusbar.policy.NetworkController.NetworkSignalChangedCallback;
import com.android.systemui.R;

public class DataTypeImageView extends AbstractRefreshableImageView {
    private static final String TAG = "DataTypeImageView";
    private int[] mState = {};
    private int mLevel = -1;

    private static final int[] STATE_ROAMING_CONNECTED = {
        R.attr.state_roaming, R.attr.state_connected
    };

    private static final int[] STATE_ROAMING_DISCONNECTED = {
        R.attr.state_roaming
    };

    private static final int[] STATE_HOME_CONNECTED = {
        R.attr.state_connected
    };

    private static final int[] STATE_HOME_DISCONNECTED = {};

    public DataTypeImageView(Context context) {
        super(context);
    }

    public DataTypeImageView(Context context, AttributeSet attrs) {
        super(context, attrs);
        setImageDrawable(context.getResources().getDrawable(
                R.drawable.sys_signal_mobile_data_type_selector));
    }

    @Override
    protected void loadConfiguration() {
        super.loadConfiguration();
        setImageDrawable(mContext.getResources().getDrawable(
                R.drawable.sys_signal_mobile_data_type_selector));
    }

    @Override
    protected void updateImageResource() {
        boolean isRoaming = isRoaming();
        int[] newState;
        if (isRoaming) {
            newState = isDataConnected() ? STATE_ROAMING_CONNECTED : STATE_ROAMING_DISCONNECTED;
        } else {
            newState = isDataConnected() ? STATE_HOME_CONNECTED : STATE_HOME_DISCONNECTED;
        }
        int newLevel = getDataType();
        if (mState != newState || mLevel != newLevel) {
            mState = newState;
            mLevel = newLevel;
            setImageState(mState, true);
            setImageLevel(mLevel);
        }
    }

    @Override
    protected void initRefreshReasonList() {
        mRefreshReason = NetworkController.REASON_MOBILE_DATA_TYPE_CHANGED
                | NetworkController.REASON_MOBILE_DATA_ACTIVITY_CHANGED
                | NetworkController.REASON_SERVICE_STATE_CHANGED
                | NetworkController.REASON_WIFI_SIGNAL_CHANGED
                | NetworkController.REASON_CONFIGURATION_CHANGED;
    }

    @Override
    protected boolean isVisible() {
        return showMobileDataIcon();
    }

    @Override
    protected void notifySignalsChangedCallbacks() {
        for (NetworkSignalChangedCallback cb : mNC.mSignalsChangedCallbacks) {
            mDataTypeBitmap = getCurrentBitmap(getDrawable(), mLevel, mState);
            boolean enabled = isEmergencyOnly() ? false : hasMobileDataFeature();
            String networkName =  isEmergencyOnly() ? null : mNC.getNetworkName();
            cb.onMobileDataSignalChanged(enabled, getCurrentSignalStrengthBitmap(),
                    getCurrentPhoneSignalContentDescription(), mDataTypeBitmap, isMobileDataIn(),
                    isMobileDataOut(), getDataNetTypeContentDescription(), networkName);
        }
    }
}
