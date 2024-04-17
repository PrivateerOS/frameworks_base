/*
 * Copyright (C) 2024 The Android Open Source Project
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
#include <binder/IServiceManager.h>
#include <jni.h>
#include <nativehelper/JNIHelp.h>

#include <vector>

#include "android_util_Binder.h"
namespace android {
using AidlRegistrationCallback = IServiceManager::LocalRegistrationCallback;

std::optional<String16> ToString16(JNIEnv *env, jstring jstr) {
    const jchar *jc = env->GetStringCritical(jstr, nullptr);
    if (!jc) {
        jniThrowNullPointerException(env, nullptr);
        return std::nullopt;
    }
    String16 strCpy = String16(reinterpret_cast<const char16_t *>(jc), env->GetStringLength(jstr));
    env->ReleaseStringCritical(jstr, jc);
    return strCpy;
}

jstring ToJstring(JNIEnv *env, const String16 &value) {
    const char16_t *str = value.c_str();
    size_t len = value.size();
    return env->NewString(reinterpret_cast<const jchar *>(str), len);
}

jstring ToJstring(JNIEnv *env, const std::string &value) {
    const char *str = value.c_str();
    size_t len = value.size();
    return env->NewString(reinterpret_cast<const jchar *>(str), len);
}

jobjectArray ToJavaArray(JNIEnv *env, Vector<String16> input) {
    jclass stringClass = env->FindClass("java/lang/String");
    jobjectArray strArray = env->NewObjectArray(input.size(), stringClass, NULL);
    if (!strArray) return strArray;
    for (uint32_t i = 0; i < input.size(); i++) {
        jstring obj = ToJstring(env, input[i]);
        env->SetObjectArrayElement(strArray, i, obj);
        env->DeleteLocalRef(obj);
    }
    return strArray;
}

jobject JNICALL Java_android_os_ServiceManagerProxy_getNativeServiceManager(
        JNIEnv *env, jobject obj, jstring serviceNameObj) {
    std::optional<String16> service_name = ToString16(env, serviceNameObj);
    if (!service_name.has_value()) {
        return nullptr;
    }
    sp<IBinder> service = IInterface::asBinder(defaultServiceManager());
    return javaObjectForIBinder(env, service);
}

// ----------------------------------------------------------------------------

static const JNINativeMethod serviceManagerNativeMethods[] = {
        /* name, signature, funcPtr */
        {"getNativeServiceManager", "()Landroid/os/IBinder;",
         (void *)Java_android_os_ServiceManagerProxy_getNativeServiceManager}};

int register_android_os_ServiceManagerNative(JNIEnv *env) {
    return jniRegisterNativeMethods(env, "android/os/ServiceManagerProxy",
                                    serviceManagerNativeMethods,
                                    NELEM(serviceManagerNativeMethods));
}
} // namespace android