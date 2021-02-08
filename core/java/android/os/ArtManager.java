/*
 * Copyright (C) 2021 The Android Open Source Project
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
import android.annotation.SystemService;
import android.content.Context;

/**
 * The ArtManager allows system apps to issue various queries and commands
 * regarding the compilation process and artifacts.
 */
@SystemService(Context.ART_SERVICE)
public final class ArtManager {

    private static final String LOG_TAG = "ArtManager";

    private final IArtServiceProxy mService;

    /** @hide */
    public ArtManager(@NonNull IArtServiceProxy service) {
        mService = service;
    }

    /**
     * A proxy for the ArtService test method.
     */
    public @NonNull String getMsg() {
        try {
            return mService.getMsg();
        } catch (RemoteException e) {
            throw e.rethrowFromSystemServer();
        }
    }
}
