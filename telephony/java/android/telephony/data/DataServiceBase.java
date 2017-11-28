/*
 * Copyright 2017 The Android Open Source Project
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

package android.telephony.data;

import android.annotation.SystemApi;
import android.app.Service;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.Looper;
import android.os.Message;
import android.os.RemoteException;
import android.telephony.RadioNetworkConstants;
import android.telephony.Rlog;
import android.telephony.SubscriptionManager;
import android.util.SparseArray;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Base class of data service. Services that extend DataServiceBase must register the service in
 * their AndroidManifest to be detected by the framework. They must be protected by the permission
 * "android.permission.BIND_DATA_SERVICE". The data service definition in the manifest must follow
 * the following format:
 * ...
 * <service android:name=".xxxDataService"
 *     android:permission="android.permission.BIND_DATA_SERVICE" >
 *     <intent-filter>
 *         <action android:name="android.telephony.data.DataService" />
 *     </intent-filter>
 * </service>
 * @hide
 */
@SystemApi
public abstract class DataServiceBase extends Service {

    public static final String DATA_SERVICE_INTERFACE = "android.telephony.data.DataService";
    public static final String DATA_SERVICE_EXTRA_SLOT_ID = "slot_id";
    private final String mTag;

    private final int DATA_SERVICE_REQUEST_SETUP_DATA_CALL                      = 1;
    private final int DATA_SERVICE_REQUEST_DEACTIVATE_DATA_CALL                 = 2;
    private final int DATA_SERVICE_REQUEST_SET_INITIAL_ATTACH_APN               = 3;
    private final int DATA_SERVICE_REQUEST_SET_DATA_PROFILE                     = 4;
    private final int DATA_SERVICE_REQUEST_GET_DATA_CALL_LIST                   = 5;
    private final int DATA_SERVICE_REQUEST_REGISTER_DATA_CALL_LIST_CHANGED      = 6;
    private final int DATA_SERVICE_REQUEST_UNREGISTER_DATA_CALL_LIST_CHANGED    = 7;

    private final String DATA_SERVICE_REQUEST_PARAM_SLOT_ID = "slot_id";
    private final String DATA_SERVICE_REQUEST_PARAM_CALLBACK = "callback";

    private final String SETUP_DATA_CALL_PARAM_ACCESS_NETWORK = "access_network";
    private final String SETUP_DATA_CALL_PARAM_DATA_PROFILE = "data_profile";
    private final String SETUP_DATA_CALL_PARAM_IS_ROAMING = "is_roaming";
    private final String SETUP_DATA_CALL_PARAM_ALLOW_ROAMING = "allow_roaming";
    private final String SETUP_DATA_CALL_PARAM_IS_HANDOVER = "is_handover";

    private final String DEACTIVATE_DATA_CALL_PARAM_CALL_ID = "call_id";
    private final String DEACTIVATE_DATA_CALL_PARAM_REASON_SHUTDOWN = "reason_shutdown";
    private final String DEACTIVATE_DATA_CALL_PARAM_IS_HANDOVER = "is_handover";

    private final String SET_INITIAL_ATTACH_APN_PARAM_DATA_PROFILE = "data_profile";
    private final String SET_INITIAL_ATTACH_APN_PARAM_IS_ROAMING = "is_roaming";

    private final String SET_DATA_PROFILE_PARAM_DATA_PROFILES = "data_profiles";
    private final String SET_DATA_PROFILE_PARAM_IS_ROAMING = "is_roaming";

    private final HandlerThread mHandlerThread;

    private final DataRequestHandler mHandler;

    private final Map<IBinder, DataServiceCallback> mCallbacks = new HashMap<>();

    private final SparseArray<DataServiceImpl> mServiceMap = new SparseArray<>();

    private final SparseArray<IDataServiceWrapper> mBinderMap = new SparseArray<>();

    public static class DataServiceImpl {

        private final int mSlotId;

        public DataServiceImpl(int slotId) {
            mSlotId = slotId;
        }

        protected int getSlotId() { return mSlotId; }

