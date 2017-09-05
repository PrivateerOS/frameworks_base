/*
 * Copyright (C) 2017 The Android Open Source Project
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

package android.net.metrics;

import android.os.SystemClock;

/**
 * An event logged per interface and that aggregates WakeupEvents for that interface.
 * {@hide}
 */
public class WakeupStats {
    public final long creationTimeMs = SystemClock.elapsedRealtime();
    public final String iface;

    public long totalWakeups = 0;
    public long applicationWakeups = 0;
    public long frameworksWakeups = 0;
    public long anonymousWakeups = 0;
    public long durationSec = 0;

    public WakeupStats(String iface) {
        this.iface = iface;
    }

    /** Update durationSec with current time. */
    public void updateDuration() {
        durationSec = (SystemClock.elapsedRealtime() - creationTimeMs) / 1000;
    }

    /** Update wakeup counters for the given WakeupEvent. */
    public void countEvent(WakeupEvent ev) {
        totalWakeups++;
        switch (ev.uid) {
            case 1000:
                frameworksWakeups++;
                break;
            case -1:
                anonymousWakeups++;
                break;
            default:
                applicationWakeups++;
                break;
        }
    }

    @Override
    public String toString() {
        updateDuration();
        return String.format(
                "WakeupStats(%s, total: %d, frameworks: %d, apps: %d, anonymous: %d, %ds)",
                iface, totalWakeups, frameworksWakeups, applicationWakeups, anonymousWakeups,
                durationSec);
    }
}
