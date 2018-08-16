/*
 * Copyright (C) 2011 The Android Open Source Project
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

package com.android.server.connectivity;

import android.content.Context;
import android.net.IpSecAlgorithm;
import android.net.IpSecManager;
import android.net.IpSecTransform;
import android.net.LinkAddress;
import android.system.Os;
import android.util.Log;

import java.io.FileDescriptor;
import java.io.IOException;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.Socket;
import java.util.Arrays;
import java.util.concurrent.atomic.AtomicInteger;

/** @hide */
public abstract class TunnelKeyingService {
    private static final String TAG = "TunnelKeyingService";

    protected final Context mContext;
    protected final IpSecManager mISM;
    protected final InetAddress mLocalAddr;
    protected final InetAddress mRemoteAddr;
    protected final TunnelKeyingCallbacks mCallbacks;

    // Resources to track
    protected IpSecManager.UdpEncapsulationSocket mEncapSocket;
    protected IpSecManager.SecurityParameterIndex mSpiIn;
    protected IpSecManager.SecurityParameterIndex mSpiOut;
    protected IpSecTransform mTransformIn;
    protected IpSecTransform mTransformOut;

    public TunnelKeyingService(
            Context context,
            InetAddress local,
            InetAddress remote,
            TunnelKeyingCallbacks callbacks) {
        mContext = context;
        mISM = (IpSecManager) mContext.getSystemService(Context.IPSEC_SERVICE);
        mLocalAddr = local;
        mRemoteAddr = remote;
        mCallbacks = callbacks;
    }

    public abstract void openKeyingSession() throws Exception;

    public abstract void closeKeyingSession();

    public static interface TunnelKeyingCallbacks {
        void applyTransform(int direction, IpSecTransform transform) throws IOException;

        void addLinkAddress(LinkAddress linkAddr) throws IOException;
    }

    // TODO: REMOVE ME - TESTING WITHOUT IKE
    public static class TestTunnelKeyingService extends TunnelKeyingService {
        private static final String TAG = "TestTunnelKeyingService";

        private static final int DATA_BUFFER_LEN = 4096;
        private static final int SOCK_TIMEOUT = 5000;
        private static final int TEST_SPI = 0x1235;
        private final byte[] KEY = {
            0x12, 0x34, 0x56, 0x78, 0x12, 0x34, 0x56, 0x78,
            0x12, 0x34, 0x56, 0x78, 0x12, 0x34, 0x56, 0x78,
            0x12, 0x34, 0x56, 0x78, 0x12, 0x34, 0x56, 0x78,
            0x12, 0x34, 0x56, 0x78, 0x12, 0x34, 0x56, 0x78
        };
        private static final LinkAddress LOCAL_INNER_ADDR = new LinkAddress("192.168.1.2/24");

        private Socket mNegotiationSocket;
        private volatile boolean mEnableUdpKeepalive = true;

        public TestTunnelKeyingService(
                Context context,
                InetAddress local,
                InetAddress remote,
                TunnelKeyingCallbacks callbacks) {
            super(context, local, remote, callbacks);
        }

        private void maybeSetupIpv4UdpEncap() throws Exception {
            if (mRemoteAddr instanceof Inet4Address) {
                mEncapSocket = mISM.openUdpEncapsulationSocket();

                // Get what remote end sees as our encap port
                Os.sendto(
                        mEncapSocket.getFileDescriptor(),
                        new byte[] {0, 0, 0, 0},
                        0,
                        4,
                        0,
                        mRemoteAddr,
                        4500);
                byte[] response = receive(mEncapSocket.getFileDescriptor());
                response = Arrays.copyOfRange(response, 4, response.length);
                int encapPort = Integer.valueOf(new String(response).trim());

                // Tell remote to use the specified encap port
                String message = "set udp_encap_port " + encapPort;
                mNegotiationSocket.getOutputStream().write(message.getBytes());

                // Ensure we get a response
                receive(mNegotiationSocket);

                // Start udp keep-alive
                new Thread(() -> {
                        while (mEnableUdpKeepalive) {
                            try {
                                Os.sendto(
                                        mEncapSocket.getFileDescriptor(),
                                        new byte[] {
                                            0, 0, 0, 0
                                        }, // UDP-encap IKE bypass header
                                        0,
                                        4,
                                        0,
                                        mRemoteAddr,
                                        4500);
                                receive(mEncapSocket.getFileDescriptor());
                                Thread.sleep(10000L);

                            } catch (Exception ignored) {
                            }
                        }
                    }
                ).start();
            }
        }

