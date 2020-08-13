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

package android.bluetooth;

import android.annotation.NonNull;
import android.annotation.SystemApi;
import android.os.Parcel;
import android.os.Parcelable;

/**
 * Store the dynamic audio buffer millis.
 *
 * {@hide}
 */
@SystemApi
public final class DynamicAudioBuffer implements Parcelable {

    private static final String TAG = "DynamicAudioBuffer";
    private int mDefaultBufferMillis;
    private int mMaximumBufferMillis;
    private int mMinimumBufferMillis;

    public DynamicAudioBuffer(int defaultBufferMillis, int maximumBufferMillis,
            int minimumBufferMillis) {
        mDefaultBufferMillis = defaultBufferMillis;
        mMaximumBufferMillis = maximumBufferMillis;
        mMinimumBufferMillis = minimumBufferMillis;
    }

    DynamicAudioBuffer(Parcel in) {
        mDefaultBufferMillis = in.readInt();
        mMaximumBufferMillis = in.readInt();
        mMinimumBufferMillis = in.readInt();
    }

    public static final @NonNull Parcelable.Creator<DynamicAudioBuffer> CREATOR =
            new Parcelable.Creator<DynamicAudioBuffer>() {
                public DynamicAudioBuffer createFromParcel(Parcel in) {
                    return new DynamicAudioBuffer(in);
                }

                public DynamicAudioBuffer[] newArray(int size) {
                    return new DynamicAudioBuffer[size];
                }
            };

    @Override
    public void writeToParcel(@NonNull Parcel out, int flags) {
        out.writeInt(mDefaultBufferMillis);
        out.writeInt(mMaximumBufferMillis);
        out.writeInt(mMinimumBufferMillis);
    }

    @Override
    public int describeContents() {
        return 0;
    }

    /**
     * Get the default buffer millis
     *
     * @return default buffer millis
     * @hide
     */
    @SystemApi
    public int getDefaultBufferMillis() {
        return mDefaultBufferMillis;
    }

    /**
     * Get the maximum buffer millis
     *
     * @return maximum buffer millis
     * @hide
     */
    @SystemApi
    public int getMaximumBufferMillis() {
        return mMaximumBufferMillis;
    }

    /**
     * Get the minimum buffer millis
     *
     * @return minimum buffer millis
     * @hide
     */
    @SystemApi
    public int getMinimumBufferMillis() {
        return mMinimumBufferMillis;
    }
}
