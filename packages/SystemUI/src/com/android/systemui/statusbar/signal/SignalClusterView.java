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

import com.android.systemui.settings.CurrentUserTracker;
import com.android.systemui.statusbar.signal.AbstractRefreshableImageView;
import com.android.systemui.statusbar.policy.NetworkController;
import com.android.systemui.statusbar.policy.NetworkController.RefreshCallback;

import com.android.systemui.R;
import android.content.Context;
import android.content.res.Resources;
import android.database.ContentObserver;
import android.os.Handler;
import android.provider.Settings;
import android.util.AttributeSet;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewStub;
import android.view.accessibility.AccessibilityEvent;
import android.widget.ImageView;
import android.widget.LinearLayout;

// Intimately tied to the design of res/layout/signal_cluster_view.xml
public class SignalClusterView extends LinearLayout implements NetworkController.RefreshCallback {

    static final boolean DEBUG = true;
    static final String TAG = "SignalClusterView";

    private final ContentObserver mContentObserver;
    private static final String EXCLUDED_SYSTEM_ICONS = "excluded_system_bar_icons";
    private CurrentUserTracker mUserTracker;
    private int mReason = NetworkController.REASON_ALL;

    public SignalClusterView(Context context) {
        this(context, null);
    }

    public SignalClusterView(Context context, AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public SignalClusterView(Context context, AttributeSet attrs, int defStyle) {
        super(context, attrs, defStyle);
        //mLayoutDirection = getResources().getConfiguration().getLayoutDirection();

        mContentObserver = new ContentObserver(new Handler()) {
            @Override
            public void onChange(boolean selfChange) {
                updateSignalClusterExclusionSettings();
                apply();
            }
        };
        mUserTracker = new CurrentUserTracker(mContext) {
            public void onUserSwitched(int newUserId) {
                mContext.getContentResolver().unregisterContentObserver(mContentObserver);
                mContentObserver.onChange(false);
                mContext.getContentResolver().registerContentObserver(
                        Settings.Secure.getUriFor(EXCLUDED_SYSTEM_ICONS), true, mContentObserver,
                        newUserId);
            }
        };
    }

    private void updateSignalClusterExclusionSettings() {
        String settingsFromDB = Settings.Secure.getStringForUser(getContext().getContentResolver(),
                EXCLUDED_SYSTEM_ICONS, mUserTracker.getCurrentUserId());

        if (settingsFromDB == null) {
            return;
        }
        // Needed to manage system icons since these system icon circumvents
        // StatusBarManagerService.
        //mExcludeWifiGroup = settingsFromDB.contains("wifi");
    }

    public void setNetworkController(NetworkController nc) {
        if (DEBUG) Log.d(TAG, "NetworkController=" + nc);
        setNetworkControllers(this, nc);
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        apply();
    }

    @Override
    protected void onDetachedFromWindow() {
        getContext().getContentResolver().unregisterContentObserver(mContentObserver);
        super.onDetachedFromWindow();
    }

    @Override
    public void onRtlPropertiesChanged(int layoutDirection) {
        super.onRtlPropertiesChanged(layoutDirection);

        //mLayoutDirection = layoutDirection;
        apply();
    }

    private void refreshAllChilds(ViewGroup viewGroup, int reason) {
        if (DEBUG) Log.d(TAG, "getChildCount() =" + viewGroup.getChildCount());
        for (int i = 0; i < viewGroup.getChildCount(); i++) {
            View view = viewGroup.getChildAt(i);
            if (view instanceof AbstractRefreshableImageView) {
                Log.d(TAG, "refreshAllChilds=" + i);
                ((AbstractRefreshableImageView)view).onRefresh(reason);
            } else if (view instanceof ViewGroup) {
                refreshAllChilds((ViewGroup)view, reason);
            }
        }
    }

    private void setNetworkControllers(ViewGroup viewGroup, NetworkController nc) {
        for (int i = 0; i < viewGroup.getChildCount(); i++) {
            View view = viewGroup.getChildAt(i);
            if (view instanceof AbstractRefreshableImageView) {
                ((AbstractRefreshableImageView)view).setNetworkController(nc);
            } else if (view instanceof ViewGroup) {
                setNetworkControllers((ViewGroup)view, nc);
            }
        }
    }

    private void apply() {
        refreshAllChilds(this, mReason);
    }

    @Override
    public void onRefresh(int reason) {
        mReason = reason;
        refreshAllChilds(this, reason);
    }
}
