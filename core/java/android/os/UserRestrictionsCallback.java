/*
 * Copyright (C) 2022 The Android Open Source Project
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

package android.os;

import android.annotation.NonNull;
import android.annotation.SystemApi;

/**
 * Used as parameter for {@link UserManager#registerUserRestrictionsCallback}
 * May only be used by the OS itself.
 *
 * @see UserManager#ACTION_USER_RESTRICTIONS_CHANGED
 * @see UserManager#getUserRestrictions()
 *
 * {@hide}
 */
@SystemApi(client = SystemApi.Client.MODULE_LIBRARIES)
public abstract class UserRestrictionsCallback {

    private final IUserRestrictionsListener mListener = new IUserRestrictionsListener.Stub() {
        @Override
        public void onUserRestrictionsChanged(int userId, Bundle newRestrictions,
                Bundle prevRestrictions) {
            UserRestrictionsCallback.this.onUserRestrictionsChanged(UserHandle.of(userId),
                    newRestrictions, prevRestrictions);
        }
    };

    /**
     * {@hide}
     */
    @NonNull IUserRestrictionsListener getListener() {
        return mListener;
    }

    /**
     * Called when a user restriction changes.
     * @see UserManager#getUserRestrictions()
     *
     * @param userHandle target user
     * @param newRestrictions new user restrictions
     * @param prevRestrictions user restrictions that were previously set
     */
    public abstract void onUserRestrictionsChanged(@NonNull UserHandle userHandle,
            @NonNull Bundle newRestrictions, @NonNull Bundle prevRestrictions);
}
