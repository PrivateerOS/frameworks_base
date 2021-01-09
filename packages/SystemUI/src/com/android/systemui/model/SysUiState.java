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

package com.android.systemui.model;

import static android.view.Display.DEFAULT_DISPLAY;

import android.annotation.NonNull;
import android.util.Log;

import com.android.systemui.Dumpable;
import com.android.systemui.shared.system.QuickStepContract;

import java.io.FileDescriptor;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.inject.Singleton;

/**
 * Contains sysUi state flags and notifies registered
 * listeners whenever changes happen.
 */
@Singleton
public class SysUiState implements Dumpable {

    private static final String TAG = SysUiState.class.getSimpleName();
    public static final boolean DEBUG = false;

    private @QuickStepContract.SystemUiStateFlags int mFlags;
    private final List<SysUiStateCallback> mCallbacks = new ArrayList<>();

    private final Map<Integer /*displayId*/, SysUiFlags> mSysUiFlagPerDisplay = new HashMap<>();
    private int mDisplayId = 0;

    /**
     * Add listener to be notified of changes made to SysUI state.
     * The callback will also be called as part of this function.
     */
    public void addCallback(@NonNull SysUiStateCallback callback) {
        mCallbacks.add(callback);
        Set<Integer> keys = mSysUiFlagPerDisplay.keySet();
        for (int displayId : keys) {
            SysUiFlags sysUiFlags =  mSysUiFlagPerDisplay.get(displayId);
            if (sysUiFlags != null) {
                callback.onSystemUiStateChanged(displayId, sysUiFlags.getCurrentFlags());
            }
        }
    }

    /** Callback will no longer receive events on state change */
    public void removeCallback(@NonNull SysUiStateCallback callback) {
        mCallbacks.remove(callback);
    }

    public int getFlags(int displayId) {
        SysUiFlags sysUiFlags = mSysUiFlagPerDisplay.get(displayId);
        if (sysUiFlags == null) {
            return 0;
        }
        return sysUiFlags.getCurrentFlags();
    }

    public SysUiState setFlag(int displayId, int flag, boolean enabled) {
        SysUiFlags sysUiFlags = mSysUiFlagPerDisplay.get(displayId);
        if (sysUiFlags == null) {
            sysUiFlags = new SysUiFlags(displayId);
            mSysUiFlagPerDisplay.put(displayId, sysUiFlags);
        }

        sysUiFlags.setFlag(flag, enabled);

        return this;
    }

    /** Call to save all the flags updated from {@link #setFlag(int, boolean)}. */
    public void commitUpdate(int displayId) {
        mSysUiFlagPerDisplay.get(displayId).commitUpdate();
    }

    /** Notify all those who are registered that the state has changed. */
    private void notifyAndSetSystemUiStateChanged(int displayId, int newFlags, int oldFlags) {//CAPP_SYSTEMUI_PORTING_DEV_CHECK_NEEDED
        if (DEBUG) {
            Log.d(TAG, "SysUiState changed: old=" + oldFlags + " new=" + newFlags);
        }
        mDisplayId = displayId;
        mCallbacks.forEach(callback -> callback.onSystemUiStateChanged(displayId, newFlags));
    }

    @Override
    public void dump(FileDescriptor fd, PrintWriter pw, String[] args) {
        SysUiFlags sysUiFlags = mSysUiFlagPerDisplay.get(mDisplayId);
        int flags = sysUiFlags == null ? 0 : sysUiFlags.getCurrentFlags();
        pw.println("SysUiState state:");
        pw.print("  mSysUiStateFlags="); pw.println(flags);
        pw.println("    " + QuickStepContract.getSystemUiStateString(flags));
        pw.print("    backGestureDisabled=");
        pw.println(QuickStepContract.isBackGestureDisabled(flags));
        pw.print("    assistantGestureDisabled=");
        pw.println(QuickStepContract.isAssistantGestureDisabled(flags));
    }

    /** Callback to be notified whenever system UI state flags are changed. */
    public interface SysUiStateCallback{
        /** To be called when any SysUiStateFlag gets updated */
        void onSystemUiStateChanged(int displayId, @QuickStepContract.SystemUiStateFlags int sysUiFlags);
    }

    private class SysUiFlags {
        int displayId;
        int flagsToSet;
        int flagsToClear;
        @QuickStepContract.SystemUiStateFlags int flags;

        public SysUiFlags(int displayId) {
            this.displayId = displayId;
        }

        public void setFlag(int flags, boolean enabled) {
            Log.d(TAG, "setFlag#" + displayId + " flags=" + flags + " enabled=" + enabled);

            if (enabled) {
                flagsToSet |= flags;
            } else {
                flagsToClear |= flags;
            }
        }

        public void commitUpdate() {
            Log.d(TAG, "commitUpdate#" + displayId);

            updateFlags();
            flagsToSet = 0;
            flagsToClear = 0;
        }

        public void updateFlags() {
            int newState = flags;
            newState |= flagsToSet;
            newState &= ~flagsToClear;

            if (newState != flags) {
                Log.d(TAG, "updateFlags#" + displayId + " updated: old=" + flags + " new=" + newState);

                notifyAndSetSystemUiStateChanged(displayId, newState, flags);

                flags = newState;
            }
        }

        public int getCurrentFlags() {
            return flags;
        }
    }
}


