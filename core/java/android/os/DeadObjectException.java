/*
 * Copyright (C) 2006 The Android Open Source Project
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
import android.os.RemoteException;

/**
 * The object you are calling has died, because its hosting process
 * no longer exists, or there has been a low-level binder error.
 *
 * These errors are typically nonrecoverable or recommended to
 * recover by reseting the connection. For instance, you should
 * drop the binder, clean up associated state, and reset your
 * connection to this service. In order to simplify your error
 * recovery paths, you may also want to "simply" restart your
 * service. However, this may not be an option if the service
 * you are talking to is unreliable or crashes frequently.
 *
 * If this isn't from a service death, it wil be from the binder
 * oneway call queue filling up (too many oneway calls) or from
 * the binder buffer being filled up, so that the transaction
 * is rejected. In these cases, more information about the error
 * should be logged. However, there isn't a good way to
 * differentiate this information at runtime.
 */
public class DeadObjectException extends RemoteException {
    public DeadObjectException() {
        super();
    }

    public DeadObjectException(String message) {
        super(message);
    }
}
