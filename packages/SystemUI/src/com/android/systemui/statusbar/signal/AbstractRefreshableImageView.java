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
import android.content.res.TypedArray;
import android.graphics.Bitmap;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.LevelListDrawable;
import android.graphics.drawable.StateListDrawable;
import android.telephony.ServiceState;
import android.telephony.SignalStrength;
import android.telephony.TelephonyManager;
import android.util.AttributeSet;
import android.util.Log;
import android.widget.ImageView;
import android.view.View;

import com.android.internal.telephony.IccCardConstants;
import com.android.internal.telephony.RILConstants;
import com.android.systemui.statusbar.policy.NetworkController;
import com.android.systemui.statusbar.policy.NetworkController.RefreshCallback;
import com.android.systemui.R;

public abstract class AbstractRefreshableImageView extends ImageView implements RefreshCallback {
    private static final String TAG = "AbstractRefreshableView";

    protected NetworkController mNC;
    protected int mRefreshReason = 0x0;
    protected Bitmap mPhoneSignalBitmap;
    protected Bitmap mDataTypeBitmap;
    private String[] mContentDescriptionPhoneSignalArray;
    private String[] mContentDescriptionDataTypeArray;
    private String[] mContentDescriptionWifiSignalArray;
    protected String mContentDescriptionPhoneSignal;

    public AbstractRefreshableImageView(Context context) {
        super(context);
        initRefreshReasonList();
    }

    public AbstractRefreshableImageView(Context context, AttributeSet attrs) {
        super(context, attrs);
        initRefreshReasonList();
        loadConfiguration();
    }

    protected abstract void initRefreshReasonList();
    protected abstract void updateImageResource();
    protected abstract boolean isVisible();

    protected void loadConfiguration() {
        mContentDescriptionDataTypeArray = mContext.getResources().getStringArray(
                R.array.data_type_content_description);
        mContentDescriptionPhoneSignalArray = mContext.getResources().getStringArray(
                R.array.phone_signal_content_description);
        mContentDescriptionWifiSignalArray = mContext.getResources().getStringArray(
                R.array.wifi_content_description);
    }

    public void onRefresh(int reason) {
        if (!isReasonAllowed(reason)) {
            return;
        }

        if ((reason & NetworkController.REASON_CONFIGURATION_CHANGED) != 0) {
            loadConfiguration();
        }

        if (!isVisible()) {
            if (getVisibility() != View.GONE) setVisibility(View.GONE);
            notifySignalsChangedCallbacks();
            return;
        }
        updateImageResource();
        if (getVisibility() != View.VISIBLE) setVisibility(View.VISIBLE);
        notifySignalsChangedCallbacks();
    }

    protected void setNetworkController(NetworkController nc) {
        mNC = nc;
    }

    protected boolean isReasonAllowed(int reason) {
        return (mRefreshReason & reason) != 0;
    }

    protected boolean isRoaming() {
        return mNC.isRoaming();
    }

    protected boolean isDataConnected() {
        return mNC.isDataConnected();
    }

    protected boolean isEmergencyOnly() {
        return mNC.isEmergencyOnly();
    }

    protected SignalStrength getSignalStrength() {
        return mNC.getMobileSignalStrength();
    }

    protected ServiceState getServiceState() {
        return mNC.getServiceState();
    }

    protected int getDataType() {
        return mNC.getDataType();
    }

    public int getDataActivity() {
        return mNC.getDataActivity();
    }

    protected boolean hasService() {
        return mNC.hasService();
    }

    protected boolean showNoSimIcon() {
        return mNC.getSimCardStatus() == IccCardConstants.State.ABSENT;
    }

    protected boolean showMobileDataIcon() {
        if (mNC.isAirplaneMode() || !hasService()
                || mNC.getDataType() == TelephonyManager.NETWORK_TYPE_UNKNOWN
                || mNC.isWifiConnected()) {
            return false;
        }
        return true;
    }

    protected boolean hasMobileDataFeature() {
        return mNC.hasMobileDataFeature();
    }

    protected Bitmap getCurrentBitmap(Drawable d, int level, int[] state) {
        if (d instanceof LevelListDrawable) {
            ((LevelListDrawable)d).setLevel(level);
            Drawable drawable = ((LevelListDrawable)d).getCurrent();
            if (drawable instanceof BitmapDrawable) {
                return ((BitmapDrawable)drawable).getBitmap();
            }
            else {
                return null;
            }
        }
        if (d instanceof StateListDrawable) {
            int index = ((StateListDrawable)d).getStateDrawableIndex(state);
            return getCurrentBitmap(((StateListDrawable)d).getStateDrawable(index), level, state);
        }
        if (d instanceof BitmapDrawable) {
            return ((BitmapDrawable)d).getBitmap();
        } else {
            return null;
        }
    }

    protected String getDataNetTypeContentDescription() {
        int dataType = getDataType();
        if ((dataType >= 0) && (dataType < mContentDescriptionDataTypeArray.length)) {
            return mContentDescriptionDataTypeArray[dataType];
        } else {
            return mContentDescriptionDataTypeArray[0];  // no network connection
        }
    }

    protected String getPhoneSignalContentDescription(int level) {
        if ((level >= 0) && (level < mContentDescriptionPhoneSignalArray.length)) {
            return mContentDescriptionPhoneSignalArray[level];
        } else {
            return mContentDescriptionPhoneSignalArray[0];  // no signal
        }
    }

    protected String getWifiSignalContentDescription(int level) {
        if ((level >= 0) && (level < mContentDescriptionWifiSignalArray.length)) {
            return mContentDescriptionWifiSignalArray[level];
        } else {
            return mContentDescriptionWifiSignalArray[0];  // no wifi connection
        }
    }

    protected boolean isMobileDataIn() {
        if (!showMobileDataIcon()) {
            return false;
        }
        int dataActivity = getDataActivity();
        boolean dataConnected = isDataConnected();
        return dataConnected && (dataActivity == TelephonyManager.DATA_ACTIVITY_INOUT
                               ||dataActivity == TelephonyManager.DATA_ACTIVITY_IN);
    }

    protected boolean isMobileDataOut() {
        if (!showMobileDataIcon()) {
            return false;
        }
        int dataActivity = getDataActivity();
        boolean dataConnected = isDataConnected();
        return dataConnected && (dataActivity == TelephonyManager.DATA_ACTIVITY_INOUT
                               ||dataActivity == TelephonyManager.DATA_ACTIVITY_OUT);
    }

    protected Bitmap getCurrentSignalStrengthBitmap() {
        return mPhoneSignalBitmap;
    }

    protected Bitmap getCurrentDataTypeBitmap() {
        return mDataTypeBitmap;
    }

    protected String getCurrentPhoneSignalContentDescription() {
        return mContentDescriptionPhoneSignal;
    }

    protected void notifySignalsChangedCallbacks() {
    }
}
