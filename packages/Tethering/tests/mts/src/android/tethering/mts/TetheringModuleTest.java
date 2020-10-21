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
package android.tethering.mts;

import static android.Manifest.permission.MANAGE_TEST_NETWORKS;
import static android.Manifest.permission.NETWORK_SETTINGS;
import static android.Manifest.permission.READ_DEVICE_CONFIG;
import static android.Manifest.permission.TETHER_PRIVILEGED;
import static android.Manifest.permission.WRITE_DEVICE_CONFIG;
import static android.Manifest.permission.WRITE_SETTINGS;
import static android.net.cts.util.CtsTetheringUtils.isWifiTetheringSupported;
import static android.provider.DeviceConfig.NAMESPACE_CONNECTIVITY;

import static com.android.testutils.TestPermissionUtil.runAsShell;
import static com.android.testutils.TestNetworkTrackerKt.initTestNetwork;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.fail;
import static org.junit.Assume.assumeTrue;

import android.app.UiAutomation;
import android.content.Context;
import android.net.IpPrefix;
import android.net.LinkAddress;
import android.net.TetheringManager;
import android.net.cts.util.CtsTetheringUtils;
import android.net.cts.util.CtsTetheringUtils.TestTetheringEventCallback;
import android.provider.DeviceConfig;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.test.InstrumentationRegistry;
import androidx.test.runner.AndroidJUnit4;

import com.android.testutils.TestNetworkTracker;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.net.InterfaceAddress;
import java.net.NetworkInterface;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@RunWith(AndroidJUnit4.class)
public class TetheringModuleTest {
    private static final long TEST_TIMEOUT_MS = 10_000L;

    private Context mContext;
    private TetheringManager mTm;
    private CtsTetheringUtils mCtsTetheringUtils;

    private UiAutomation mUiAutomation =
            InstrumentationRegistry.getInstrumentation().getUiAutomation();

    @Before
    public void setUp() throws Exception {
        mContext = InstrumentationRegistry.getContext();
        mTm = mContext.getSystemService(TetheringManager.class);
        mCtsTetheringUtils = new CtsTetheringUtils(mContext);
    }

    private static final String TETHER_ENABLE_SELECT_ALL_PREFIX_RANGES =
            "tether_enable_select_all_prefix_ranges";
    @Test
    public void testSwitchBasePrefixRangeWhenConflict() throws Exception {
        // Test for enabled.
        final String originalValue = setFeatureFlag(TETHER_ENABLE_SELECT_ALL_PREFIX_RANGES,
                "true" /* defaultEnable */);
        try {
            addressConflictTest(true /* wholeRangeConflict */, true /* supportMultiRanges */);
        } finally {
            setFeatureFlag(TETHER_ENABLE_SELECT_ALL_PREFIX_RANGES, originalValue);
        }
    }

    @Test
    public void testLegacyBasePrefixRangeWhenConflict() throws Exception {
        // Test for disabled.
        final String originalValue = setFeatureFlag(TETHER_ENABLE_SELECT_ALL_PREFIX_RANGES,
                "false" /* diableFlag */);
        try {
            addressConflictTest(true /* wholeRangeConflict */, false /* supportMultiRanges */);
        } finally {
            setFeatureFlag(TETHER_ENABLE_SELECT_ALL_PREFIX_RANGES, originalValue);
        }
    }

    @Test
    public void testSwitchPrefixRangeWhenConflict() throws Exception {
        addressConflictTest(false /* wholeRangeConflict */, true /* supportMultiRanges */);
    }

