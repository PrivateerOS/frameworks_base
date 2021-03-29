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

package android.net

import android.content.Context
import android.net.ConnectivitySettingsManager.CAPTIVE_PORTAL_HTTP_URL
import android.net.ConnectivitySettingsManager.CAPTIVE_PORTAL_MODE
import android.net.ConnectivitySettingsManager.CAPTIVE_PORTAL_MODE_AVOID
import android.net.ConnectivitySettingsManager.CAPTIVE_PORTAL_MODE_PROMPT
import android.net.ConnectivitySettingsManager.CONNECTIVITY_RELEASE_PENDING_INTENT_DELAY_MS
import android.net.ConnectivitySettingsManager.DATA_ACTIVITY_TIMEOUT_MOBILE
import android.net.ConnectivitySettingsManager.DATA_ACTIVITY_TIMEOUT_WIFI
import android.net.ConnectivitySettingsManager.DNS_RESOLVER_MAX_SAMPLES
import android.net.ConnectivitySettingsManager.DNS_RESOLVER_MIN_SAMPLES
import android.net.ConnectivitySettingsManager.DNS_RESOLVER_SAMPLE_VALIDITY_SECONDS
import android.net.ConnectivitySettingsManager.DNS_RESOLVER_SUCCESS_THRESHOLD_PERCENT
import android.net.ConnectivitySettingsManager.GLOBAL_HTTP_PROXY_EXCLUSION_LIST
import android.net.ConnectivitySettingsManager.GLOBAL_HTTP_PROXY_HOST
import android.net.ConnectivitySettingsManager.GLOBAL_HTTP_PROXY_PAC
import android.net.ConnectivitySettingsManager.GLOBAL_HTTP_PROXY_PORT
import android.net.ConnectivitySettingsManager.MOBILE_DATA_ALWAYS_ON
import android.net.ConnectivitySettingsManager.NETWORK_AVOID_BAD_WIFI
import android.net.ConnectivitySettingsManager.NETWORK_AVOID_BAD_WIFI_AVOID
import android.net.ConnectivitySettingsManager.NETWORK_AVOID_BAD_WIFI_PROMPT
import android.net.ConnectivitySettingsManager.NETWORK_METERED_MULTIPATH_PREFERENCE
import android.net.ConnectivitySettingsManager.NETWORK_SWITCH_NOTIFICATION_DAILY_LIMIT
import android.net.ConnectivitySettingsManager.NETWORK_SWITCH_NOTIFICATION_RATE_LIMIT_MILLIS
import android.net.ConnectivitySettingsManager.PRIVATE_DNS_DEFAULT_MODE
import android.net.ConnectivitySettingsManager.PRIVATE_DNS_SPECIFIER
import android.net.ConnectivitySettingsManager.WIFI_ALWAYS_REQUESTED
import android.net.ConnectivitySettingsManager.MOBILE_DATA_PREFERRED_APPS
import android.net.ConnectivitySettingsManager.clearGlobalProxy
import android.net.ConnectivitySettingsManager.getCaptivePortalHttpUrl
import android.net.ConnectivitySettingsManager.getCaptivePortalMode
import android.net.ConnectivitySettingsManager.getConnectivityKeepPendingIntentDuration
import android.net.ConnectivitySettingsManager.getDnsResolverSampleRanges
import android.net.ConnectivitySettingsManager.getDnsResolverSampleValidityDuration
import android.net.ConnectivitySettingsManager.getDnsResolverSuccessThresholdPercent
import android.net.ConnectivitySettingsManager.getGlobalProxy
import android.net.ConnectivitySettingsManager.getMobileDataActivityTimeout
import android.net.ConnectivitySettingsManager.getMobileDataAlwaysOn
import android.net.ConnectivitySettingsManager.getNetworkAvoidBadWifi
import android.net.ConnectivitySettingsManager.getNetworkMeteredMultipathPreference
import android.net.ConnectivitySettingsManager.getNetworkSwitchNotificationMaximumDailyCount
import android.net.ConnectivitySettingsManager.getNetworkSwitchNotificationRateDuration
import android.net.ConnectivitySettingsManager.getPrivateDnsDefaultMode
import android.net.ConnectivitySettingsManager.getPrivateDnsHostname
import android.net.ConnectivitySettingsManager.getWifiAlwaysRequested
import android.net.ConnectivitySettingsManager.getWifiDataActivityTimeout
import android.net.ConnectivitySettingsManager.setCaptivePortalHttpUrl
import android.net.ConnectivitySettingsManager.setCaptivePortalMode
import android.net.ConnectivitySettingsManager.setConnectivityKeepPendingIntentDuration
import android.net.ConnectivitySettingsManager.setDnsResolverSampleRanges
import android.net.ConnectivitySettingsManager.setDnsResolverSampleValidityDuration
import android.net.ConnectivitySettingsManager.setDnsResolverSuccessThresholdPercent
import android.net.ConnectivitySettingsManager.setGlobalProxy
import android.net.ConnectivitySettingsManager.setMobileDataActivityTimeout
import android.net.ConnectivitySettingsManager.setMobileDataAlwaysOn
import android.net.ConnectivitySettingsManager.setNetworkAvoidBadWifi
import android.net.ConnectivitySettingsManager.setNetworkMeteredMultipathPreference
import android.net.ConnectivitySettingsManager.setNetworkSwitchNotificationMaximumDailyCount
import android.net.ConnectivitySettingsManager.setNetworkSwitchNotificationRateDuration
import android.net.ConnectivitySettingsManager.setPrivateDnsDefaultMode
import android.net.ConnectivitySettingsManager.setPrivateDnsHostname
import android.net.ConnectivitySettingsManager.setWifiAlwaysRequested
import android.net.ConnectivitySettingsManager.setWifiDataActivityTimeout
import android.net.ConnectivitySettingsManager.getMobileDataPreferredApps
import android.net.ConnectivitySettingsManager.setMobileDataPreferredApps
import android.provider.Settings
import android.test.mock.MockContentResolver
import android.util.Range
import androidx.test.filters.SmallTest
import androidx.test.runner.AndroidJUnit4
import com.android.internal.util.test.FakeSettingsProvider
import junit.framework.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mockito.doReturn
import org.mockito.Mockito.mock
import java.time.Duration
import kotlin.test.assertFailsWith

