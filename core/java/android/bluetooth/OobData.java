/**
 * Copyright (C) 2016 The Android Open Source Project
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
import android.annotation.Nullable;
import android.annotation.SystemApi;
import android.os.Parcel;
import android.os.Parcelable;
import android.util.Log;

/**
 * Out Of Band Data for Bluetooth device pairing.
 *
 * <p>This object represents optional data obtained from a remote device through
 * an out-of-band channel (eg. NFC, QR).
 *
 * @hide
 */
@SystemApi
public final class OobData implements Parcelable {

    private static final String TAG = "OobData";
    public static final int ADDRESS_LEN = 6;
    public static final int LE_DEVICE_ADDRESS_LEN = 7;
    public static final int TEMPORARY_KEY_LEN = 16;

    /**
     * Builds and validates given values.
     *
     * @hide
     */
    @SystemApi
    public static final class Builder {
        private String mAddress = null;
        private byte[] mConfirmation = null;
        private byte[] mRandom = null;
        private byte[] mTemporaryKey = null;
        private byte[] mLeDeviceAddress = null;

        /**
         * Verifies the given values and builds an OobData object
         * if the values pass verification checks.
         *
         * @hide
         */
        @SystemApi
        public Builder() {}

        /**
         * Sets the Bluetooth Device Address value to be used during pairing.
         *
         * @param address String
         *
         * @return {@link OobData#Builder}
         *
         * @hide
         */
        @SystemApi
        @NonNull
        public Builder setAddress(@NonNull String address) {
            this.mAddress = address;
            return this;
        }

        /**
         * Sets the confirmation code given out of band.
         *
         * @param confirmation byte array
         *
         * @return {@link OobData#Builder}
         *
         * @hide
         */
        @SystemApi
        @NonNull
        public Builder setConfirmation(@NonNull byte[] confirmation) {
            this.mConfirmation = confirmation;
            return this;
        }

        /**
         * Sets the random value given out of band.
         *
         * @param random byte array
         *
         * @return {@link OobData#Builder}
         *
         * @hide
         */
        @SystemApi
        @NonNull
        public Builder setRandom(@NonNull byte[] random) {
            this.mRandom = random;
            return this;
        }

        /**
         * Sets the Temporary Key value to be used by the LE Security Manager during
         * LE pairing.
         *
         * @param temporaryKey byte array that shall be 16 bytes. Please see Bluetooth CSSv6,
         * Part A 1.8 for a detailed description.
         *
         * @return {@link OobData#Builder}
         *
         * @hide
         */
        @SystemApi
        @NonNull
        public Builder setTemporaryKey(@NonNull byte[] temporaryKey) {
            this.mTemporaryKey = temporaryKey;
            return this;
        }


        /**
         * Sets the LE Bluetooth Device Address value to be used during LE pairing.
         *
         * @param leDeviceAddress byte array that shall be 7 bytes. Please see Bluetooth CSSv6,
         * Part A 1.16 for a detailed description.
         *
         * @return {@link OobData#Builder}
         *
         * @hide
         */
        @SystemApi
        @NonNull
        public Builder setLeDeviceAddress(@NonNull byte[] leDeviceAddress) {
            this.mLeDeviceAddress = leDeviceAddress;
            return this;
        }

