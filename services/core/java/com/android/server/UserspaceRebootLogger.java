/*
 * Copyright (C) 2020 The Android Open Source Project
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

package com.android.server;

import android.annotation.NonNull;
import android.os.SystemClock;
import android.os.SystemProperties;
import android.util.StatsLog;

import com.android.internal.annotations.VisibleForTesting;
import com.android.os.AtomsProto.UserspaceRebootReported;
import com.android.os.AtomsProto.UserspaceRebootReported.Outcome;
import com.android.os.AtomsProto.UserspaceRebootReported.UserEncryptionState;

import java.util.concurrent.Executor;

/**
 * Utility class to help abstract logging of {@link UserspaceRebootReported} atom.
 */
public final class UserspaceRebootLogger {

    private static final String USERSPACE_REBOOT_SHOULD_LOG_PROPERTY = "persist.userspace_reboot.should_log";
    private static final String USERSPACE_REBOOT_LAST_STARTED_PROPERTY = "sys.userspace_reboot.last_started";
    private static final String USERSPACE_REBOOT_LAST_FINISHED_PROPERTY = "sys.userspace_reboot.last_finished";
    private static final String BOOT_REASON_PROPERTY = "sys.boot.reason";

    private final boolean mShouldLog;
    private final long mUserspaceRebootLastStarted;
    private final long mUserspaceRebootLastFinished;
    private final String mBootReason;

    @VisibleForTesting
    UserspaceRebootLogger(boolean shouldLog, long userspaceRebootLastStarted,
            long userspaceRebootLastFinished, @NonNull String bootReason) {
        mShouldLog = shouldLog;
        mUserspaceRebootLastStarted = userspaceRebootLastStarted;
        mUserspaceRebootLastFinished = userspaceRebootLastFinished;
        mBootReason = bootReason;
    }

    public static UserspaceRebootLogger create() {
        return new UserspaceRebootLogger(
                SystemProperties.getBoolean(USERSPACE_REBOOT_SHOULD_LOG_PROPERTY, false),
                SystemProperties.getLong(USERSPACE_REBOOT_LAST_STARTED_PROPERTY, -1),
                SystemProperties.getLong(USERSPACE_REBOOT_LAST_FINISHED_PROPERTY, -1),
                SystemProperties.get(BOOT_REASON_PROPERTY, ""));
    }

    public static void noteUserspaceRebootWasRequested() {
        SystemProperties.set(USERSPACE_REBOOT_SHOULD_LOG_PROPERTY, "1");
        SystemProperties.set(USERSPACE_REBOOT_LAST_STARTED_PROPERTY,
                String.valueOf(SystemClock.elapsedRealtime()));
    }

    public static void noteUserspaceRebootFinished() {
        SystemProperties.set(USERSPACE_REBOOT_LAST_FINISHED_PROPERTY,
                String.valueOf(SystemClock.elapsedRealtime()));
    }

    public boolean shouldLogUserspaceRebootEvent() {
        return mShouldLog;
    }

    public void logEventAsync(boolean userUnlocked, Executor executor) {
        // TODO: compute all the necessary information.
        final Outcome outcome = computeOutcome();
        final long durationMillis = outcome == Outcome.SUCCESS ?
                mUserspaceRebootLastFinished - mUserspaceRebootLastStarted : 0;
        final UserEncryptionState encryptionState =
                userUnlocked ? UserEncryptionState.UNLOCKED : UserEncryptionState.LOCKED;
        executor.execute(
                () -> StatsLog.write(StatsLog.USERSPACE_REBOOT_REPORTED, outcome.getNumber(),
                        durationMillis, encryptionState.getNumber()));
    }

    private Outcome computeOutcome() {
        if (mUserspaceRebootLastStarted != -1) {
            return Outcome.SUCCESS;
        }
        final String reason = mBootReason.startsWith("reboot,") ? mBootReason.substring(
                "reboot,".length()) : mBootReason;
        // TODO: switch on possible reasons.
        return Outcome.OUTCOME_UNKNOWN;
    }
}
