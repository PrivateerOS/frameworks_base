/*
 * Copyright 2017 The Android Open Source Project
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

package android.net;

import android.os.Parcel;
import android.os.Parcelable;

import com.android.internal.util.BitUtils;

import java.util.Arrays;
import java.util.Random;
import java.util.StringJoiner;

/**
 * Representation of a mac address identifying a network interface at the data link layer.
 * Instances of this class are immutable.
 */
public final class MacAddress implements Parcelable {

    private static final int ETHER_ADDR_LEN = 6;
    private static final byte[] ETHER_ADDR_BROADCAST = addr(0xff, 0xff, 0xff, 0xff, 0xff, 0xff);

    /**
     * The MacAddress representing the unique broadcast mac address.
     */
    public static final MacAddress BROADCAST_ADDRESS = MacAddress.fromBytes(ETHER_ADDR_BROADCAST);

    /**
     * The MacAddress zero mac address.
     * @hide
     */
    public static final MacAddress ALL_ZEROS_ADDRESS = new MacAddress(0);

    /**
     * The different categories of mac addresses.
     */
    public enum MacAddressType {
        UNICAST,
        MULTICAST,
        BROADCAST;
    }

    private static final long VALID_LONG_MASK = BROADCAST_ADDRESS.mAddr;
    private static final long LOCALLY_ASSIGNED_MASK = MacAddress.fromString("2:0:0:0:0:0").mAddr;
    private static final long MULTICAST_MASK = MacAddress.fromString("1:0:0:0:0:0").mAddr;
    private static final long OUI_MASK = MacAddress.fromString("ff:ff:ff:0:0:0").mAddr;
    private static final long NIC_MASK = MacAddress.fromString("0:0:0:ff:ff:ff").mAddr;
    private static final MacAddress BASE_ANDROID_MAC = MacAddress.fromString("da:a1:19:0:0:0");

    // Internal representation of the mac address as a single 8 byte long.
    // The encoding scheme sets the two most significant bytes to 0. The 6 bytes of the
    // mac address are encoded in the 6 least significant bytes of the long, where the first
    // byte of the array is mapped to the 3rd highest logical byte of the long, the second
    // byte of the array is mapped to the 4th highest logical byte of the long, and so on.
    private final long mAddr;

    private MacAddress(long addr) {
        mAddr = addr;
    }

    /**
     * Returns the type of this address.
     *
     * @return the MacAddressType of this MacAddress.
     */
    public MacAddressType addressType() {
        if (equals(BROADCAST_ADDRESS)) {
            return MacAddressType.BROADCAST;
        }
        if (isMulticastAddress()) {
            return MacAddressType.MULTICAST;
        }
        return MacAddressType.UNICAST;
    }

    /**
     * @return true if this MacAddress is a multicast address.
     */
    public boolean isMulticastAddress() {
        return (mAddr & MULTICAST_MASK) != 0;
    }

    /**
     * @return true if this MacAddress is a locally assigned address.
     */
    public boolean isLocallyAssigned() {
        return (mAddr & LOCALLY_ASSIGNED_MASK) != 0;
    }

    /**
     * @return a byte array representation of this MacAddress.
     */
    public byte[] toByteArray() {
        return byteAddrFromLongAddr(mAddr);
    }

    @Override
    public String toString() {
        return stringAddrFromByteAddr(byteAddrFromLongAddr(mAddr));
    }

    @Override
    public int hashCode() {
        return (int) ((mAddr >> 32) ^ mAddr);
    }

    @Override
    public boolean equals(Object o) {
        return (o instanceof MacAddress) && ((MacAddress) o).mAddr == mAddr;
    }

    @Override
    public void writeToParcel(Parcel out, int flags) {
        out.writeLong(mAddr);
    }

    @Override
    public int describeContents() {
        return 0;
    }

    public static final Parcelable.Creator<MacAddress> CREATOR =
            new Parcelable.Creator<MacAddress>() {
                public MacAddress createFromParcel(Parcel in) {
                    return new MacAddress(in.readLong());
                }

                public MacAddress[] newArray(int size) {
                    return new MacAddress[size];
                }
            };

    /**
     * Returns true if the given byte array is an eligible mac address.
     *
     * @param addr a byte array.
     * @return true if the given byte array is not null and has the length of a mac address.
     */
    public static boolean isMacAddress(byte[] addr) {
        return addr != null && addr.length == ETHER_ADDR_LEN;
    }

    /**
     * Returns the MacAddressType of the mac address represented by the given byte array,
     * or null if the given byte array does not represent an mac address.
     *
     * @param addr a byte array reprensenting a mac address.
     * @return the MacAddressType associated with the given byte array.
     */
    public static MacAddressType macAddressType(byte[] addr) {
        if (!isMacAddress(addr)) {
            return null;
        }
        return MacAddress.fromBytes(addr).addressType();
    }