    private void addressConflictTest(final boolean wholeRangeConflict,
            final boolean supportMultiRanges) throws Exception {
        final TestTetheringEventCallback tetherEventCallback =
                mCtsTetheringUtils.registerTetheringEventCallback();

        TestNetworkTracker tnt = null;
        try {
            tetherEventCallback.assumeTetheringSupported();
            assumeTrue(isWifiTetheringSupported(tetherEventCallback));

            final String softApIface = startWifiTethering(tetherEventCallback);
            final LinkAddress hotspotAddr = getFirstIpv4Address(softApIface);
            assertNotNull(hotspotAddr);

            final IpPrefix testPrefix = getConflictingPrefix(hotspotAddr, wholeRangeConflict,
                    supportMultiRanges);
            assertNotNull(testPrefix);

            tnt = setUpTestNetwork(
                    new LinkAddress(testPrefix.getAddress(), testPrefix.getPrefixLength()));

            // Test whether 192.168.0.0/16 is only used base range.
            if (wholeRangeConflict && !supportMultiRanges) {
                restartWifiTetheringWithIfaceCfgError(tetherEventCallback, softApIface);
                return;
            }

            final LinkAddress newHotspotAddr =
                    restartWifiTethering(tetherEventCallback, softApIface);
            assertNotNull(newHotspotAddr);

            assertFalse(testPrefix.contains(newHotspotAddr.getAddress()));

            runAsShell(TETHER_PRIVILEGED, NETWORK_SETTINGS, () ->
                    mCtsTetheringUtils.stopWifiTethering(tetherEventCallback));
        } finally {
            if (tnt != null) {
                tnt.teardown();
            }
            runAsShell(TETHER_PRIVILEGED, () -> mTm.stopAllTethering());
            mCtsTetheringUtils.unregisterTetheringEventCallback(tetherEventCallback);
            runAsShell(NETWORK_SETTINGS, () -> mCtsTetheringUtils.expectSoftApDisabled());
        }
    }

    private String startWifiTethering(final TestTetheringEventCallback callback)
            throws Exception {
        runAsShell(TETHER_PRIVILEGED, () ->
                mCtsTetheringUtils.startWifiTethering(callback));

        final List<String> tetheredIfaces = callback.getTetheredInterfaces();
        assertEquals(1, tetheredIfaces.size());
        return tetheredIfaces.get(0);
    }

    private LinkAddress restartWifiTethering(final TestTetheringEventCallback callback,
            final String wifiTetheringIface) throws Exception {
        callback.expectTetheredInterfacesChanged(null);

        final List<String> wifiRegexs =
                callback.getTetheringInterfaceRegexps().getTetherableWifiRegexs();

        callback.expectTetheredInterfacesChanged(wifiRegexs);

        return getFirstIpv4Address(wifiTetheringIface);
    }

    private LinkAddress getFirstIpv4Address(final String iface) throws Exception {
        final NetworkInterface nif = NetworkInterface.getByName(iface);

        // Tethering downstream only have one ipv4 address.
        for (InterfaceAddress ia : nif.getInterfaceAddresses()) {
            final LinkAddress addr = new LinkAddress(ia.getAddress(), ia.getNetworkPrefixLength());
            if (addr.isIpv4()) return addr;
        }
        return null;
    }

    private void restartWifiTetheringWithIfaceCfgError(final TestTetheringEventCallback callback,
            final String wifiTetheringIface) throws Exception {
        callback.expectTetheredInterfacesChanged(null);

        callback.expectOnError(wifiTetheringIface, TetheringManager.TETHER_ERROR_IFACE_CFG_ERROR);
    }

    @NonNull
    private IpPrefix getConflictingPrefix(final LinkAddress address,
            final boolean wholeRangeConflict, final boolean supportMultiRanges) {
        if (!wholeRangeConflict) {
            return new IpPrefix(address.getAddress(), address.getPrefixLength());
        }

        if (!supportMultiRanges) return new IpPrefix("192.168.0.0/16");

        final ArrayList<IpPrefix> prefixPool = new ArrayList<>(Arrays.asList(
                new IpPrefix("192.168.0.0/16"),
                new IpPrefix("172.16.0.0/12"),
                new IpPrefix("10.0.0.0/8")));

        for (IpPrefix prefix : prefixPool) {
            if (prefix.contains(address.getAddress())) return prefix;
        }

        fail("Could not find suitable conflict prefix");

        // Never go here.
        return null;
    }

    private TestNetworkTracker setUpTestNetwork(final LinkAddress address) throws Exception {
        return runAsShell(MANAGE_TEST_NETWORKS, WRITE_SETTINGS, () -> {
                return initTestNetwork(mContext, address, TEST_TIMEOUT_MS);
            });
    }

    @Nullable
    private String setFeatureFlag(@NonNull String name, @Nullable String value) {
        return runAsShell(READ_DEVICE_CONFIG, WRITE_DEVICE_CONFIG, () -> {
            final String original = DeviceConfig.getProperty(NAMESPACE_CONNECTIVITY, name);
            DeviceConfig.setProperty(NAMESPACE_CONNECTIVITY, name, value, false /* makeDefault */);
            return original;
        });
    }
}
