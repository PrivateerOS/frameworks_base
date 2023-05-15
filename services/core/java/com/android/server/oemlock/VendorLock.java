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

package com.android.server.oemlock;

import android.annotation.Nullable;
import android.hardware.oemlock.V1_0.IOemLock;
import android.os.RemoteException;
import android.util.Slog;

import java.util.NoSuchElementException;

/**
 * Uses the OEM lock HAL.
 */
class VendorLock extends OemLock {
    private static final String TAG = "OemLock";

    @Nullable private OemLockHidl mOemLockHidl;

    public static IOemLock getOemLockHidlService() {
        try {
            return IOemLock.getService(/* retry */ true);
        } catch (NoSuchElementException e) {
            Slog.i(TAG, "OemLock HIDL HAL isn't presented on device");
            return null;
        } catch (RemoteException e) {
            throw e.rethrowFromSystemServer();
        }
    }

    public static boolean isHalPresented() {
        return getOemLockHidlService() != null;
    }

    VendorLock(IOemLock oemLock) {
        mOemLockHidl = new OemLockHidl(oemLock);
    }

    @Override
    @Nullable
    String getLockName() {
        return mOemLockHidl.getLockName();
    }

    @Override
    void setOemUnlockAllowedByCarrier(boolean allowed, @Nullable byte[] signature) {
        mOemLockHidl.setOemUnlockAllowedByCarrier(allowed, signature);
    }

    @Override
    boolean isOemUnlockAllowedByCarrier() {
        return mOemLockHidl.isOemUnlockAllowedByCarrier();
    }

    @Override
    void setOemUnlockAllowedByDevice(boolean allowedByDevice) {
        mOemLockHidl.setOemUnlockAllowedByDevice(allowedByDevice);
    }

    @Override
    boolean isOemUnlockAllowedByDevice() {
        return mOemLockHidl.isOemUnlockAllowedByDevice();
    }
}
