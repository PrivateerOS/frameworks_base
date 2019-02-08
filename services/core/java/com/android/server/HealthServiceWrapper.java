/*
 * Copyright (C) 2019 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 *
 * You may obtain a copy of the License at
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.android.server;

import android.hardware.health.V1_0.HealthInfo;
import android.hardware.health.V2_0.IHealth;
import android.hardware.health.V2_0.IHealthInfoCallback;
import android.hardware.health.V2_0.Result;
import android.hidl.manager.V1_0.IServiceManager;
import android.hidl.manager.V1_0.IServiceNotification;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.RemoteException;
import android.os.Trace;
import android.util.Slog;

import java.io.IOException;
import java.util.Arrays;
import java.util.concurrent.atomic.AtomicReference;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;

/**
 * HealthServiceWrapper wraps the internal IHealth service and refreshes the service when
 * necessary.
 *
 * On new registration of IHealth service, {@link #onRegistration onRegistration} is called and
 * the internal service is refreshed.
 * On death of an existing IHealth service, the internal service is NOT cleared to avoid
 * race condition between death notification and new service notification. Hence,
 * a caller must check for transaction errors when calling into the service.
 *
 * @hide Should only be used internally.
 */
public final class HealthServiceWrapper {
    private static final String TAG = HealthServiceWrapper.class.getSimpleName();
    public static final String INSTANCE_HEALTHD = "backup";
    public static final String INSTANCE_VENDOR = "default";
    // All interesting instances, sorted by priority high -> low.
    private static final List<String> sAllInstances =
            Arrays.asList(INSTANCE_VENDOR, INSTANCE_HEALTHD);

    private final Notification mNotification = new Notification();
    private final HandlerThread mHandlerThread = new HandlerThread("HealthServiceRefresh");
    // These variables are fixed after init.
    private IHealthInfoCallback mCallback;
    private IHealthSupplier mHealthSupplier;
    private String mInstanceName;

    // Last IHealth service received.
    private final AtomicReference<IHealth> mLastService = new AtomicReference<>();

    /**
     * init should be called after constructor. For testing purposes, init is not called by
     * constructor.
     */
    public HealthServiceWrapper() {
    }

    public IHealth getLastService() {
        return mLastService.get();
    }

    /**
     * Start monitoring registration of new IHealth services. Only instances that are in
     * {@code sAllInstances} and in device / framework manifest are used. This function should
     * only be called once.
     *
     * mCallback.healthInfoChanged() is called from health hal on receiving new health information.
     *
     * @throws RemoteException transaction error when talking to IServiceManager
     * @throws NoSuchElementException if one of the following cases:
     *         - No service manager;
     *         - none of {@code sAllInstances} are in manifests (i.e. not
     *           available on this device), or none of these instances are available to current
     *           process.
     * @throws NullPointerException when callback is null or supplier is null
     */
    public void init(IHealthInfoCallback callback,
              IServiceManagerSupplier managerSupplier,
              IHealthSupplier healthSupplier)
            throws RemoteException, NoSuchElementException, NullPointerException {
        if (callback == null || managerSupplier == null || healthSupplier == null)
            throw new NullPointerException();

        IServiceManager manager;

        mCallback = callback;
        mHealthSupplier = healthSupplier;

        // Initialize mLastService and call callback for the first time (in init thread)
        IHealth newService = null;
        for (String name : sAllInstances) {
            Trace.traceBegin(Trace.TRACE_TAG_SYSTEM_SERVER, "HealthInitGetService_" + name);
            try {
                newService = healthSupplier.get(name);
            } catch (NoSuchElementException ex) {
                /* ignored, handled below */
            } finally {
                Trace.traceEnd(Trace.TRACE_TAG_SYSTEM_SERVER);
            }
            if (newService != null) {
                mInstanceName = name;
                mLastService.set(newService);
                break;
            }
        }

        if (mInstanceName == null || newService == null) {
            throw new NoSuchElementException(String.format(
                    "No IHealth service instance among %s is available. Perhaps no permission?",
                    sAllInstances.toString()));
        }
        mNotification.registerCallback(newService);

        // Register for future service registrations
        Trace.traceBegin(Trace.TRACE_TAG_SYSTEM_SERVER, "HealthInitRegisterNotification");
        mHandlerThread.start();
        try {
            managerSupplier.get().registerForNotifications(
                    IHealth.kInterfaceName, mInstanceName, mNotification);
        } finally {
            Trace.traceEnd(Trace.TRACE_TAG_SYSTEM_SERVER);
        }
        Slog.i(TAG, "health: HealthServiceWrapper listening to instance " + mInstanceName);
    }