/**
 * Tests for [ConnectivitySettingsManager].
 *
 * Build, install and run with:
 * atest android.net.ConnectivitySettingsManagerTest
 */
@RunWith(AndroidJUnit4::class)
@SmallTest
class ConnectivitySettingsManagerTest {
    private val resolver = MockContentResolver().apply {
        addProvider(Settings.AUTHORITY, FakeSettingsProvider()) }
    private val context = mock(Context::class.java).also {
        doReturn(resolver).`when`(it).contentResolver
    }

    private val defaultDuration = Duration.ofSeconds(0L)

    @Test
    fun testMobileDataActivityTimeout() {
        var timeout = 5L
        Settings.Global.putInt(resolver, DATA_ACTIVITY_TIMEOUT_MOBILE, timeout.toInt())
        assertEquals(timeout, getMobileDataActivityTimeout(context, defaultDuration).seconds)

        timeout = 10L
        setMobileDataActivityTimeout(context, Duration.ofSeconds(timeout))
        assertEquals(timeout, getMobileDataActivityTimeout(context, defaultDuration).seconds)
    }

    @Test
    fun testWifiDataActivityTimeout() {
        var timeout = 5L
        Settings.Global.putInt(resolver, DATA_ACTIVITY_TIMEOUT_WIFI, timeout.toInt())
        assertEquals(timeout, getWifiDataActivityTimeout(context, defaultDuration).seconds)

        timeout = 10L
        setWifiDataActivityTimeout(context, Duration.ofSeconds(timeout))
        assertEquals(timeout, getWifiDataActivityTimeout(context, defaultDuration).seconds)
    }