        /**
         * Setup a data connection. The data service provider must implement this method to support
         * establishing a packet data connection. When completed or error, the service must invoke
         * the provided callback to notify the platform.
         *
         * @param accessNetwork Access network that the data call will be established on. Should be
         *                      one of {@link RadioNetworkConstants.AccessNetworks}.
         *
         * @param dataProfile Data profile used for data call setup. See {@link DataProfile}
         * @param isRoaming True if the device is data roaming.
         * @param allowRoaming True if data roaming is allowed by the user.
         * @param isHandover True if the request is for IWLAN handover.
         * @param callback The result callback for this request.
         */
        protected void setupDataCall(int accessNetwork, DataProfile dataProfile, boolean isRoaming,
                                     boolean allowRoaming, boolean isHandover,
                                     DataServiceCallback callback) {
            // no-op
        }

        /**
         * Deactivate a data connection. The data service provider must implement this method to
         * support data connection tear down. When completed or error, the service must invoke the
         * provided callback to notify the platform.
         *
         * @param cid Call id returned in the callback of {@link DataServiceImpl#setupDataCall(int,
         * DataProfile, boolean, boolean, boolean, DataServiceCallback)}
         * @param reasonRadioShutDown True if the deactivate request reason is device shut down.
         * @param isHandover True if the request is for IWLAN handover.
         * @param callback The result callback for this request.
         */
        protected void deactivateDataCall(int cid, boolean reasonRadioShutDown, boolean isHandover,
                                          DataServiceCallback callback) {
            // no-op
        }

        /**
         * Set an APN to initial attach network.
         *
         * @param dataProfile Data profile used for data call setup. See {@link DataProfile}
         * @param isRoaming True if the device is data roaming.
         * @param callback The result callback for this request.
         */
        protected void setInitialAttachApn(DataProfile dataProfile, boolean isRoaming,
                                           DataServiceCallback callback) {
            // no-op
        }

        /**
         * Send current carrier's data profiles to the data service.
         *
         * @param dps A list of data profiles.
         * @param isRoaming True if the device is data roaming.
         * @param callback The result callback for this request.
         */
        protected void setDataProfile(ArrayList<DataProfile> dps, boolean isRoaming,
                                      DataServiceCallback callback) {
            // no-op
        }

        /**
         * Get the active data call list
         *
         * @param callback The result callback for this request.
         */
        protected void getDataCallList(DataServiceCallback callback) {
            // no-op
        }

        /**
         * Register for data call list changed event
         *
         * @param callback The result callback for this request.
         */
        protected void registerForDataCallListChanged(DataServiceCallback callback) {
            // no-op
        }

        /**
         * Unregister for data call list changed event
         *
         * @param callback The result callback passed in
         * {@link DataServiceImpl#registerForDataCallListChanged(DataServiceCallback)}.
         */
        protected void unregisterForDataCallListChanged(DataServiceCallback callback) {
            // no-op
        }
    }

    private class DataRequestHandler extends Handler {

        DataRequestHandler(Looper looper) {
            super(looper);
        }