    HandlerThread getHandlerThread() {
        return mHandlerThread;
    }

    /**
     * Supplier of services.
     * Must not return null; throw {@link NoSuchElementException} if a service is not available.
     */
    public interface IServiceManagerSupplier {
        default IServiceManager get() throws NoSuchElementException, RemoteException {
            return IServiceManager.getService();
        }
    }
    /**
     * Supplier of services.
     * Must not return null; throw {@link NoSuchElementException} if a service is not available.
     */
    public interface IHealthSupplier {
        default IHealth get(String name) throws NoSuchElementException, RemoteException {
            return IHealth.getService(name, true /* retry */);
        }
    }

    private class Notification extends IServiceNotification.Stub {
        @Override
        public final void onRegistration(String interfaceName, String instanceName,
                boolean preexisting) {
            if (!IHealth.kInterfaceName.equals(interfaceName)) return;
            if (!mInstanceName.equals(instanceName)) return;

            // This runnable only runs on mHandlerThread and ordering is ensured, hence
            // no locking is needed inside the runnable.
            mHandlerThread.getThreadHandler().post(new Runnable() {
                @Override
                public void run() {
                    try {
                        IHealth newService = mHealthSupplier.get(mInstanceName);
                        IHealth oldService = mLastService.getAndSet(newService);

                        // preexisting may be inaccurate (race). Check for equality here.
                        if (Objects.equals(newService, oldService)) return;

                        Slog.i(TAG, "health: new instance registered " + mInstanceName);
                        unregisterCallback(oldService);
                        registerCallback(newService);
                    } catch (NoSuchElementException | RemoteException ex) {
                        Slog.e(TAG, "health: Cannot get instance '" + mInstanceName
                                + "': " + ex.getMessage() + ". Perhaps no permission?");
                    }
                }
            });
        }

        public final void unregisterCallback(IHealth service) {
            Trace.traceBegin(Trace.TRACE_TAG_SYSTEM_SERVER, "HealthUnregisterCallback");
            try {
                if (service != null) {
                    int r = service.unregisterCallback(mCallback);
                    if (r != Result.SUCCESS) {
                        Slog.w(TAG, "health: cannot unregister callback: " +
                                    Result.toString(r));
                    }
                }
            } catch (RemoteException ex) {
                Slog.w(TAG, "health: cannot unregister callback (transaction error): "
                            + ex.getMessage());
            } finally {
                Trace.traceEnd(Trace.TRACE_TAG_SYSTEM_SERVER);
            }
        }

        public final void registerCallback(IHealth service) {
            Trace.traceBegin(Trace.TRACE_TAG_SYSTEM_SERVER, "HealthRegisterCallback");
            try {
                if (service != null) {
                    int r = service.registerCallback(mCallback);
                    if (r != Result.SUCCESS) {
                        Slog.w(TAG, "health: cannot register callback: " + Result.toString(r));
                    } else {
                        // registerCallback does NOT guarantee that update is called
                        // immediately, so request a manual update here.
                        service.update();
                    }
                }
            } catch (RemoteException ex) {
                Slog.e(TAG, "health: cannot register callback (transaction error): "
                        + ex.getMessage());
            } finally {
                Trace.traceEnd(Trace.TRACE_TAG_SYSTEM_SERVER);
            }
        }
    };
}