    @Test
    fun testDnsResolverSampleValidityDuration() {
        var duration = 5L
        Settings.Global.putInt(resolver, DNS_RESOLVER_SAMPLE_VALIDITY_SECONDS, duration.toInt())
        assertEquals(duration,
                getDnsResolverSampleValidityDuration(context, defaultDuration).seconds)

        duration = 10L
        setDnsResolverSampleValidityDuration(context, Duration.ofSeconds(duration))
        assertEquals(duration,
                getDnsResolverSampleValidityDuration(context, defaultDuration).seconds)

        assertFailsWith<IllegalArgumentException>("Expect fail but argument accepted.") {
            setDnsResolverSampleValidityDuration(context, Duration.ofSeconds(-1L)) }
    }

    @Test
    fun testDnsResolverSuccessThresholdPercent() {
        var percent = 5
        Settings.Global.putInt(resolver, DNS_RESOLVER_SUCCESS_THRESHOLD_PERCENT, percent)
        assertEquals(percent, getDnsResolverSuccessThresholdPercent(context, 0 /* def */))

        percent = 10
        setDnsResolverSuccessThresholdPercent(context, percent)
        assertEquals(percent, getDnsResolverSuccessThresholdPercent(context, 0 /* def */))

        assertFailsWith<IllegalArgumentException>("Expect fail but argument accepted.") {
            setDnsResolverSuccessThresholdPercent(context, -1) }
        assertFailsWith<IllegalArgumentException>("Expect fail but argument accepted.") {
            setDnsResolverSuccessThresholdPercent(context, 120) }
    }

    @Test
    fun testDnsResolverSampleRanges() {
        var min = 1
        var max = 63
        Settings.Global.putInt(resolver, DNS_RESOLVER_MIN_SAMPLES, min)
        Settings.Global.putInt(resolver, DNS_RESOLVER_MAX_SAMPLES, max)

        var range = getDnsResolverSampleRanges(context)
        assertEquals(min, range.lower)
        assertEquals(max, range.upper)

        min = 2
        max = 62
        setDnsResolverSampleRanges(context, Range(min, max))
        range = getDnsResolverSampleRanges(context)
        assertEquals(min, range.lower)
        assertEquals(max, range.upper)

        assertFailsWith<IllegalArgumentException>("Expect fail but argument accepted.") {
            setDnsResolverSampleRanges(context, Range(-1, 62)) }
        assertFailsWith<IllegalArgumentException>("Expect fail but argument accepted.") {
            setDnsResolverSampleRanges(context, Range(2, 65)) }
    }

    @Test
    fun testNetworkSwitchNotificationMaximumDailyCount() {
        var count = 5
        Settings.Global.putInt(resolver, NETWORK_SWITCH_NOTIFICATION_DAILY_LIMIT, count)
        assertEquals(count, getNetworkSwitchNotificationMaximumDailyCount(context, 0 /* def */))

        count = 15
        setNetworkSwitchNotificationMaximumDailyCount(context, count)
        assertEquals(count, getNetworkSwitchNotificationMaximumDailyCount(context, 0 /* def */))

        assertFailsWith<IllegalArgumentException>("Expect fail but argument accepted.") {
            setNetworkSwitchNotificationMaximumDailyCount(context, -1) }
    }

    @Test
    fun testNetworkSwitchNotificationRateDuration() {
        var duration = 5L
        Settings.Global.putInt(
                resolver, NETWORK_SWITCH_NOTIFICATION_RATE_LIMIT_MILLIS, duration.toInt())
        assertEquals(duration,
                getNetworkSwitchNotificationRateDuration(context, defaultDuration).toMillis())

        duration = 10L
        setNetworkSwitchNotificationRateDuration(context, Duration.ofMillis(duration))
        assertEquals(duration,
                getNetworkSwitchNotificationRateDuration(context, defaultDuration).toMillis())

        assertFailsWith<IllegalArgumentException>("Expect fail but argument accepted.") {
            setNetworkSwitchNotificationRateDuration(context, Duration.ofMillis(-1L)) }
    }

