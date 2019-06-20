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

import android.app.Service
import android.content.Context
import android.content.Intent
import android.net.INetworkMonitorCallbacks
import android.net.Network
import android.net.metrics.IpConnectivityLog
import android.net.util.SharedLog
import android.os.IBinder
import androidx.annotation.GuardedBy
import com.android.networkstack.metrics.DataStallStatsUtils
import com.android.server.NetworkStackService
import com.android.server.NetworkStackService.NetworkMonitorBinder
import com.android.server.connectivity.NetworkMonitor
import com.android.server.net.integrationtests.HttpResponse.RequestInfo
import org.mockito.Mockito.doReturn
import org.mockito.Mockito.mock
import org.mockito.Mockito.spy
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLConnection
import java.util.concurrent.ConcurrentLinkedQueue
import kotlin.test.fail

private const val TEST_NETID = 42

private typealias ResponseQueue = ConcurrentLinkedQueue<HttpResponse>

class TestNetworkStackService : Service() {
    companion object {
        val INSTRUMENTATION_ACTION = TestNetworkStackService::class.qualifiedName +
                ".Instrumentation"
    }

    private val mNetwork = TestNetwork(TEST_NETID, false)
    private val mPrivateDnsBypassNetwork = TestNetwork(TEST_NETID, true)

    @GuardedBy("mHttpResponses")
    private val mHttpResponses = HashMap<Int, ResponseQueue>()

    override fun onBind(intent: Intent): IBinder? {
        if (INSTRUMENTATION_ACTION == intent.action) {
            return NetworkStackInstrumentationConnector().asBinder()
        }
        return TestNetworkStackConnector(makeTestContext())
    }

    private fun makeTestContext(): Context {
        val context = spy(applicationContext)
        doReturn(mock(IBinder::class.java)).`when`(context).getSystemService(Context.NETD_SERVICE)
        return context
    }

    private inner class TestNetwork(netId: Int, private val bypassPrivateDns: Boolean) :
            Network(netId) {
        override fun openConnection(url: URL): URLConnection {
            val requestInfo = RequestInfo(url.toString(), bypassPrivateDns)
            val response = synchronized(mHttpResponses) {
                mHttpResponses.popResponse(requestInfo)
                        ?: fail("No response at front of queues for request: $requestInfo. " +
                                "Queues are: $mHttpResponses")
            }

            val connection = mock(HttpURLConnection::class.java)
            doReturn(response.responseCode).`when`(connection).responseCode
            doReturn(response.contentLength).`when`(connection).contentLengthLong
            doReturn(response.redirectUrl).`when`(connection).getHeaderField("location")
            return connection
        }
    }

    private class ConnectorDeps : NetworkStackService.ConnectorDependencies() {
        override fun checkNetworkStackCallingPermission() = Unit
    }

    private class NetworkMonitorDeps(val privateDnsBypassNetwork: Network) :
            NetworkMonitor.Dependencies() {
        override fun getPrivateDnsBypassNetwork(network: Network?): Network {
            return privateDnsBypassNetwork
        }

        override fun sendNetworkConditionsBroadcast(context: Context, broadcast: Intent) = Unit
    }

    private inner class TestNetworkStackConnector(context: Context) :
            NetworkStackService.NetworkStackConnector(context, ConnectorDeps()) {
        override fun makeNetworkMonitor(
            network: Network,
            name: String?,
            cb: INetworkMonitorCallbacks
        ) {
            val nm = NetworkMonitor(this@TestNetworkStackService, cb, mNetwork,
                    mock(IpConnectivityLog::class.java), mock(SharedLog::class.java),
                    NetworkMonitorDeps(mPrivateDnsBypassNetwork),
                    mock(DataStallStatsUtils::class.java))
            cb.onNetworkMonitorCreated(NetworkMonitorBinder(nm, ConnectorDeps()))
        }
    }

    private inner class NetworkStackInstrumentationConnector : INetworkStackInstrumentation.Stub() {
        override fun clearAllState() {
            synchronized(mHttpResponses) {
                mHttpResponses.clear()
            }
        }

        /**
         * Queue a response to a future HTTP request.
         *
         * <p>Responses can be added to different queues, based on their ID (every new ID passed
         * to this method creates a new queue). When mocking HTTP requests, the first element of
         * each queue will be examined to determine whether the requests matches (as per
         * {@link HttpResponse#matches}). The matching element will be used to mock the response.
         * It is invalid to queue HTTP response that have the same matching criteria (as per
         * {@link HttpResponse.MatchCriteria#equals} in different queues - so there will always
         * be at most one match in one of the queues.
         *
         * <p>The multiple queues design allows mocking queries that may be run in parallel, while
         * still verifying the order of queries when it is known.
         */
        override fun queueHttpResponse(queueId: Int, response: HttpResponse) {
            synchronized(mHttpResponses) {
                mHttpResponses.forEach { (id, otherQueue) ->
                    if (id == queueId) return@forEach
                    val otherResponse = otherQueue.firstOrNull {
                        it.requestInfo == response.requestInfo
                    }
                    if (otherResponse != null) {
                        fail("Queue $id already contains $otherResponse with has the same match" +
                                " criteria as $response")
                    }
                }
                mHttpResponses.computeIfAbsent(queueId) { ResponseQueue() }
                mHttpResponses[queueId]!!.add(response)
            }
        }
    }
}

private fun HashMap<Int, ResponseQueue>.popResponse(criteria: RequestInfo): HttpResponse? {
    values.forEach {
        if (it.peek().requestInfo == criteria) {
            return it.remove()
        }
    }
    return null
}