        /**
         * Validates and builds the {@link OobData} object.
         *
         * @return {@link OobData} with given builder values
         *
         * @hide
         */
        @SystemApi
        @Nullable
        public OobData build() {
            if (this.mAddress == null) {
                Log.e(TAG, "No Address was set using setAddres(address)");
                return null;
            }
            if (this.mAddress.split(":").length != ADDRESS_LEN) {
                Log.e(TAG, "Invalid (too long/short) address given: " + this.mAddress);
                return null;
            }
            final OobData oob = new OobData(this.mAddress, this.mConfirmation, this.mRandom);
            oob.mTemporaryKey = (this.mTemporaryKey != null) ? this.mTemporaryKey
                    : new byte[TEMPORARY_KEY_LEN];
            oob.mLeDeviceAddress = (this.mLeDeviceAddress != null) ? this.mLeDeviceAddress
                    : new byte[LE_DEVICE_ADDRESS_LEN];

            if (oob.mTemporaryKey.length != TEMPORARY_KEY_LEN) {
                Log.e(TAG, "Invalid (too long/short) temporary key given: " + oob.mTemporaryKey);
                return null;
            }

            if (oob.mLeDeviceAddress.length != LE_DEVICE_ADDRESS_LEN) {
                Log.e(TAG, "Invalid (too long/short) le device address given: "
                        + oob.mLeDeviceAddress);
                return null;
            }
            return oob;
        }
    }

    // Members
    private final String mAddress;
    private final byte[] mConfirmation;
    private final byte[] mRandom;
    private byte[] mTemporaryKey = null;
    private byte[] mLeDeviceAddress = null;

    /**
     * @return byte array representing the MAC address of a bluetooth device
     *
     * @hide
     */
    @SystemApi
    @NonNull
    public String getAddress() {
        return mAddress;
    }

    /**
     * @return byte array representing the confirmation value
     * which is used to confirm the identity to the controller
     *
     * @hide
     */
    @SystemApi
    @NonNull
    public byte[] getConfirmation() {
        return mConfirmation;
    }

    /**
     * @return byte array representing the random value
     * which is used to verify the identity of the controller
     *
     * @hide
     */
    @SystemApi
    @NonNull
    public byte[] getRandom() {
        return mRandom;
    }

    /**
     * @return Temporary Key used for LE pairing
     *
     * @hide
     */
    @SystemApi
    @Nullable
    public byte[] getTemporaryKey() {
        return mTemporaryKey;
    }

    /**
     * @return the LE device address derived from the LE pairing process
     *
     * @hide
     */
    @SystemApi
    @Nullable
    public byte[] getLeDeviceAddress() {
        return mLeDeviceAddress;
    }

    private OobData(@NonNull String address, @NonNull byte[] confirmation, @NonNull byte[] random) {
        mAddress = address;
        mConfirmation = confirmation;
        mRandom = random;
    }

    private OobData(Parcel in) {
        mAddress = in.readString();
        mConfirmation = in.createByteArray();
        mRandom = in.createByteArray();
        mTemporaryKey = in.createByteArray();
    }

    /**
     * @hide
     */
    @Override
    public int describeContents() {
        return 0;
    }

    /**
     * @hide
     */
    @Override
    public void writeToParcel(@NonNull Parcel out, int flags) {
        out.writeString(mAddress);
        out.writeByteArray(mConfirmation);
        out.writeByteArray(mRandom);
        out.writeByteArray(mTemporaryKey);
    }

    public static final @android.annotation.NonNull Parcelable.Creator<OobData> CREATOR =
            new Parcelable.Creator<OobData>() {
        public OobData createFromParcel(Parcel in) {
            return new OobData(in);
        }

        public OobData[] newArray(int size) {
            return new OobData[size];
        }
    };

    /**
     * @hide
     */
    @Override
    @NonNull
    public String toString() {
        return "OobData: \n\t"
            + "Address: " +  mAddress + "\n\t"
            + "Confirmation: " + toHex(mConfirmation) + "\n\t"
            + "Random: " + toHex(mRandom) + "\n\t"
            + "Temporary Key: " + ((mTemporaryKey != null) ? toHex(mTemporaryKey) : "null") + "\n\t"
            + "Le Device Address: " + ((mLeDeviceAddress != null) ? toHex(mLeDeviceAddress)
                    : "null");
    }

    private String toHex(byte[] array) {
        StringBuilder builder = new StringBuilder(array.length * 2);
        for (byte b: array) {
            builder.append(String.format("%02x", b));
        }
        return builder.toString();
    }
}
