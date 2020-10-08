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

package android.uwb;

import android.annotation.IntDef;
import android.os.PersistableBundle;

import java.io.IOException;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.util.concurrent.Executor;

/**
 * This class provides a way to control an active UWB ranging session.
 * <p>It also defines the required {@link RangingSession.Callback} that must be implemented
 * in order to be notified of UWB ranging results and status events related to the
 * {@link RangingSession}.
 *
 * <p>To get an instance of {@link RangingSession}, first use
 * {@link UwbManager#openRangingSession(RangingParams, Executor, Callback)} to request to open a
 * session. Once the session is opened, a {@link RangingSession} object is provided through
 * {@link RangingSession.Callback#onOpenSuccess(RangingSession, PersistableBundle)}.
 *
 * @hide
 */
public class RangingSession implements AutoCloseable {
    /**
     * Interface for receiving {@link RangingSession} events
     */
    public interface Callback {
        /**
         * Invoked when {@link UwbManager#openRangingSession(RangingParams, Executor, Callback)}
         * is successful
         *
         * @param session the {@link RangingSession} that caused this function to be invoked
         * @param sessionInfo session specific parameters from lower layers
         */
        void onOpenSuccess(RangingSession session, PersistableBundle sessionInfo);

        @Retention(RetentionPolicy.SOURCE)
        @IntDef(value = {
                CLOSE_REASON_UNKNOWN,
                CLOSE_REASON_LOCAL_CLOSE_API,
                CLOSE_REASON_LOCAL_BAD_PARAMETERS,
                CLOSE_REASON_LOCAL_GENERIC_ERROR,
                CLOSE_REASON_LOCAL_MAX_SESSIONS_REACHED,
                CLOSE_REASON_LOCAL_SYSTEM_POLICY,
                CLOSE_REASON_REMOTE_GENERIC_ERROR,
                CLOSE_REASON_REMOTE_REQUEST})
        @interface CloseReason {}

        /**
         * Indicates that the session was closed or failed to open due to unknown reason
         */
        int CLOSE_REASON_UNKNOWN = 0;

        /**
         * Indicates that the session was closed or failed to open because
         * {@link AutoCloseable#close()} or {@link RangingSession#close()} was called
         */
        int CLOSE_REASON_LOCAL_CLOSE_API = 1;

        /**
         * Indicates that the session failed to open due to erroneous parameters passed
         * in {@link UwbManager#openRangingSession(RangingParams, Executor, Callback)}
         */
        int CLOSE_REASON_LOCAL_BAD_PARAMETERS = 2;

        /**
         * Indicates that the session was closed due to some local error on this device
         * besides the error code already listed
         */
        int CLOSE_REASON_LOCAL_GENERIC_ERROR = 3;

        /**
         * Indicates that the session failed to open because the number of currently
         * open sessions is equal to {@link UwbManager#getMaxSimultaneousSessions()}.
         * Therefore, a new session cannot be opened.
         */
        int CLOSE_REASON_LOCAL_MAX_SESSIONS_REACHED = 4;

        /**
         * Indicates that the session is closed or failed to open due to local system
         * policy, such as privacy policy, power management policy, permissions, and
         * more.
         */
        int CLOSE_REASON_LOCAL_SYSTEM_POLICY = 5;

        /**
         * Indicates that the session was closed or failed to open due to some errors
         * with the remote device besides error codes already listed.
         */
        int CLOSE_REASON_REMOTE_GENERIC_ERROR = 6;

        /**
         * Indicates that the session was closed or failed to open due to an explicit
         * request from the remote device.
         */
        int CLOSE_REASON_REMOTE_REQUEST = 7;

        /**
         * Invoked when session is either closed spontaneously, or per user request
         * via {@link RangingSession#close()} or {@link AutoCloseable#close()}, or when session
         * failed to open.
         *
         * @param reason reason for the session closure
         */
        void onClosed(@CloseReason int reason);

        /**
         * Will be called once per ranging interval even when failed to measure
         *
         * @param rangingReport ranging report for this interval's measurements
         */
        void onReportReceived(RangingReport rangingReport);
    }

    /**
     * Close this ranging session
     * <p>If this session is currently open, it will close and stop the session.
     * <p>If the session is in the process of being opened, it will stop the session from being
     * opened.
     *
     * {@link Callback#onClosed(int)} will be invoked using the same callback
     * object given to {@link UwbManager#openRangingSession(RangingParams, Executor, Callback)}
     *
     * @throw IOException if the session is already closed
     */
    @Override
    public void close() throws IOException {
        throw new UnsupportedOperationException();
    }
}