        public void handleMessage(Message message) {
            Bundle params = message.getData();
            DataServiceCallback exposedCallback;
            final IDataServiceCallback callback = (IDataServiceCallback) params.getBinder(
                    DATA_SERVICE_REQUEST_PARAM_CALLBACK);;
            final int slotId = params.getInt(DATA_SERVICE_REQUEST_PARAM_SLOT_ID);
            DataServiceImpl service = mServiceMap.get(slotId);
            if (service == null) {
                loge("Can't find data service for slot " + slotId);
            }

            switch (message.what) {
                case DATA_SERVICE_REQUEST_SETUP_DATA_CALL:
                    exposedCallback = new DataServiceCallback() {
                        @Override
                        public void onSetupDataCallComplete(int result, DataCallResponse response) {
                            try {
                                log("onSetupDataCallComplete. result=" + result);
                                if (callback != null ) {
                                    callback.onSetupDataCallComplete(result, response);
                                }
                            } catch (RemoteException e) {
                                loge("Failed to call onSetupDataCallComplete. " + e);
                            }
                        }
                    };

                    service.setupDataCall(
                            params.getInt(SETUP_DATA_CALL_PARAM_ACCESS_NETWORK),
                            params.getParcelable(SETUP_DATA_CALL_PARAM_DATA_PROFILE),
                            params.getBoolean(SETUP_DATA_CALL_PARAM_IS_ROAMING),
                            params.getBoolean(SETUP_DATA_CALL_PARAM_ALLOW_ROAMING),
                            params.getBoolean(SETUP_DATA_CALL_PARAM_IS_HANDOVER),
                            exposedCallback);
                    break;
                case DATA_SERVICE_REQUEST_DEACTIVATE_DATA_CALL:
                    exposedCallback = new DataServiceCallback() {
                        @Override
                        public void onDeactivateDataCallComplete(int result) {
                            try {
                                log("onDeactivateDataCallComplete. result=" + result);
                                if (callback != null ) {
                                    callback.onDeactivateDataCallComplete(result);
                                }
                            } catch (RemoteException e) {
                                loge("Failed to call onDeactivateDataCallComplete. " + e);
                            }
                        }
                    };

                    service.deactivateDataCall(
                            params.getInt(DEACTIVATE_DATA_CALL_PARAM_CALL_ID),
                            params.getBoolean(DEACTIVATE_DATA_CALL_PARAM_REASON_SHUTDOWN),
                            params.getBoolean(DEACTIVATE_DATA_CALL_PARAM_IS_HANDOVER),
                            exposedCallback);
                    break;
                case DATA_SERVICE_REQUEST_SET_INITIAL_ATTACH_APN:
                    exposedCallback = new DataServiceCallback() {
                        @Override
                        public void onSetInitialAttachApnComplete(int result) {
                            try {
                                log("onSetInitialAttachApnComplete. result=" + result);
                                if (callback != null ) {
                                    callback.onSetInitialAttachApnComplete(result);
                                }
                            } catch (RemoteException e) {
                                loge("Failed to call onSetInitialAttachApnComplete. " + e);
                            }
                        }
                    };

                    service.setInitialAttachApn(
                            params.getParcelable(SET_INITIAL_ATTACH_APN_PARAM_DATA_PROFILE),
                            params.getBoolean(SET_INITIAL_ATTACH_APN_PARAM_IS_ROAMING),
                            exposedCallback);
                    break;
                case DATA_SERVICE_REQUEST_SET_DATA_PROFILE:
                    exposedCallback = new DataServiceCallback() {
                        @Override
                        public void onSetDataProfileComplete(int result) {
                            try {
                                log("onSetDataProfileComplete. result=" + result);
                                if (callback != null ) {
                                    callback.onSetDataProfileComplete(result);
                                }
                            } catch (RemoteException e) {
                                loge("Failed to call onSetDataProfileComplete. " + e);
                            }
                        }
                    };

                    service.setDataProfile(
                            params.getParcelableArrayList(SET_DATA_PROFILE_PARAM_DATA_PROFILES),
                            params.getBoolean(SET_DATA_PROFILE_PARAM_IS_ROAMING),
                            exposedCallback);
                    break;
                case DATA_SERVICE_REQUEST_GET_DATA_CALL_LIST:
                    exposedCallback = new DataServiceCallback() {
                        @Override
                        public void onGetDataCallListComplete(int result,
                                                              List<DataCallResponse> dataCallList) {
                            try {
                                log("onGetDataCallListComplete. result=" + result);
                                if (callback != null ) {
                                    callback.onGetDataCallListComplete(result, dataCallList);
                                }
                            } catch (RemoteException e) {
                                loge("Failed to call onGetDataCallListComplete. " + e);
                            }
                        }
                    };

                    service.getDataCallList(exposedCallback);
                    break;
                case DATA_SERVICE_REQUEST_REGISTER_DATA_CALL_LIST_CHANGED:
                    exposedCallback = new DataServiceCallback() {
                        @Override
                        public void onDataCallListChanged(List<DataCallResponse> dataCallList) {
                            try {
                                log("onDataCallListChanged");
                                if (callback != null ) {
                                    callback.onDataCallListChanged(dataCallList);
                                }
                            } catch (RemoteException e) {
                                loge("Failed to call onDataCallListChanged. " + e);
                            }
                        }
                    };

                    mCallbacks.put(callback.asBinder(), exposedCallback);
                    service.registerForDataCallListChanged(exposedCallback);
                    break;
                case DATA_SERVICE_REQUEST_UNREGISTER_DATA_CALL_LIST_CHANGED:
                    exposedCallback = mCallbacks.get(callback.asBinder());
                    if (exposedCallback != null) {
                        mCallbacks.remove(callback.asBinder());
                        service.unregisterForDataCallListChanged(exposedCallback);
                    } else {
                        loge("Failed to retrieve the exposed callback.");
                    }
                    break;
            }
        }
    }

