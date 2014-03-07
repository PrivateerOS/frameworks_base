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
import android.telephony.ServiceState;
import android.telephony.SignalStrength;
import android.telephony.TelephonyManager;
import android.util.AttributeSet;
import android.util.Log;
import android.widget.ImageView;

import com.android.systemui.R;
import com.android.systemui.statusbar.policy.NetworkController;
import com.android.systemui.statusbar.policy.NetworkController.NetworkSignalChangedCallback;

public class SignalImageView extends AbstractRefreshableImageView {
    private static final String TAG = "SignalImageView";

    private static final int[] STATE_NULL = {};

    private static final int[] STATE_GSM = {
        R.attr.level_gsm
    };

    private static final int[] STATE_CDMA = {
        R.attr.level_cdma
    };

    private static final int[] STATE_LTE = {
        R.attr.level_lte
    };

    private static final int LEVEL_INVALID = -1;
    private static final int LEVEL_NONE = 0;
    private int mLevel = LEVEL_INVALID;
    private int[] mState = STATE_NULL;
    private SignalStrength mSignalStrength = null;

    private int[][] mCdmaThresholds;
    private int[][] mEvdoThresholds;
    private int[][] mLteThresholds;
    private int[] mGsmThresholds;

    public SignalImageView(Context context) {
        super(context);
    }

    public SignalImageView(Context context, AttributeSet attrs) {
        super(context, attrs);
        loadConfiguration();
    }

    @Override
    protected void loadConfiguration() {
        super.loadConfiguration();
        setImageDrawable(mContext.getResources().getDrawable(
                R.drawable.sys_signal_strengh_selector));
        mCdmaThresholds = new int[][] {
                mContext.getResources().getIntArray(R.array.config_cdmaDbmThresholds),
                mContext.getResources().getIntArray(R.array.config_cdmaEcioThresholds)
        };
        mEvdoThresholds = new int[][] {
                mContext.getResources().getIntArray(R.array.config_evdoDbmThresholds),
                mContext.getResources().getIntArray(R.array.config_evdoSnrThresholds)
        };
        mLteThresholds = new int[][] {
                mContext.getResources().getIntArray(R.array.config_lteRsrpThresholds),
                mContext.getResources().getIntArray(R.array.config_lteRssnrThresholds),
                mContext.getResources().getIntArray(R.array.config_lteRssiThresholds)
        };
        mGsmThresholds = mContext.getResources().getIntArray(R.array.config_gsmAsuThresholds);
    }

    @Override
    protected void initRefreshReasonList() {
        mRefreshReason = NetworkController.REASON_MOBILE_SIGNAL_CHANGED
                | NetworkController.REASON_SERVICE_STATE_CHANGED
                | NetworkController.REASON_CONFIGURATION_CHANGED;
    }

    @Override
    protected void updateImageResource() {
        int[] newSignalStrengthState;
        int newSignalStrengthLevel;
        ServiceState serviceState = getServiceState();
        mSignalStrength = getSignalStrength();
        if (mSignalStrength != null && hasService()) {
            if (mSignalStrength.isGsm()) {
                int dataType = getDataType(); // CS or PS data type
                if (dataType == TelephonyManager.NETWORK_TYPE_LTE) {
                    newSignalStrengthLevel = getLteLevel();
                    newSignalStrengthState = STATE_LTE;
                } else {
                    newSignalStrengthLevel = getGsmLevel();
                    newSignalStrengthState = STATE_GSM;
                }
            } else {
                newSignalStrengthLevel = handleCdmaLevel();
                newSignalStrengthState = STATE_CDMA;
            }
        } else {
            newSignalStrengthState = STATE_NULL;
            newSignalStrengthLevel = LEVEL_INVALID;
            Log.d(TAG, "Signal Strength is NULL");
        }

        if (mState != newSignalStrengthState || mLevel != newSignalStrengthLevel) {
            mState = newSignalStrengthState;
            setImageState(mState, true);
            mLevel = newSignalStrengthLevel;
            setImageLevel(mLevel);
        }
    }

