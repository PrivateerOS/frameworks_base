/*
 * Copyright (C) 2018 The Android Open Source Project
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

import android.annotation.NonNull;
import android.annotation.Nullable;
import android.content.Context;
import android.provider.Settings;

/** @hide */
public class NetworkMonitorUtils {
    private static final String DEFAULT_HTTPS_URL = "https://www.google.com/generate_204";
    private static final String DEFAULT_HTTP_URL =
            "http://connectivitycheck.gstatic.com/generate_204";

    private static String getSetting(@NonNull Context context, @NonNull String symbol,
            @Nullable String defaultValue) {
        final String value = Settings.Global.getString(context.getContentResolver(), symbol);
        return value != null ? value : defaultValue;
    }

    /**
     * Get the main captive portal probe HTTP URL from global settings,
     * or the default URL if not configured.
     */
    public static String getCaptivePortalServerHttpUrl(@NonNull Context context) {
        return getSetting(context, Settings.Global.CAPTIVE_PORTAL_HTTP_URL, DEFAULT_HTTP_URL);
    }

    /**
     * Get the main captive portal probe HTTPS URL from global settings,
     * or the default URL if not configured.
     */
    public static String getCaptivePortalServerHttpsUrl(@NonNull Context context) {
        return getSetting(context, Settings.Global.CAPTIVE_PORTAL_HTTPS_URL, DEFAULT_HTTPS_URL);
    }

    /**
     * Determine whether a network requires validation from NetworkMonitor.
     * @param dfltNetCap Capabilities of the default network request
     * @param nc Capabilities of the network to test
     */
    public static boolean isValidationRequired(
            @NonNull NetworkCapabilities dfltNetCap, @NonNull NetworkCapabilities nc) {
        // TODO: Consider requiring validation for DUN networks.
        return dfltNetCap.satisfiedByNetworkCapabilities(nc);
    }
}