    protected DataServiceBase(String tag) {
        mTag = tag;

        mHandlerThread = new HandlerThread(mTag);
        mHandlerThread.start();

        mHandler = new DataRequestHandler(mHandlerThread.getLooper());
        log("Data service created");
    }

    /**
     * Create the actual implementation of data service object {@link DataServiceImpl}.
     *
     * @param slotId SIM slot id the data service associated with.
     * @return Data service object
     */
    protected abstract DataServiceImpl createDataService(int slotId);

    /**
     * Invoked when the host process (e.g. phone process) is dead. The data service can throw away
     * all of the passed in {@link DataServiceCallback}.
     *
     */
    protected void onHostDied() {
        // no-op
    }

    @Override
    public IBinder onBind(Intent intent) {
        int slotId = intent.getIntExtra(
                DATA_SERVICE_EXTRA_SLOT_ID, SubscriptionManager.INVALID_SIM_SLOT_INDEX);

        if (!SubscriptionManager.isValidSlotIndex(slotId)) {
            loge("Invalid slot id " + slotId);
            return null;
        }

        log("onBind: slot id=" + slotId);

        IDataServiceWrapper binder = mBinderMap.get(slotId);
        if (binder == null) {
            binder = new IDataServiceWrapper(slotId);
            mBinderMap.put(slotId, binder);
        }

        return binder;
    }

    @Override
    public boolean onUnbind (Intent intent) {
        int slotId = intent.getIntExtra(DATA_SERVICE_EXTRA_SLOT_ID,
                SubscriptionManager.INVALID_SIM_SLOT_INDEX);
        if (mBinderMap.get(slotId) != null) {
            mBinderMap.remove(slotId);
        }

        // If all clients unbinds, quit the handler thread
        if (mBinderMap.size() == 0) {
            mHandlerThread.quit();
        }

        return false;
    }

    /**
     * A wrapper around IDataService that forwards calls to implementations of
     * {@link DataServiceBase}.
     */
    private class IDataServiceWrapper extends IDataService.Stub {

        private final int mSlotId;

        public IDataServiceWrapper(int slotId) {
            mSlotId = slotId;
        }

        @Override
        public void createDataService() {
            DataServiceImpl service = DataServiceBase.this.createDataService(mSlotId);
            if (service != null) {
                mServiceMap.put(mSlotId, service);
            } else {
                log("Can't create data service for slot " + mSlotId);
            }
        }

        @Override
        public void setupDataCall(int accessNetwork, DataProfile dataProfile,
                                  boolean isRoaming, boolean allowRoaming, boolean isHandover,
                                  IDataServiceCallback callback) {

            // TODO: callback needs to link to death.

            Message msg = mHandler.obtainMessage(DATA_SERVICE_REQUEST_SETUP_DATA_CALL);
            Bundle params = msg.getData();
            params.putInt(DATA_SERVICE_REQUEST_PARAM_SLOT_ID, mSlotId);
            params.putInt(SETUP_DATA_CALL_PARAM_ACCESS_NETWORK, accessNetwork);
            params.putParcelable(SETUP_DATA_CALL_PARAM_DATA_PROFILE, dataProfile);
            params.putBoolean(SETUP_DATA_CALL_PARAM_IS_ROAMING, isRoaming);
            params.putBoolean(SETUP_DATA_CALL_PARAM_ALLOW_ROAMING, allowRoaming);
            params.putBoolean(SETUP_DATA_CALL_PARAM_IS_HANDOVER, isHandover);
            params.putBinder(DATA_SERVICE_REQUEST_PARAM_CALLBACK, callback.asBinder());

            msg.sendToTarget();
        }

