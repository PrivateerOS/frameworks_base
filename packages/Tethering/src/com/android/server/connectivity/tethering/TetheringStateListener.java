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

package com.android.server.connectivity.tethering;

/**
 * All callbacks are guaranteed to be called on the same thread.
 * @hide
 * */
public interface TetheringStateListener {
    /** Called when the number of clients changed */
    void onClientNumChanged(int numClients);
    // TODO : something like the following is much better but not easily obtainable for this
    // proof of concept.
    // void onClientConnected(String id);
    // void onClientDisconnected(String id);
    /** Called when a downstream has started */
    void onDownstreamStarted(int downstreamType);
    /** Called when a downstream has stopped */
    void onDownstreamStopped(int downstreamType);
    /** Called when power saving changed status */
    void onPowerSavingChanged(boolean status);
}
