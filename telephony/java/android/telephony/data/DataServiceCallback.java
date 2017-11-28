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

package android.telephony.data;

import android.annotation.SystemApi;

import java.util.ArrayList;
import java.util.List;

/**
 * Data service callback, which is for bound data service to invoke for solicited and unsolicited
 * response. The caller is responsible to create a callback object for each single asynchronous
 * request.
 *
 * @hide
 */

@SystemApi
public class DataServiceCallback {

    public static final int RESULT_SUCCESS = 0;
    public static final int RESULT_ERROR   = 1;

    /**
     * Called to indicate result for the request {@link DataServiceBase#setupDataCall(int, int,
     * DataProfile, boolean, boolean, DataServiceCallback)}.
     *
     * @param result The result code. Must be RESULT_SUCCESS or RESULT_ERROR.
     * @param response Setup data call response.
     */
    public void onSetupDataCallComplete(int result, DataCallResponse response) {
    }

    /**
     * Called to indicate result for the request {@link DataServiceBase#deactivateDataCall(int, int,
     * boolean, boolean, DataServiceCallback)}
     *
     * @param result The result code. Must be RESULT_SUCCESS or RESULT_ERROR.
     */
    public void onDeactivateDataCallComplete(int result) {
    }

    /**
     * Called to indicate result for the request {@link DataServiceBase#setInitialAttachApn(int,
     * DataProfile, boolean, DataServiceCallback)}
     *
     * @param result The result code. Must be RESULT_SUCCESS or RESULT_ERROR.
     */
    public void onSetInitialAttachApnComplete(int result) {
    }

    /**
     * Called to indicate result for the request {@link DataServiceBase#setDataProfile(int,
     * ArrayList, boolean, DataServiceCallback)}
     *
     * @param result The result code. Must be RESULT_SUCCESS or RESULT_ERROR.
     */
    public void onSetDataProfileComplete(int result) {
    }

    /**
     * Called to indicate result for the request {@link DataServiceBase#getDataCallList(int,
     * DataServiceCallback)}
     *
     * @param result The result code. Must be RESULT_SUCCESS or RESULT_ERROR.
     * @param dataCallList List of the current active data connection.
     */
    public void onGetDataCallListComplete(int result, List<DataCallResponse> dataCallList) {
    }

    /**
     * Called to indicate that data connection list changed.
     *
     * @param dataCallList List of the current active data connection.
     */
    public void onDataCallListChanged(List<DataCallResponse> dataCallList) {
    }
}

