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
 * limitations under the License
 */

package com.android.server.net.integrationtests

import android.content.ComponentName
import android.content.Context
import android.content.Context.BIND_AUTO_CREATE
import android.content.Context.BIND_IMPORTANT
import android.content.Intent
import android.content.ServiceConnection
import android.net.ConnectivityManager
import android.net.IDnsResolver
import android.net.INetd
import android.net.INetworkPolicyManager
import android.net.INetworkStatsService
import android.net.LinkProperties
import android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET
import android.net.NetworkCapabilities.NET_CAPABILITY_VALIDATED
import android.net.NetworkCapabilities.TRANSPORT_CELLULAR
import android.net.NetworkRequest
import android.net.NetworkStackClient
import android.net.TestNetworkStackClient
import android.net.metrics.IpConnectivityLog
import android.os.ConditionVariable
import android.os.IBinder
import android.os.INetworkManagementService
import android.os.Looper
import android.testing.TestableContext
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.android.server.LocalServices
import com.android.server.WrappedConnectivityService
import com.android.server.WrappedNetworkAgent
import com.android.server.connectivity.DefaultNetworkMetrics
import com.android.server.connectivity.IpConnectivityMetrics
import com.android.server.net.NetworkPolicyManagerInternal
import com.android.server.net.integrationtests.HttpResponse.RequestInfo
import org.junit.After
import org.junit.Before
import org.junit.BeforeClass
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.ArgumentMatchers.anyBoolean
import org.mockito.ArgumentMatchers.eq
import org.mockito.Mock
import org.mockito.Mockito.any
import org.mockito.Mockito.doNothing
import org.mockito.Mockito.doReturn
import org.mockito.Mockito.mock
import org.mockito.Mockito.timeout
import org.mockito.Mockito.verify
import org.mockito.MockitoAnnotations
import org.mockito.Spy
import kotlin.test.assertTrue
import kotlin.test.fail

const val TEST_TIMEOUT_MS = 5_000L

@RunWith(AndroidJUnit4::class)
class ConnectivityServiceIntegrationTest {
    @Mock
    private lateinit var mNetManager: INetworkManagementService
    @Mock
    private lateinit var mStatsService: INetworkStatsService
    @Mock
    private lateinit var mPolicyManager: INetworkPolicyManager
    @Mock
    private lateinit var mLog: IpConnectivityLog
    @Mock
    private lateinit var mNetd: INetd
    @Mock
    private lateinit var mDnsResolver: IDnsResolver
    @Mock
    private lateinit var mMetricsLogger: IpConnectivityMetrics.Logger
    @Mock
    private lateinit var mDefaultMetrics: DefaultNetworkMetrics
    @Spy
    private var mNetworkStackClient = TestNetworkStackClient(sRealContext)

    @Spy
    private var mContext = TestableContext(sRealContext)

    private lateinit var mService: MockConnectivityService
    private lateinit var mCm: ConnectivityManager

    companion object {
        private val sRealContext = InstrumentationRegistry.getInstrumentation().getContext()
        private lateinit var sNsInstrumentation: INetworkStackInstrumentation
        private val sBindingCondition = ConditionVariable(false)

        private class InstrumentationServiceConnection : ServiceConnection {
            override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
                Log.i("TestNetworkStack", "Service connected")
                try {
                    if (service == null) fail("Error binding to NetworkStack instrumentation")
                    sNsInstrumentation = INetworkStackInstrumentation.Stub.asInterface(service)
                } finally {
                    sBindingCondition.open()
                }
            }

            override fun onServiceDisconnected(name: ComponentName?) = Unit
        }

        @BeforeClass
        @JvmStatic
        fun setUpClass() {
            val intent = Intent(sRealContext, TestNetworkStackService::class.java)
            intent.action = TestNetworkStackService.INSTRUMENTATION_ACTION
            assertTrue(sRealContext.bindService(intent, InstrumentationServiceConnection(),
                    BIND_AUTO_CREATE or BIND_IMPORTANT),
                    "Error binding to instrumentation service")
            assertTrue(sBindingCondition.block(TEST_TIMEOUT_MS),
                    "Timed out binding to instrumentation service after $TEST_TIMEOUT_MS ms")
        }
    }

    private inner class MockConnectivityService : WrappedConnectivityService(mContext, mNetManager,
            mStatsService, mPolicyManager, mLog, mNetd, mDnsResolver) {
        override fun getNetworkStack(): NetworkStackClient {
            return mNetworkStackClient
        }

        override fun metricsLogger(): IpConnectivityMetrics.Logger {
            return mMetricsLogger
        }
    }

    @Before
    fun setUp() {
        MockitoAnnotations.initMocks(this)
        doReturn(mDefaultMetrics).`when`(mMetricsLogger).defaultNetworkMetrics()
        doNothing().`when`(mContext).sendStickyBroadcastAsUser(any(), any(), any())

        mNetworkStackClient.init()
        mNetworkStackClient.start(sRealContext)

        LocalServices.removeServiceForTest(NetworkPolicyManagerInternal::class.java)
        LocalServices.addService(NetworkPolicyManagerInternal::class.java,
                mock(NetworkPolicyManagerInternal::class.java))

        // A looper is required for DataConnectionStats -> PhoneStateListener
        Looper.prepare()
        mService = MockConnectivityService()
        mCm = ConnectivityManager(mContext, mService)
        mContext.addMockSystemService(Context.CONNECTIVITY_SERVICE, mCm)

        mService.systemReady()
    }

    @After
    fun tearDown() {
        sNsInstrumentation.clearAllState()
    }

    @Test
    fun validationTest() {
        // TODO: refactor with new test callback API
        val request = NetworkRequest.Builder()
                .clearCapabilities()
                .addCapability(NET_CAPABILITY_INTERNET)
                .addCapability(NET_CAPABILITY_VALIDATED)
                .build()
        val testCallback = mock(ConnectivityManager.NetworkCallback::class.java)
        mCm.registerNetworkCallback(request, testCallback)
        sNsInstrumentation.queueHttpResponse(1, HttpResponse(
                RequestInfo("http://test.android.com", bypassPrivateDnsRequest = true),
                responseCode = 204, contentLength = 42, redirectUrl = null))
        sNsInstrumentation.queueHttpResponse(2, HttpResponse(
                RequestInfo("https://secure.test.android.com", bypassPrivateDnsRequest = true),
                responseCode = 204, contentLength = 42, redirectUrl = null))

        val na = WrappedNetworkAgent(TRANSPORT_CELLULAR, LinkProperties(), mContext)
        mNetworkStackClient.verifyNetworkMonitorCreated(na.network, TEST_TIMEOUT_MS)

        na.addCapability(NET_CAPABILITY_INTERNET)
        na.connect()
        verify(testCallback, timeout(TEST_TIMEOUT_MS)).onAvailable(eq(na.network),
                any(), any(), anyBoolean())
    }
}