    /**
     * Converts a String representation of a mac address to a byte array representation.
     *
     * @param addr a String representation of a mac address.
     * @return the byte representation of the mac address.
     * @throws IllegalArgumentException if the given String is not a valid representation.
     */
    public static byte[] byteAddrFromStringAddr(String addr) {
        if (addr == null) {
            throw new IllegalArgumentException("cannot convert the null String");
        }
        String[] parts = addr.split(":");
        if (parts.length != ETHER_ADDR_LEN) {
            throw new IllegalArgumentException(addr + " was not a valid MAC address");
        }
        byte[] bytes = new byte[ETHER_ADDR_LEN];
        for (int i = 0; i < ETHER_ADDR_LEN; i++) {
            int x = Integer.valueOf(parts[i], 16);
            if (x < 0 || 0xff < x) {
                throw new IllegalArgumentException(addr + "was not a valid MAC address");
            }
            bytes[i] = (byte) x;
        }
        return bytes;
    }

    /**
     * Converts a byte array representation of a mac address to a String representation.
     *
     * @param addr a byte array representation of a mac address.
     * @return the String representation of the mac address.
     * @throws IllegalArgumentException if the given byte array is not a valid representation.
     */
    public static String stringAddrFromByteAddr(byte[] addr) {
        if (!isMacAddress(addr)) {
            return null;
        }
        StringJoiner j = new StringJoiner(":");
        for (byte b : addr) {
            j.add(Integer.toHexString(BitUtils.uint8(b)));
        }
        return j.toString();
    }

    private static byte[] byteAddrFromLongAddr(long addr) {
        byte[] bytes = new byte[ETHER_ADDR_LEN];
        int index = ETHER_ADDR_LEN;
        while (index-- > 0) {
            bytes[index] = (byte) addr;
            addr = addr >> 8;
        }
        return bytes;
    }

    private static long longAddrFromByteAddr(byte[] addr) {
        if (!isMacAddress(addr)) {
            throw new IllegalArgumentException(
                    Arrays.toString(addr) + " was not a valid MAC address");
        }
        long longAddr = 0;
        for (byte b : addr) {
            longAddr = (longAddr << 8) + BitUtils.uint8(b);
        }
        return longAddr;
    }

    private static long longAddrFromStringAddr(String addr) {
        if (addr == null) {
            throw new IllegalArgumentException("cannot convert the null String");
        }
        String[] parts = addr.split(":");
        if (parts.length != ETHER_ADDR_LEN) {
            throw new IllegalArgumentException(addr + " was not a valid MAC address");
        }
        long longAddr = 0;
        int index = ETHER_ADDR_LEN;
        while (index-- > 0) {
            int x = Integer.valueOf(parts[index], 16);
            if (x < 0 || 0xff < x) {
                throw new IllegalArgumentException(addr + "was not a valid MAC address");
            }
            longAddr = x + (longAddr << 8);
        }
        return longAddr;
    }

    private static String stringAddrFromLongAddr(long addr) {
        addr = Long.reverseBytes(addr) >> 16;
        StringJoiner j = new StringJoiner(":");
        for (int i = 0; i < ETHER_ADDR_LEN; i++) {
            j.add(Integer.toHexString((byte) addr));
            addr = addr >> 8;
        }
        return j.toString();
    }

    /**
     * Creates a MacAddress for the given String representation.
     *
     * @param addr a String representation of a mac address.
     * @return the MacAddress associated to the given String representation.
     * @throws IllegalArgumentException if the given String is not a valid representation.
     */
    public static MacAddress fromString(String addr) {
        return new MacAddress(longAddrFromByteAddr(byteAddrFromStringAddr(addr)));
    }

    /**
     * Creates a MacAddress for the given byte array representation.
     *
     * @param addr a byte array representation of a mac address.
     * @return the MacAddress associated to the given byte array representation.
     * @throws IllegalArgumentException if the given byte array is not a valid representation.
     */
    public static MacAddress fromBytes(byte[] addr) {
        return new MacAddress(longAddrFromByteAddr(addr));
    }

    /**
     * Returns a randomly generated mac address with the Android OUI value "DA-A1-19".
     * The locally assigned bit is always set to 1.
     *
     * @return a random locally assigned MacAddress.
     */
    public static MacAddress makeRandomAddress() {
        return makeRandomAddress(BASE_ANDROID_MAC, new Random());
    }

    /**
     * Returns a randomly generated mac address using the given Random object and the same
     * OUI values as the given MacAddress. The locally assigned bit is always set to 1.
     *
     * @param base a base MacAddress whose OUI is used for generating the random address.
     * @param r a standard Java Random object used for generating the random address.
     * @return a random locally assigned MacAddress.
     */
    public static MacAddress makeRandomAddress(MacAddress base, Random r) {
        long longAddr = (base.mAddr & OUI_MASK) | (NIC_MASK & r.nextLong()) | LOCALLY_ASSIGNED_MASK;
        return new MacAddress(longAddr);
    }

    // Convenience function for working around the lack of byte literals.
    private static byte[] addr(int... in) {
        if (in.length != ETHER_ADDR_LEN) {
            throw new IllegalArgumentException(Arrays.toString(in)
                    + " was not an array with length equal to " + ETHER_ADDR_LEN);
        }
        byte[] out = new byte[ETHER_ADDR_LEN];
        for (int i = 0; i < ETHER_ADDR_LEN; i++) {
            out[i] = (byte) in[i];
        }
        return out;
    }
}