        @Override
        public void deactivateDataCall(int cid, boolean reasonRadioShutDown, boolean isHandover,
                                       IDataServiceCallback callback) {

            // TODO: callback needs to link to death.

            Message msg = mHandler.obtainMessage(DATA_SERVICE_REQUEST_DEACTIVATE_DATA_CALL);
            Bundle params = msg.getData();
            params.putInt(DATA_SERVICE_REQUEST_PARAM_SLOT_ID, mSlotId);
            params.putInt(DEACTIVATE_DATA_CALL_PARAM_CALL_ID, cid);
            params.putBoolean(DEACTIVATE_DATA_CALL_PARAM_REASON_SHUTDOWN, reasonRadioShutDown);
            params.putBoolean(DEACTIVATE_DATA_CALL_PARAM_IS_HANDOVER, isHandover);
            params.putBinder(DATA_SERVICE_REQUEST_PARAM_CALLBACK, callback.asBinder());

            msg.sendToTarget();
        }

        @Override
        public void setInitialAttachApn(DataProfile dataProfile, boolean isRoaming,
                                        IDataServiceCallback callback) {

            // TODO: callback needs to link to death.

            Message msg = mHandler.obtainMessage(DATA_SERVICE_REQUEST_SET_INITIAL_ATTACH_APN);
            Bundle params = msg.getData();
            params.putInt(DATA_SERVICE_REQUEST_PARAM_SLOT_ID, mSlotId);
            params.putParcelable(SET_INITIAL_ATTACH_APN_PARAM_DATA_PROFILE, dataProfile);
            params.putBoolean(SET_INITIAL_ATTACH_APN_PARAM_IS_ROAMING, isRoaming);
            params.putBinder(DATA_SERVICE_REQUEST_PARAM_CALLBACK, callback.asBinder());

            msg.sendToTarget();
        }

        @Override
        public void setDataProfile(List<DataProfile> dps, boolean isRoaming,
                                   IDataServiceCallback callback) {

            // TODO: callback needs to link to death.

            Message msg = mHandler.obtainMessage(DATA_SERVICE_REQUEST_SET_DATA_PROFILE);
            Bundle params = msg.getData();
            params.putInt(DATA_SERVICE_REQUEST_PARAM_SLOT_ID, mSlotId);
            params.putParcelableArrayList(SET_DATA_PROFILE_PARAM_DATA_PROFILES,
                    new ArrayList<>(dps));
            params.putBoolean(SET_DATA_PROFILE_PARAM_IS_ROAMING, isRoaming);
            params.putBinder(DATA_SERVICE_REQUEST_PARAM_CALLBACK, callback.asBinder());

            msg.sendToTarget();
        }

        @Override
        public void getDataCallList(IDataServiceCallback callback) {

            // TODO: callback needs to link to death.

            Message msg = mHandler.obtainMessage(DATA_SERVICE_REQUEST_GET_DATA_CALL_LIST);
            Bundle params = msg.getData();
            params.putInt(DATA_SERVICE_REQUEST_PARAM_SLOT_ID, mSlotId);
            params.putBinder(DATA_SERVICE_REQUEST_PARAM_CALLBACK, callback.asBinder());

            msg.sendToTarget();
        }

        @Override
        public void registerForDataCallListChanged(IDataServiceCallback callback) {

            // TODO: callback needs to link to death.

            Message msg = mHandler.obtainMessage(
                    DATA_SERVICE_REQUEST_REGISTER_DATA_CALL_LIST_CHANGED);
            Bundle params = msg.getData();
            params.putInt(DATA_SERVICE_REQUEST_PARAM_SLOT_ID, mSlotId);
            params.putBinder(DATA_SERVICE_REQUEST_PARAM_CALLBACK, callback.asBinder());

            msg.sendToTarget();
        }

        @Override
        public void unregisterForDataCallListChanged(IDataServiceCallback callback) {

            // TODO: callback needs to link to death.

            Message msg = mHandler.obtainMessage(
                    DATA_SERVICE_REQUEST_UNREGISTER_DATA_CALL_LIST_CHANGED);
            Bundle params = msg.getData();
            params.putInt(DATA_SERVICE_REQUEST_PARAM_SLOT_ID, mSlotId);
            params.putBinder(DATA_SERVICE_REQUEST_PARAM_CALLBACK, callback.asBinder());

            msg.sendToTarget();
        }
    }

    protected void log(String s) {
        Rlog.d(mTag, s);
    }

    protected void loge(String s) {
        Rlog.e(mTag, s);
    }
}
