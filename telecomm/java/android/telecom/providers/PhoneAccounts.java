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
 * limitations under the License
 */

package android.telecom.providers;

import android.content.ContentValues;
import android.net.Uri;
import android.os.UserHandle;
import android.telecom.PhoneAccount;
import android.telecom.PhoneAccountHandle;

/**
 * Constants for interacting with the {@link android.telecom.PhoneAccount}
 * {@link android.content.ContentProvider}.
 */
public class PhoneAccounts {
    public static final Uri CONTENT_URI = Uri.parse("content://phone-account/");

    public static final String ACCOUNT = "account";
    /**
     * The {@link PhoneAccountHandle} for a {@link PhoneAccount}.  Represented as a flattened
     * {@link String} obtained from {@link PhoneAccountHandle#flattenToString()}.
     * <p>Type: STRING</p>
     */
    public static final String HANDLE = "handle";
    public static final String ADDRESS = "address";
    public static final String SUBSCRIPTION_ADDRESS = "subscription_address";
    public static final String CAPABILITIES = "capabilities";
    public static final String LABEL = "label";
    public static final String SHORT_DESCRIPTION = "short_description";
    public static final String IS_ENABLED = "is_enabled";

    /**
     * Used to insert a {@link PhoneAccount} into the PhoneAccountProvider as a
     * {@link ContentValues} instance.
     *
     * @param phoneAccount the {@link PhoneAccount} to convert into ContentValues
     * @return the converted {@link ContentValues} instance
     */
    public static ContentValues getContentValuesForPhoneAccount(PhoneAccount phoneAccount) {
        ContentValues values = new ContentValues();
        values.put(HANDLE, phoneAccount.getAccountHandle().flattenToString());
        values.put(ADDRESS, phoneAccount.getAddress() == null ? "" :
                phoneAccount.getAddress().toString());
        values.put(SUBSCRIPTION_ADDRESS, phoneAccount.getSubscriptionAddress() == null ? "" :
                phoneAccount.getSubscriptionAddress().toString());
        values.put(CAPABILITIES, phoneAccount.getCapabilities());
        values.put(LABEL, phoneAccount.getLabel().toString());
        values.put(SHORT_DESCRIPTION, phoneAccount.getShortDescription().toString());
        values.put(IS_ENABLED, phoneAccount.isEnabled());

        return values;
    }
}
