/*
 * Copyright (C) 2020 The Android Open Source Project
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
package android.net.vcn;

import android.annotation.NonNull;
import android.content.Context;
import android.net.ipsec.ike.IkeSessionParams;
import android.os.PersistableBundle;

import dalvik.system.PathClassLoader;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

/** @hide */
public final class VcnIkeConfig {
    private final IkeSessionParams mIkeParams;

    /** @hide */
    public VcnIkeConfig(@NonNull IkeSessionParams mIkeParams) {
        this.mIkeParams = mIkeParams;
    }

    /** @hide */
    public VcnIkeConfig(Context context, PersistableBundle bundle) {
        IkeClassFactory factory = new IkeClassFactory();
        this.mIkeParams =
                factory.getIkeParamsClass()
                        .cast(factory.getIkeParamsFromPersistableBundle(context, bundle));
    }

    /** @hide */
    public PersistableBundle toPersistableBundle() {
        try {
            Method method = mIkeParams.getClass().getMethod("toPersistableBundle");
            return (PersistableBundle) method.invoke(mIkeParams);
        } catch (SecurityException
                | NoSuchMethodException
                | IllegalAccessException
                | InvocationTargetException e) {
            throw new IllegalArgumentException("Failed to load or invoke method", e);
        }
    }

    /** @hide */
    public IkeSessionParams getIkeSessionParams() {
        return mIkeParams;
    }

    public static class IkeClassFactory {
        private static final String IKE_LIB_PATH =
                "/apex/com.android.ipsec/javalib/android.net.ipsec.ike.jar";

        private final PathClassLoader mIkeClassLoader;

        public IkeClassFactory() {
            mIkeClassLoader =
                    new PathClassLoader(IKE_LIB_PATH, IkeClassFactory.class.getClassLoader());
        }

        public Class<IkeSessionParams> getIkeParamsClass() {
            try {
                return (Class<IkeSessionParams>)
                        Class.forName(
                                "android.net.ipsec.ike.IkeSessionParams", true, mIkeClassLoader);
            } catch (ClassNotFoundException | LinkageError e) {
                throw new IllegalArgumentException("Failed to load", e);
            }
        }

        public Object getIkeParamsFromPersistableBundle(Context context, PersistableBundle bundle) {
            try {
                Class<IkeSessionParams> ikeParamsClass = getIkeParamsClass();

                Method method =
                        ikeParamsClass.getMethod(
                                "fromPersistableBundle", Context.class, PersistableBundle.class);

                return ikeParamsClass.cast(
                        method.invoke(null /*underlying obj; unsused */, context, bundle));
            } catch (NoSuchMethodException
                    | IllegalAccessException
                    | InvocationTargetException
                    | ExceptionInInitializerError e) {
                throw new IllegalArgumentException("Failed to load or invoke method", e);
            }
        }
    }
}
