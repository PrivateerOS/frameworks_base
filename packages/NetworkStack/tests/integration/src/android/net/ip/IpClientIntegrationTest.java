/*
 * Copyright (C) 2018 The Android Open Source Project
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

package android.net.ip;

import static org.junit.Assert.assertNotNull;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import android.app.AlarmManager;
import android.content.ContentResolver;
import android.content.Context;
import android.content.res.Resources;
import android.net.ConnectivityManager;
import android.net.INetd;
import android.net.MacAddress;
import android.net.NetworkStackIpMemoryStore;
import android.net.TestNetworkInterface;
import android.net.TestNetworkManager;
import android.net.shared.ProvisioningConfiguration;
import android.net.util.InterfaceParams;
import android.os.IBinder;
import android.os.ParcelFileDescriptor;
import android.util.Log;

import androidx.test.InstrumentationRegistry;
import androidx.test.filters.SmallTest;
import androidx.test.runner.AndroidJUnit4;

import com.android.internal.R;
import com.android.server.NetworkObserver;
import com.android.server.NetworkObserverRegistry;
import com.android.server.NetworkStackService;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.io.FileInputStream;
import java.io.IOException;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;

/**
 * Tests for IpClient.
 */
@RunWith(AndroidJUnit4.class)
@SmallTest
public class IpClientIntegrationTest {
    private static final int DEFAULT_AVOIDBADWIFI_CONFIG_VALUE = 1;
    private static final String TAG = "IpClientIntegrationTest";
    private static final boolean DBG = true;

    private static final String VALID = "VALID";
    private static final String INVALID = "INVALID";
    private static final String TEST_IFNAME = "test_wlan0";
    private static final int TEST_IFINDEX = 1001;
    // See RFC 7042#section-2.1.2 for EUI-48 documentation values.
    private static final MacAddress TEST_MAC = MacAddress.fromString("00:00:5E:00:53:01");
    private static final int TEST_TIMEOUT_MS = 400;
    private static final String TEST_L2KEY = "some l2key";
    private static final String TEST_GROUPHINT = "some grouphint";

    private static final byte DHCP_MESSAGE_DISCOVERY = 0x01;
    private static final int DHCP_MESSAGE_TYPE_OFFSET = 43;

    private static final byte DHCP_MESSAGE_TYPE_DISCOVER = 1;
    private static final byte DHCP_MESSAGE_TYPE_OFFER = 2;
    private static final byte DHCP_MESSAGE_TYPE_REQUEST = 3;
    private static final byte DHCP_MESSAGE_TYPE_DECLINE = 4;
    private static final byte DHCP_MESSAGE_TYPE_ACK = 5;
    private static final byte DHCP_MESSAGE_TYPE_NAK = 6;
    private static final byte DHCP_MESSAGE_TYPE_RELEASE = 7;
    private static final byte DHCP_MESSAGE_TYPE_INFORM = 8;

    private static final Inet4Address SERVER_ADDR = v4Address("192.0.2.1");
    private static final Inet4Address CLIENT_ADDR = v4Address("192.0.2.234");
    private static final short MTU = 1500;

    @Mock private Context mContext;
    @Mock private ConnectivityManager mCm;
    @Mock private NetworkObserverRegistry mObserverRegistry;
    @Mock private INetd mNetd;
    @Mock private Resources mResources;
    @Mock private IIpClientCallbacks mCb;
    @Mock private AlarmManager mAlarm;
    @Mock private IpClient.Dependencies mDependencies;
    @Mock private ContentResolver mContentResolver;
    @Mock private NetworkStackService.NetworkStackServiceManager mNetworkStackServiceManager;
    @Mock private NetworkStackIpMemoryStore mIpMemoryStore;
    @Mock private InterfaceParams mInterfaceParams;

    private NetworkObserver mObserver;
    private InterfaceParams mIfParams;
    private TestNetworkInterface mIface;
    private String mIfaceName;
    private ParcelFileDescriptor mTapFd;
    private Thread mReceiveThread;

    public static final byte[] ETHER_BROADCAST = new byte[] {
        (byte) 0xff, (byte) 0xff, (byte) 0xff,
        (byte) 0xff, (byte) 0xff, (byte) 0xff,
    };

    public static final byte[] ETHER_SERVER_MAC = new byte[] {
        (byte) 0x01, (byte) 0x02, (byte) 0x03,
        (byte) 0x04, (byte) 0x05, (byte) 0x06,
    };

    // TODO: get MAC from API not hardcode
    public static final byte[] ETHER_TAP_MAC = new byte[] {
        (byte) 0x76, (byte) 0x0B, (byte) 0xF4,
        (byte) 0x63, (byte) 0xCE, (byte) 0x17,
    };

