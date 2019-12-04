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

package android.net;

import android.annotation.IntDef;
import android.annotation.NonNull;
import android.os.Bundle;

import java.util.concurrent.Executor;

/**
 * Class that provides network connectivity diagnostics information. Some diagnostics information
 * may be permissions-restricted.
 *
 * <p>The primary responsibilities of this class are to:
 *
 * <ul>
 *   <li>Perform traceroute diagnostics to given IP addresses
 *   <li>Allow permissioned applications to register and unregister callbacks for network event
 *       notifications
 *   <li>Invoke callbacks for network event notifications, including:
 *       <ul>
 *         <li>Network validations
 *         <li>Data stalls
 *         <li>Connectivity reports from applications
 *       </ul>
 * </ul>
 */
public class ConnectivityDiagnosticsManager {
    public static final int DNS_EVENTS = 1;
    public static final int TCP_METRICS = 2;

    @IntDef({DNS_EVENTS, TCP_METRICS})
    public @interface DetectionMethod {}

    /** Class that includes connectivity information for a network Connectivity Report. */
    public static class ConnectivityReport {
        public final long reportTimestampMillis;
        public final LinkProperties linkProperties;
        public final NetworkCapabilities networkCapabilities;
        public final Bundle additionalInfo;

        /**
         * @param reportTimestampMillis The System timestamp for when this report was generated
         * @param linkProperties The {@link LinkProperties} for the network
         * @param networkCapabilities The {@link NetworkCapabilities} for the network
         * @param additionalInfo A {@link Bundle} containing additional information for the report
         */
        public ConnectivityReport(
                long reportTimestampMillis,
                @NonNull LinkProperties linkProperties,
                @NonNull NetworkCapabilities networkCapabilities,
                @NonNull Bundle additionalInfo) {
            this.reportTimestampMillis = reportTimestampMillis;
            this.linkProperties = linkProperties;
            this.networkCapabilities = networkCapabilities;
            this.additionalInfo = additionalInfo;
        }
    }

    /**
     * Abstract base class for Connectivity Diagnostics callbacks. Used for notifications about
     * network connectivity events. Must be extended by applications wanting notifications.
     */
    public abstract static class ConnectivityDiagnosticsCallback {
        /**
         * Called when the platform performs data connectivity checks. This will also be invoked
         * upon registration with the latest report.
         *
         * @param network The {@link Network} for which the ConnectivityReport was generated
         * @param report The {@link ConnectivityReport} containing information for the specified
         *     network
         */
        void onConnectivityReport(Network network, ConnectivityReport report) {}

        /**
         * Called when the platform detects a data stall.
         *
         * @param network The {@link Network} for which the data stall is being reported
         * @param timestampMillis The System timestamp in milliseconds when the data stall was
         *     detected
         * @param detectionMethod The {@link DetectionMethod} used to identify the data stall
         * @param stallDetail A {@link Bundle} containing additional information on the data stall
         */
        void onDataStalled(
                Network network,
                long timestampMillis,
                @DetectionMethod int detectionMethod,
                Bundle stallDetail) {}

        /**
         * Called when any app reports connectivity to the System.
         *
         * @param network The {@link Network} for which connectivity has been reported
         * @param hasConnectivity The connectivity reported to the System
         */
        void onNetworkConnectivityReported(Network network, boolean hasConnectivity) {}
    }

    /**
     * Registers a ConnectivityDiagnosticsCallback with the System.
     *
     * <p>In order to register or receive callbacks, the caller must either:
     *
     * <ul>
     *   <li>have carrier privileges (on any active subscription), or
     *   <li>be the currently-running (active) VPN, or
     *   <li>have the NETWORK_STACK permission
     * </ul>
     *
     * <p>Each register() call must use a unique ConnectivityDiagnosticsCallback instance.
     *
     * @throws IllegalArgumentException if the same callback instance is registered with multiple
     *     NetworkRequests
     * @throws SecurityException if the caller does not have appropriate permissions.
     */
    public void registerConnectivityDiagnosticsCallback(
            @NonNull NetworkRequest request,
            @NonNull ConnectivityDiagnosticsCallback callback,
            @NonNull Executor e) {
        // TODO(b/143187964): implement ConnectivityDiagnostics functionality
        throw new UnsupportedOperationException("registerCallback() not supported yet");
    }

    /**
     * Unregisters a ConnectivityDiagnosticsCallback with the System.
     *
     * <p>If the given callback is not currently with the System, this operation will be a no-op.
     *
     * @param callback The {ConnectivityDiagnosticsCallback} to be unregistered from the System.
     */
    public void unregisterConnectivityDiagnosticsCallback(
            @NonNull ConnectivityDiagnosticsCallback callback) {
        // TODO(b/143187964): implement ConnectivityDiagnostics functionality
        throw new UnsupportedOperationException("registerCallback() not supported yet");
    }
}