    @Test
    fun testCaptivePortalHttpUrl() {
        var httpUrl = "http://test.com"
        Settings.Global.putString(resolver, CAPTIVE_PORTAL_HTTP_URL, httpUrl)
        assertEquals(httpUrl, getCaptivePortalHttpUrl(context))

        httpUrl = "http://foo.com"
        setCaptivePortalHttpUrl(context, httpUrl)
        assertEquals(httpUrl, getCaptivePortalHttpUrl(context))
    }

    @Test
    fun testCaptivePortalMode() {
        var mode = CAPTIVE_PORTAL_MODE_AVOID
        Settings.Global.putInt(resolver, CAPTIVE_PORTAL_MODE, mode)
        assertEquals(mode, getCaptivePortalMode(context, 0 /* def */))

        mode = CAPTIVE_PORTAL_MODE_PROMPT
        setCaptivePortalMode(context, mode)
        assertEquals(mode, getCaptivePortalMode(context, 0 /* def */))

        assertFailsWith<IllegalArgumentException>("Expect fail but argument accepted.") {
            setCaptivePortalMode(context, 5 /* mode */) }
    }

    @Test
    fun testGlobalProxy() {
        clearGlobalProxy(context)
        assertEquals(null, getGlobalProxy(context))

        var pacFileUrl = "https://test.example.com"
        Settings.Global.putString(resolver, GLOBAL_HTTP_PROXY_PAC, pacFileUrl)

        var proxyInfo = ProxyInfo.buildPacProxy(Uri.parse(pacFileUrl))
        assertEquals(proxyInfo, getGlobalProxy(context))

        var host = "test.example.com"
        var port = 5566
        var exclusionList = ArrayList<String>()
        exclusionList.add("localhost")
        exclusionList.add("*.exclusion.com")
        Settings.Global.putString(resolver, GLOBAL_HTTP_PROXY_PAC, "" /* value */)
        Settings.Global.putString(resolver, GLOBAL_HTTP_PROXY_HOST, host)
        Settings.Global.putInt(resolver, GLOBAL_HTTP_PROXY_PORT, port)
        Settings.Global.putString(resolver, GLOBAL_HTTP_PROXY_EXCLUSION_LIST,
                exclusionList.joinToString(separator = ","))
        proxyInfo = ProxyInfo.buildDirectProxy(host, port, exclusionList)
        assertEquals(proxyInfo, getGlobalProxy(context))

        host = "test.google.com"
        port = 7788
        exclusionList.remove("localhost")
        exclusionList.add("*.test.com")
        proxyInfo = ProxyInfo.buildDirectProxy(host, port, exclusionList)
        setGlobalProxy(context, proxyInfo)
        assertEquals(proxyInfo, getGlobalProxy(context))

        pacFileUrl = "https://test.foo.com"
        proxyInfo = ProxyInfo.buildPacProxy(Uri.parse(pacFileUrl))
        setGlobalProxy(context, proxyInfo)
        assertEquals(proxyInfo, getGlobalProxy(context))

        clearGlobalProxy(context)
        assertEquals(null, getGlobalProxy(context))
    }

    @Test
    fun testPrivateDnsHostname() {
        var hostname = "private.dns.google.com"
        Settings.Global.putString(resolver, PRIVATE_DNS_SPECIFIER, hostname)
        assertEquals(hostname, getPrivateDnsHostname(context))

        hostname = "private.dns.foo.com"
        setPrivateDnsHostname(context, hostname)
        assertEquals(hostname, getPrivateDnsHostname(context))
    }

