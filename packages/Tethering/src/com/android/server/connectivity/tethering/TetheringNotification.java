/*
 * Copyright (C) 2019 The Android Open Source Project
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

package com.android.server.connectivity.tethering;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.res.Resources;
import android.content.res.TypedArray;
import android.os.UserHandle;

import com.android.internal.R;
import com.android.internal.messages.nano.SystemMessageProto.SystemMessage;
import com.android.internal.notification.SystemNotificationChannels;

import java.util.ArrayList;

/**
 * A class to display tethering-related notifications.
 * @hide
 */
// All callbacks of TetheringStateListener are guaranteed to be called on the same thread.
public class TetheringNotification implements TetheringStateListener {
    private final Context mContext;
    private final NotificationManager mNotificationManager;
    private static final int NOTIF_ID = SystemMessage.NOTE_TETHER_GENERAL;

    public TetheringNotification(final Context context) {
        mContext = context;
        mNotificationManager = context.getSystemService(NotificationManager.class);
    }

    private int mConnectedClients = 0;
    private ArrayList<Integer> mCurrentDownstreams = new ArrayList<>();
    private boolean mPowerSaving = false;

    @Override
    public void onClientNumChanged(final int numClients) {
        mConnectedClients = numClients;
        setupNotification();
    }

    @Override
    public void onDownstreamStarted(final int downstreamType) {
        mCurrentDownstreams.add(downstreamType);
        setupNotification();
    }

    @Override
    public void onDownstreamStopped(final int downstreamType) {
        mCurrentDownstreams.remove(Integer.valueOf(downstreamType));
        setupNotification();
    }

    @Override
    public void onPowerSavingChanged(final boolean status) {
        mPowerSaving = status;
        setupNotification();
    }

    private void setupNotification() {
        final boolean tetheringActive = mCurrentDownstreams.size() > 0;

        if (!tetheringActive) {
            mNotificationManager.cancelAsUser(null, NOTIF_ID, UserHandle.ALL);
            return;
        }

        final Resources res = mContext.getResources();
        final TypedArray iconArray = res.obtainTypedArray(R.array.tethering_notification_icons);
        final int iconIndex = Math.min(mConnectedClients, iconArray.length() - 1);
        if (iconIndex < 0) return;
        final int iconId = iconArray.getResourceId(iconIndex, 0);

        Intent intent = new Intent();
        intent.setClassName("com.android.settings", "com.android.settings.TetherSettings");
        intent.setFlags(Intent.FLAG_ACTIVITY_NO_HISTORY);
        PendingIntent pi = PendingIntent.getActivityAsUser(mContext, 0, intent, 0,
                null, UserHandle.CURRENT);

        final String[] downstreamTexts =
                res.getStringArray(R.array.tethering_downstream_combinations);
        int downstreamTextIndex = 0;
        for (int downstream : mCurrentDownstreams) {
            // Downstream is one of ConnectivityManager.TETHERING_* constants, 0 1 or 2.
            // It has to be made 1 2 and 4, and OR'd with the others.
            downstreamTextIndex |= (1 << downstream);
        }
        // Index can't be negative.
        final String downstreamText = downstreamTexts.length > downstreamTextIndex
                ? downstreamTexts[downstreamTextIndex] : "";

        final String title = 0 == mConnectedClients
                ? res.getString(R.string.tethering_notification_title_noclients)
                : res.getQuantityString(R.plurals.tethering_notification_title, mConnectedClients);
        final String text;
        if (mPowerSaving) {
            text = 0 == mConnectedClients
                    ? res.getString(R.string.tethering_notification_text_power_saving_noclients)
                    : res.getQuantityString(
                            R.plurals.tethering_notification_text_power_saving, mConnectedClients);
        } else {
            text = 0 == mConnectedClients
                    ? res.getString(R.string.tethering_notification_text_noclients)
                    : res.getQuantityString(
                            R.plurals.tethering_notification_text, mConnectedClients);
        }

        final Notification notification =
                new Notification.Builder(mContext, SystemNotificationChannels.NETWORK_STATUS)
                        .setSmallIcon(iconId)
                        .setContentTitle(String.format(title, mConnectedClients, downstreamText))
                        .setContentText(String.format(text, mConnectedClients, downstreamText))
                        .setColor(mContext.getColor(
                                com.android.internal.R.color.system_notification_accent_color))
                        .setVisibility(Notification.VISIBILITY_PUBLIC)
                        .setCategory(Notification.CATEGORY_STATUS)
                        .setContentIntent(pi)
                        .build();

        mNotificationManager.notifyAsUser(null, NOTIF_ID, notification, UserHandle.ALL);
    }
}
