/*
 * Copyright (C) 2025 The Android Open Source Project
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

package com.android.server.locksettings;

import java.nio.ByteBuffer;

/**
 * Failure counter used by the software rate-limiter.
 * <p>
 * Each LSKF-based synthetic password protector has its own failure counter and is rate-limited
 * separately.  The failure counter is serialized and stored on-disk alongside the rest of the
 * synthetic protector files so that rebooting the device does not reset the counter.
 * <p>
 * For a new protector, the failure counter is initially zero.  That is handled by just returning a
 * zeroed counter when the counter file does not exist.  Of course, attackers who can delete the
 * counter file can reset the counter, but that is out of scope of the threat model of the software
 * rate-limiter.  The hardware rate-limiter provides a higher security level.
 */
class FailureCounter {

    /** The number of (unique) wrong guesses so far */
    public int numFailures;

    /** The time in UNIX milliseconds of the last (unique) wrong guess */
    public long timeOfLastFailureInMillis;

    private static final int SIZE = Integer.BYTES + Long.BYTES;

    static FailureCounter fromBytes(byte[] bytes) {
        FailureCounter counter = new FailureCounter();
        if (bytes != null && bytes.length >= SIZE) {
            ByteBuffer buffer = ByteBuffer.allocate(SIZE);
            buffer.put(bytes, 0, SIZE);
            buffer.flip();
            counter.numFailures = buffer.getInt();
            counter.timeOfLastFailureInMillis = buffer.getLong();
        }
        return counter;
    }

    byte[] toBytes() {
        ByteBuffer buffer = ByteBuffer.allocate(SIZE);
        buffer.putInt(this.numFailures);
        buffer.putLong(this.timeOfLastFailureInMillis);
        return buffer.array();
    }
}
