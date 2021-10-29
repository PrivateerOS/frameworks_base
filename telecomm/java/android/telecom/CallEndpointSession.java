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

package android.telecom;

/**
 * Provides method for cross device call streaming app to report updates to the status of the
 * endpoint.
 */
public class CallEndpointSession {
    /**
     * Used as reason for {@link #setCallEndpointSessionActivationFailed(int)} to inform the
     * endpoint is no longer present on the network.
     */
    public static final int ACTIVATION_FAILURE_UNAVAILABLE = 0;

    /**
     * Used as reason for {@link #setCallEndpointSessionActivationFailed(int)} to inform the
     * remote endpoint rejected the request to start streaming a cross device call.
     */
    public static final int ACTIVATION_FAILURE_REJECTZED = 1;

    public CallEndpointSession() {

    }

    /**
     * Invoked by cross device call streaming app to inform telecom stack that the call endpoint is
     * now activated.
     */
    public void setCallEndpointSessionActivated() {
        // TODO: implement this
    }

    /**
     * Invoked by cross device call streaming app to inform telecom stack that the call endpoint
     * could not be activated due to error.
     * Possible errors are:
     * <ul>
     *     <li>{@link #ACTIVATION_FAILURE_UNAVAILABLE}</li>
     *     <li>{@link #ACTIVATION_FAILURE_REJECTZED}</li>
     * </ul>
     *
     * @param reason The reason for activation failure
     */
    public void setCallEndpointSessionActivationFailed(int reason) {
        // TODO: implement this
    }

    /**
     * Invoked by cross device call streaming app to inform telecom stack that the call endpoint is
     * no longer active.
     */
    public void setCallEndpointSessionDeactivated() {
        //TODO: implement this
    }
}