    private static final int DATA_BUFFER_LEN = 4096;

    @Before
    public void setUp() throws Exception {
        MockitoAnnotations.initMocks(this);

        when(mContext.getSystemService(eq(Context.ALARM_SERVICE))).thenReturn(mAlarm);
        when(mContext.getSystemService(eq(ConnectivityManager.class))).thenReturn(mCm);
        when(mContext.getResources()).thenReturn(mResources);
        when(mDependencies.getNetd(any())).thenReturn(mNetd);
        when(mResources.getInteger(R.integer.config_networkAvoidBadWifi))
                .thenReturn(DEFAULT_AVOIDBADWIFI_CONFIG_VALUE);
        when(mContext.getContentResolver()).thenReturn(mContentResolver);
        when(mDependencies.getInterfaceParams(any())).thenReturn(mInterfaceParams);

        mIfParams = null;
    }

    private final static char[] hexArray = "0123456789ABCDEF".toCharArray();
    private static String bytesToHex(byte[] bytes) {
    char[] hexChars = new char[bytes.length * 2];
        for (int j = 0; j < bytes.length; j++) {
            int v = bytes[j] & 0xFF;
            hexChars[j * 2] = hexArray[v >>> 4];
            hexChars[j * 2 + 1] = hexArray[v & 0x0F];
        }
        return new String(hexChars);
    }

    private void replyDhcpOffer(final int transId) {
        final int leaseTimeSecs = 7200; // 2h
        final int renewalTime = (int) (Integer.toUnsignedLong(leaseTimeSecs) / 2);
        final int rebindingTime = (int) (Integer.toUnsignedLong(leaseTimeSecs) * 875 / 1000);

        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        bos.write(new byte[] {
             // Ethernet header.
            (byte) 0x76, (byte) 0x0B, (byte) 0xF4, (byte) 0x63, (byte) 0xCE, (byte) 0x17,
            (byte) 0xda, (byte) 0x01, (byte) 0x19, (byte) 0x5b, (byte) 0xb1, (byte) 0x7a,
            (byte) 0x08, (byte) 0x00,
        });

        bos.write(new byte[] {
            // IP header.
            (byte) 0x45, (byte) 0x10, (byte) 0x01, (byte) 0x56,
            (byte) 0x00, (byte) 0x00, (byte) 0x40, (byte) 0x00,
            (byte) 0x40, (byte) 0x11, (byte) 0x39, (byte) 0x88,
            (byte) 0x00, (byte) 0x00, (byte) 0x00, (byte) 0x00,
            (byte) 0xff, (byte) 0xff, (byte) 0xff, (byte) 0xff,
        });

        bos.write(new byte[] {
            // UDP header.
            (byte) 0x00, (byte) 0x44, (byte) 0x00, (byte) 0x43,
            (byte) 0x01, (byte) 0x42, (byte) 0x6a, (byte) 0x4a,
        });

        bos.write(new byte[] {
            // BOOTP header
            (byte) 0x02, (byte) 0x01, (byte) 0x06, (byte) 0x00,
            (byte) 0xde, (byte) 0xad, (byte) 0xbe, (byte) 0xef,
            (byte) 0x00, (byte) 0x00, (byte) 0x00, (byte) 0x00,
            // ciaddr
            (byte) 0x00, (byte) 0x00, (byte) 0x00, (byte) 0x00,
        });
        // yiaddr
        bos.write(CLIENT_ADDR.getAddress());
        // siaddr
        bos.write(SERVER_ADDR.getAddress());
        // giaddr
        bos.write(INADDR_ANY.getAddress());
        // chaddr
        bos.write(ETHER_TAP_MAC);

        // Padding
        bos.write(new byte[202]);

        // Options
        bos.write(new byte[]{
                // Magic cookie 0x63825363.
                (byte) 0x63, (byte) 0x82, (byte) 0x53, (byte) 0x63,
                // Message type OFFER.
                (byte) 0x35, (byte) 0x01, (byte) 0x02,
        });
        // Server ID
        bos.write(new byte[] { (byte) 0x36, (byte) 0x04 });
        bos.write(SERVER_ADDR.getAddress());
        // Lease time
        bos.write(new byte[] { (byte) 0x33, (byte) 0x04 });
        bos.write(intToByteArray(leaseTimeSecs));
        if (leaseTimeSecs != INFINITE_LEASE) {
            // Renewal time
            bos.write(new byte[]{(byte) 0x3a, (byte) 0x04});
            bos.write(intToByteArray(renewalTime));
            // Rebinding time
            bos.write(new byte[]{(byte) 0x3b, (byte) 0x04});
            bos.write(intToByteArray(rebindingTime));
        }
        // Subnet mask
        bos.write(new byte[] { (byte) 0x01, (byte) 0x04 });
        bos.write(NETMASK.getAddress());
        // Broadcast address
        bos.write(new byte[] { (byte) 0x1c, (byte) 0x04 });
        bos.write(BROADCAST_ADDR.getAddress());
        // Router
        bos.write(new byte[] { (byte) 0x03, (byte) 0x04 });
        bos.write(SERVER_ADDR.getAddress());
        // Nameserver
        bos.write(new byte[] { (byte) 0x06, (byte) 0x04 });
        bos.write(SERVER_ADDR.getAddress());
        // Hostname
        if (hostname != null) {
            bos.write(new byte[]{(byte) 0x0c, (byte) hostname.length()});
            bos.write(hostname.getBytes(Charset.forName("US-ASCII")));
        }
        // MTU
        bos.write(new byte[] { (byte) 0x1a, (byte) 0x02 });
        bos.write(shortToByteArray(MTU));
        // End options.
        bos.write(0xff);
    }