    @Test
    fun testPrivateDnsDefaultMode() {
        var mode = ConnectivityManager.PRIVATE_DNS_MODE_OPPORTUNISTIC
        Settings.Global.putString(resolver, PRIVATE_DNS_DEFAULT_MODE, mode)
        assertEquals(mode, getPrivateDnsDefaultMode(context))

        mode = ConnectivityManager.PRIVATE_DNS_MODE_OFF
        setPrivateDnsDefaultMode(context, mode)
        assertEquals(mode, getPrivateDnsDefaultMode(context))

        assertFailsWith<IllegalArgumentException>("Expect fail but argument accepted.") {
            setPrivateDnsDefaultMode(context, "abc") }
    }

    @Test
    fun testConnectivityKeepPendingIntentDuration() {
        var duration = 5L
        Settings.Secure.putInt(
                resolver, CONNECTIVITY_RELEASE_PENDING_INTENT_DELAY_MS, duration.toInt())
        assertEquals(duration,
                getConnectivityKeepPendingIntentDuration(context, defaultDuration).toMillis())

        duration = 10L
        setConnectivityKeepPendingIntentDuration(context, Duration.ofMillis(duration))
        assertEquals(duration,
                getConnectivityKeepPendingIntentDuration(context, defaultDuration).toMillis())

        assertFailsWith<IllegalArgumentException>("Expect fail but argument accepted.") {
            setConnectivityKeepPendingIntentDuration(context, Duration.ofMillis(-1L)) }
    }

    @Test
    fun testMobileDataAlwaysOn() {
        var enable = false
        Settings.Global.putInt(resolver, MOBILE_DATA_ALWAYS_ON, if (enable) 1 else 0)
        assertEquals(enable, getMobileDataAlwaysOn(context, true /* def */))

        enable = true
        setMobileDataAlwaysOn(context, enable)
        assertEquals(enable, getMobileDataAlwaysOn(context, false /* def */))
    }

    @Test
    fun testWifiAlwaysRequested() {
        var enable = false
        Settings.Global.putInt(resolver, WIFI_ALWAYS_REQUESTED, if (enable) 1 else 0)
        assertEquals(enable, getWifiAlwaysRequested(context, true /* def */))

        enable = true
        setWifiAlwaysRequested(context, enable)
        assertEquals(enable, getWifiAlwaysRequested(context, false /* def */))
    }

    @Test
    fun testNetworkAvoidBadWifi() {
        Settings.Global.putString(resolver, NETWORK_AVOID_BAD_WIFI, null /* value */)
        assertEquals(NETWORK_AVOID_BAD_WIFI_PROMPT, getNetworkAvoidBadWifi(context))

        setNetworkAvoidBadWifi(context, NETWORK_AVOID_BAD_WIFI_AVOID)
        assertEquals(NETWORK_AVOID_BAD_WIFI_AVOID, getNetworkAvoidBadWifi(context))

        assertFailsWith<IllegalArgumentException>("Expect fail but argument accepted.") {
            setNetworkAvoidBadWifi(context, 5 /* value */) }
    }

    @Test
    fun testNetworkMeteredMultipathPreference() {
        var preference = ConnectivityManager.MULTIPATH_PREFERENCE_UNMETERED.toString()
        Settings.Global.putString(resolver, NETWORK_METERED_MULTIPATH_PREFERENCE, preference)
        assertEquals(preference, getNetworkMeteredMultipathPreference(context))

        preference = ConnectivityManager.MULTIPATH_PREFERENCE_HANDOVER.toString()
        setNetworkMeteredMultipathPreference(context, preference)
        assertEquals(preference, getNetworkMeteredMultipathPreference(context))

        assertFailsWith<IllegalArgumentException>("Expect fail but argument accepted.") {
            setNetworkMeteredMultipathPreference(context, "abc") }
    }

    @Test
    fun testMobileDataPreferredApps() {
        var apps = "com.android.test"
        Settings.Secure.putString(resolver, MOBILE_DATA_PREFERRED_APPS, apps)
        assertEquals(apps, getMobileDataPreferredApps(context))

        apps = "com.android.foo.bar"
        setMobileDataPreferredApps(context, apps)
        assertEquals(apps, getMobileDataPreferredApps(context))
    }
}