        @Override
        public void openKeyingSession() throws Exception {
            mNegotiationSocket = new Socket(mRemoteAddr, 8080);
            mNegotiationSocket.setSoTimeout(SOCK_TIMEOUT);

            // Setup encap as needed
            maybeSetupIpv4UdpEncap();

            // Signal server to set up tunnel
            mNegotiationSocket.getOutputStream().write("add ipsec_mode_tunnel".getBytes());
            receive(mNegotiationSocket);

            // Build transforms
            mSpiIn = mISM.allocateSecurityParameterIndex(mLocalAddr, 0x1235);
            mSpiOut = mISM.allocateSecurityParameterIndex(mRemoteAddr, 0x1235);

            mTransformIn =
                    getBuilderWithTestAlgorithms(mEncapSocket)
                            .buildTunnelModeTransform(mRemoteAddr, mSpiIn);
            mTransformOut =
                    getBuilderWithTestAlgorithms(mEncapSocket)
                            .buildTunnelModeTransform(mLocalAddr, mSpiOut);

            // Return transforms via callback
            mCallbacks.applyTransform(IpSecManager.DIRECTION_IN, mTransformIn);
            mCallbacks.applyTransform(IpSecManager.DIRECTION_OUT, mTransformOut);
            mCallbacks.addLinkAddress(LOCAL_INNER_ADDR);
        }

        private IpSecTransform.Builder getBuilderWithTestAlgorithms(
                IpSecManager.UdpEncapsulationSocket encapSocket) {
            IpSecTransform.Builder builder =
                    new IpSecTransform.Builder(mContext)
                            .setEncryption(new IpSecAlgorithm(IpSecAlgorithm.CRYPT_AES_CBC, KEY))
                            .setAuthentication(
                                    new IpSecAlgorithm(IpSecAlgorithm.AUTH_HMAC_SHA256, KEY, 256));
            if (encapSocket != null) {
                builder.setIpv4Encapsulation(encapSocket, 4500);
            }
            return builder;
        }

        private byte[] receive(Socket socket) throws Exception {
            byte[] in = new byte[DATA_BUFFER_LEN];
            int bytesRead = socket.getInputStream().read(in);
            return Arrays.copyOfRange(in, 0, bytesRead);
        }

        // Because we can't set timeouts on FD style sockets...
        private byte[] receive(FileDescriptor fd) throws Exception {
            byte[] in = new byte[DATA_BUFFER_LEN];
            AtomicInteger bytesRead = new AtomicInteger(-1);

            Thread readSockThread =
                    new Thread(
                            () -> {
                                long startTime = System.currentTimeMillis();
                                while (bytesRead.get() < 0
                                        && System.currentTimeMillis() < startTime + SOCK_TIMEOUT) {
                                    try {
                                        bytesRead.set(
                                                Os.recvfrom(fd, in, 0, DATA_BUFFER_LEN, 0, null));
                                    } catch (Exception e) {
                                        Log.e(TAG, "Error encountered reading from socket", e);
                                    }
                                }
                            });

            readSockThread.start();
            readSockThread.join(SOCK_TIMEOUT);

            if (bytesRead.get() < 0) {
                throw new IOException("No data received from socket");
            }

            return Arrays.copyOfRange(in, 0, bytesRead.get());
        }

        @Override
        public void closeKeyingSession() {
            // Kill keepalive thread if it is running
            mEnableUdpKeepalive = false;

            releaseIfNotNull(mSpiIn);
            releaseIfNotNull(mSpiOut);
            releaseIfNotNull(mTransformIn);
            releaseIfNotNull(mTransformOut);
            releaseIfNotNull(mEncapSocket);
            releaseIfNotNull(mNegotiationSocket);
        }

        private void releaseIfNotNull(AutoCloseable obj) {
            if (obj != null) {
                try {
                    obj.close();
                } catch (Exception e) {
                    Log.e(TAG, "Exception encounted while trying to release resource", e);
                }
            }
        }
    }
}