    private void replyDhcpAck(final int transId) {

    }

    private void processPacket(byte[] packet) {

    }

    private void startReceiveThread() {
        mReceiveThread = new Thread(
            () -> {
                try {
                    while (true) {
                        byte[] packet = receiveFromTap();
                        if (packet == null) {
                            // Exit once we've hit EOF
                            return;
                        } else if (packet.length > 0) {
                            // Only save packet if we've received any bytes.
                            Log.e(TAG, "received packet: " + packet.length + " " + bytesToHex(packet));
                            processPacket(packet);
                        }
                    }
                } catch (IOException ignored) {
                    // Simply exit this reader thread
                    return;
                }
            });
        mReceiveThread.start();
        Log.e(TAG, "start receiving thread now");
    }

    private byte[] receiveFromTap() throws IOException {
        FileInputStream in = new FileInputStream(mTapFd.getFileDescriptor());
        byte[] inBytes = new byte[DATA_BUFFER_LEN];
        int bytesRead = in.read(inBytes);

        if (bytesRead < 0) {
            return null; // return null for EOF
        } else if (bytesRead >= DATA_BUFFER_LEN) {
            throw new IllegalStateException("Too big packet. Fragmentation unsupported");
        }

        return Arrays.copyOf(inBytes, bytesRead);
    }

    @Test
    public void testIpClientCallbacks() throws Exception {
        /* TODO: make this implement all IIpClientCallbacks or don't use it.
        class TestIpClientCallback implements IIpClientCallbacks {
            IIpClient mIIpClient;
            ConditionVariable mCreatedCv;

            @Override
            public int getInterfaceVersion() {
                return this.VERSION;
            }

            @Override
            public void onIpClientCreated(IIpClient iIpClient) {
                mIIpClient = iIpClient;
                mCreatedCv.open();
            }

            public IIpClient getIIpClient() {
                mCreatedCv.block();
                return mIIpClient;
            }
        }
        */

        // Adopt the shell permission identity to create a test TAP interface.
        InstrumentationRegistry.getInstrumentation().getUiAutomation()
                .adoptShellPermissionIdentity();
        TestNetworkManager tnm = (TestNetworkManager) InstrumentationRegistry.getInstrumentation()
                .getContext().getSystemService(Context.TEST_NETWORK_SERVICE);
        mIface = tnm.createTapInterface();
        mIfaceName = mIface.getInterfaceName();
        mTapFd = mIface.getFileDescriptor();
        startReceiveThread();

        // Drop the identity in order to regain the network stack permissions, which the shell does
        // not have.
        InstrumentationRegistry.getInstrumentation().getUiAutomation()
                .dropShellPermissionIdentity();

        IBinder netdIBinder = (IBinder) InstrumentationRegistry.getInstrumentation()
                .getContext().getSystemService(Context.NETD_SERVICE);
        INetd netd = INetd.Stub.asInterface(netdIBinder);
        when(mContext.getSystemService(eq(Context.NETD_SERVICE))).thenReturn(netdIBinder);
        assertNotNull(netd);

        NetworkObserverRegistry reg = new NetworkObserverRegistry();
        reg.register(netd);
        IpClient ipc = new IpClient(mContext, mIfaceName, mCb, reg, mNetworkStackServiceManager);

        ProvisioningConfiguration config = new ProvisioningConfiguration.Builder()
            .withoutIpReachabilityMonitor()
            .build();

        ipc.startProvisioning(config);
        TimeUnit.SECONDS.sleep(10);
        verify(mCb, times(1)).setNeighborDiscoveryOffload(true);
    }
}