    private int getGsmLevel() {
        // ASU ranges from 0 to 31 - TS 27.007 Sec 8.5
        // asu = 0 (-113dB or less) is very weak
        // signal, its better to show 0 bars to the user in such cases.
        // asu = 99 is a special case, where the signal strength is unknown.
        int asu = mSignalStrength.getGsmSignalStrength();
        if (asu <= 2 || asu == 99) {
            return LEVEL_NONE;
        } else {
            return getLevel(asu, mGsmThresholds);
        }
    }

    private int handleCdmaLevel() {
        int level = LEVEL_NONE;
        int evdoLevel = getEvdoLevel();
        int cdmaLevel = getCdmaLevel();
        if (evdoLevel == LEVEL_NONE) {
            /* We don't know evdo, use cdma */
            level = cdmaLevel;
        } else if (cdmaLevel == LEVEL_NONE) {
            /* We don't know cdma, use evdo */
            level = evdoLevel;
        } else {
            /* We know both, use the lowest level */
            level = cdmaLevel < evdoLevel ? cdmaLevel : evdoLevel;
        }
        Log.d(TAG, "CDMA Level :" + level);
        return level;
    }

    private int getLteLevel() {
        int level = LEVEL_INVALID;
        final int rsrp = mSignalStrength.getLteRsrp();
        final int rssnr = mSignalStrength.getLteRssnr();
        int lteRsrpLevel = (rsrp == SignalStrength.INVALID) ?
                           LEVEL_INVALID : getLevel(rsrp, mLteThresholds[0]);
        int lteRssnrLevel = (rssnr == SignalStrength.INVALID) ?
                           LEVEL_INVALID : getLevel(rssnr, mLteThresholds[1]);
        if (lteRsrpLevel != LEVEL_INVALID && lteRssnrLevel != LEVEL_INVALID) {
            level = lteRsrpLevel < lteRssnrLevel ? lteRsrpLevel : lteRssnrLevel;
        } else if (lteRsrpLevel != LEVEL_INVALID) {
            level = lteRsrpLevel;
        } else if (lteRssnrLevel != LEVEL_INVALID) {
            level = lteRssnrLevel;
        } else {
            int rssi = mSignalStrength.getLteSignalStrength();
            /* Valid values are (0-63, 99) as defined in TS 36.331 */
            level = rssi > 63 ? LEVEL_NONE : getLevel(rssi, mLteThresholds[2]);
        }
        Log.d(TAG, "LTE Level :" + level);
        return level;
    }

    private int getLevel(int value, int[] arrayLevel) {
        int numLevel = arrayLevel.length;
        for (int i = 0; i < numLevel; i++) {
            if (value >= arrayLevel[i]) {
                return numLevel - i;
            }
        }
        return LEVEL_NONE;
    }

    private int getCdmaLevel() {
        int dbmLevel = getLevel(mSignalStrength.getCdmaDbm(), mCdmaThresholds[0]);
        int ecioLevel = getLevel(mSignalStrength.getCdmaEcio(), mCdmaThresholds[1]);
        return (dbmLevel < ecioLevel) ? dbmLevel : ecioLevel;
    }

    private int getEvdoLevel() {
        int evdoDbmLevel = getLevel(mSignalStrength.getEvdoDbm(), mEvdoThresholds[0]);
        int evdoSnrLevel = getLevel(mSignalStrength.getEvdoSnr(), mEvdoThresholds[1]);
        return (evdoDbmLevel < evdoSnrLevel) ? evdoDbmLevel : evdoSnrLevel;
    }

    @Override
    protected void notifySignalsChangedCallbacks() {
        for (NetworkSignalChangedCallback cb : mNC.mSignalsChangedCallbacks) {
            mPhoneSignalBitmap = getCurrentBitmap(getDrawable(), mLevel, mState);
            mContentDescriptionPhoneSignal = getPhoneSignalContentDescription(mLevel);
            boolean enabled = isEmergencyOnly() ? false : hasMobileDataFeature();
            String networkName =  isEmergencyOnly() ? null : mNC.getNetworkName();
            cb.onMobileDataSignalChanged(enabled, mPhoneSignalBitmap,
                    mContentDescriptionPhoneSignal,
                    getCurrentDataTypeBitmap(), isMobileDataIn(), isMobileDataOut(),
                    getDataNetTypeContentDescription(), networkName);
        }
    }

    @Override
    protected boolean isVisible() {
        return true;
    }
}
