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

#pragma once

#include <android/os/BnServiceManager.h>
#include <binder/IServiceManager.h>

#include <map>

namespace android {

/**
 * A local host simple implementation of IServiceManager, that does not
 * communicate over binder.
*/
class ServiceManager : public IServiceManager {
public:
    ServiceManager();

   sp<IBinder>         getService( const String16& name) const;

    /**
     * Retrieve an existing service, non-blocking.
     */
    sp<IBinder>         checkService( const String16& name) const;

    /**
     * Register a service.
     */
    status_t addService(const String16& name, const sp<IBinder>& service,
                        bool allowIsolated = false,
                        int dumpsysFlags = DUMP_FLAG_PRIORITY_DEFAULT);

    /**
     * Return list of all existing services.
     */
    Vector<String16> listServices(int dumpsysFlags = 0);

    IBinder*            onAsBinder();

private:
    std::map<String16, sp<IBinder>> mNameToService;
};

}  // namespace android
