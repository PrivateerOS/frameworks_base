/*
 * Copyright (C) 2021 The Android Open Source Project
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

package android.net.util;

import static android.provider.Settings.Global.NETWORK_METERED_MULTIPATH_PREFERENCE;

import android.content.BroadcastReceiver;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Handler;
import android.os.UserHandle;
import android.provider.Settings;
import android.telephony.PhoneStateListener;
import android.telephony.SubscriptionManager;
import android.telephony.TelephonyManager;

import com.android.internal.R;
import com.android.internal.annotations.VisibleForTesting;

/**
 * A class to update metered multipath preference.
 * @hide
 */
public class MeteredMultipathPreferenceUpdater {
    private static final String TAG = MeteredMultipathPreferenceUpdater.class.getSimpleName();

    private final Context mContext;
    private final Handler mHandler;
    private final BroadcastReceiver mBroadcastReceiver;
    private final ContentResolver mResolver;
    private volatile int mMeteredMultipathPreference;
    private int mActiveSubId = SubscriptionManager.INVALID_SUBSCRIPTION_ID;

    public MeteredMultipathPreferenceUpdater(Context context, Handler handler) {
        mContext = context;
        mHandler = handler;
        mResolver = mContext.getContentResolver();
        mBroadcastReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                updateMeteredMultipathPreference();
            }
        };
        context.getSystemService(TelephonyManager.class).listen(
                new PhoneStateListener(handler.getLooper()) {
                @Override
                public void onActiveDataSubscriptionIdChanged(int subId) {
                    mActiveSubId = subId;
                    updateMeteredMultipathPreference();
                }
            }, PhoneStateListener.LISTEN_ACTIVE_DATA_SUBSCRIPTION_ID_CHANGE);
        updateMeteredMultipathPreference();
    }

    /**
     * Start listening intent event for config changed.
     */
    public void start() {
        final IntentFilter intentFilter = new IntentFilter();
        intentFilter.addAction(Intent.ACTION_CONFIGURATION_CHANGED);
        mContext.registerReceiverAsUser(
                mBroadcastReceiver, UserHandle.ALL, intentFilter, null, mHandler);
    }

    /**
     * Stop listening intent event.
     */
    public void stop() {
        mContext.unregisterReceiver(mBroadcastReceiver);
    }

    /**
     * Post reevaluateInternal to handler thread.
     */
    @VisibleForTesting
    public void reevaluate() {
        mHandler.post(this::reevaluateInternal);
    }

    /**
     * Reevaluate the settings.
     */
    private void reevaluateInternal() {
        updateMeteredMultipathPreference();
    }

    /**
     * The default (device and carrier-dependent) value for metered multipath preference.
     */
    public int configMeteredMultipathPreference() {
        return mContext.getResources().getInteger(
                R.integer.config_networkMeteredMultipathPreference);
    }

    /**
     * Update metered multipath preference from settings.
     */
    public void updateMeteredMultipathPreference() {
        String setting = Settings.Global.getString(mResolver, NETWORK_METERED_MULTIPATH_PREFERENCE);
        try {
            mMeteredMultipathPreference = Integer.parseInt(setting);
        } catch (NumberFormatException e) {
            mMeteredMultipathPreference = configMeteredMultipathPreference();
        }
    }

    public int getMeteredMultipathPreference() {
        return mMeteredMultipathPreference;
    }
}
