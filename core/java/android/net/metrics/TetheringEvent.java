/*
 * Copyright (C) 2017 The Android Open Source Project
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

package android.net.metrics;

import android.os.Parcel;
import android.os.Parcelable;
import android.util.IntArray;
import com.android.internal.util.ArrayUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * An event logged at the end of a tethering session.
 * TODO: - should transports be ifname ?
 *       - should error fields be arrays ?
 * {@hide}
 */
public final class TetheringEvent implements Parcelable {

    public static final int ERROR_NONE = 0;

    private static final int[] NO_CLIENTS = {};
    private static final UpstreamLink[] NO_UPSTREAMS = {};

    // The transports of the downstream link as defined by its NetworkCapabilities.
    public long downstreamTransports;
    // Time to provision tethering.
    public long provisioningDurationMs;
    // Total time of the tethering session.
    public long downstreamTotalDurationMs;
    // Any error that happened during provisioning.
    public int provisioningError = ERROR_NONE;
    // The maximum number of simultenaous clients.
    public int maxNumberOfClients;
    // The durations of all downstream client connections.
    public int[] clientSessionDurationsMs = NO_CLIENTS;
    // All the upstreams of this tethering session, in order.
    public UpstreamLink[] upstreams = NO_UPSTREAMS;

    // Preserve public default constructor.
    public TetheringEvent() {
    }

    private TetheringEvent(Parcel in) {
        downstreamTransports = in.readLong();
        provisioningDurationMs = in.readLong();
        downstreamTotalDurationMs = in.readLong();
        provisioningError = in.readInt();
        maxNumberOfClients = in.readInt();
        clientSessionDurationsMs = in.createIntArray();
        upstreams = in.readParcelableArray(null, UpstreamLink.class);
    }

    @Override
    public void writeToParcel(Parcel out, int flags) {
        out.writeLong(downstreamTransports);
        out.writeLong(provisioningDurationMs);
        out.writeLong(downstreamTotalDurationMs);
        out.writeInt(provisioningError);
        out.writeInt(maxNumberOfClients);
        out.writeIntArray(clientSessionDurationsMs);
        out.writeParcelableArray(upstreams, flags);
    }

    /** Convenience method for adding a new UpstreamLink. */
    public void addUpstream(int durationMs, long transports) {
        UpstreamLink u = new UpstreamLink();
        u.totalDurationMs = durationMs;
        u.transports = transports;
        upstreams = ArrayUtils.appendElement(UpstreamLink.class, upstreams, u);
    }

    /** Convenience method for adding a new client connection duration. */
    public void addClientDuration(int durationMs) {
        clientSessionDurationsMs = ArrayUtils.appendInt(clientSessionDurationsMs, durationMs);
    }

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public String toString() {
        StringBuilder buffer = new StringBuilder("TetheringEvent(");
        buffer.append("provisioning: ").append(provisioningDurationMs).append(" ms");
        buffer.append(", duration: ").append(downstreamTotalDurationMs).append(" ms");
        // TODO: pretty print transports
        buffer.append(", downstream transports: ").append(downstreamTransports);
        buffer.append(", max clients: ").append(maxNumberOfClients);
        //clientSessionDurationsMs; ??
        if (upstreams.length > 0) {
            buffer.append(", upstreams: ");
            for (UpstreamLink u : upstreams) {
                buffer.append(u.toString()).append(", ");
            }
            buffer.deleteCharAt(buffer.length() - 1);
            buffer.deleteCharAt(buffer.length() - 1);
        }
        if (provisioningError != ERROR_NONE) {
            buffer.append(", provisioning error: ").append(provisioningError);
        }
        return buffer.append(")").toString();
    }

    public static final Parcelable.Creator<TetheringEvent> CREATOR
            = new Parcelable.Creator<TetheringEvent>() {
        public TetheringEvent createFromParcel(Parcel in) {
            return new TetheringEvent(in);
        }
        public TetheringEvent[] newArray(int size) {
            return new TetheringEvent[size];
        }
    };

    /** @hide */
    public static final class UpstreamLink implements Parcelable {
        // The transports of this upstream link as defined by its NetworkCapabilities.
        public long transports;
        // Total time of this upstream link.
        public long totalDurationMs;
        // Any error that happened on that upstream link.
        public int error = ERROR_NONE;

        public UpstreamLink() {
        }

        public UpstreamLink(Parcel in) {
            transports = in.readLong();
            totalDurationMs = in.readLong();
            error = in.readInt();
        }

        @Override
        public void writeToParcel(Parcel out, int flags) {
            out.writeLong(transports);
            out.writeLong(totalDurationMs);
            out.writeInt(error);
        }

        @Override
        public int describeContents() {
            return 0;
        }

        @Override
        public String toString() {
            StringBuilder buffer = new StringBuilder("Upstream(");
            buffer.append(totalDurationMs).append(" ms");
            // TODO: pretty print transports
            buffer.append(", transports: ").append(transports);
            if (error != ERROR_NONE) {
                // TODO: pretty print errors
                buffer.append(", error: ").append(error);
            }
            return buffer.append(")").toString();
        }

        public static final Parcelable.Creator<UpstreamLink> CREATOR
                = new Parcelable.Creator<UpstreamLink>() {
            public UpstreamLink createFromParcel(Parcel in) {
                return new UpstreamLink(in);
            }
            public UpstreamLink[] newArray(int size) {
                return new UpstreamLink[size];
            }
        };
    }
}
