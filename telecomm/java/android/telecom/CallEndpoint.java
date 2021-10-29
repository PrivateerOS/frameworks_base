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


import android.annotation.NonNull;
import android.os.Parcel;
import android.os.ParcelUuid;
import android.os.Parcelable;

/**
 * Represents the endpoint to which a call can be carried by user on another device.
 */
public final class CallEndpoint implements Parcelable {
    /** Indicates the type of the endpoint is unknown. */
    public static final int TYPE_UNKNOWN = 0;

    /** Indicates the endpoint contains a complete calling stack and is capable of carrying out a
     *  call on its own.
     */
    public static final int TYPE_UNTETHERED = 1;

    /** Indicates the endpoint itself doesn't have the required calling infrastructure in order to
     *  complete a call on its own.
     */
    public static final int TYPE_TETHERED = 2;

    private final ParcelUuid mUuid;
    private String mDescription;
    private final int mType;

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(@NonNull Parcel dest, int flags) {
        mUuid.writeToParcel(dest, flags);
        dest.writeString(mDescription);
        dest.writeInt(mType);
    }

    public static final @android.annotation.NonNull Creator<CallEndpoint> CREATOR =
            new Creator<CallEndpoint>() {
                @Override
                public CallEndpoint createFromParcel(Parcel in) {
                    return new CallEndpoint(in);
                }

                @Override
                public CallEndpoint[] newArray(int size) {
                    return new CallEndpoint[size];
                }
            };

    public CallEndpoint(@NonNull ParcelUuid uuid, @NonNull String description, int type) {
        mUuid = uuid;
        mDescription = description;
        mType = type;
    }

    private CallEndpoint(@NonNull Parcel in) {
        this(ParcelUuid.CREATOR.createFromParcel(in), in.readString(), in.readInt());
    }

    public @NonNull ParcelUuid getIdentifier() {
        return mUuid;
    }

    public @NonNull String getDescription() {
        return mDescription;
    }

    public void setDescription(@NonNull String description) {
        mDescription = description;
    }

    public int getType() {
        return mType;
    }
}
