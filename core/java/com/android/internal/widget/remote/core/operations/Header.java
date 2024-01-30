/*
 * Copyright (C) 2023 The Android Open Source Project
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
package com.android.internal.widget.remote.core.operations;

import com.android.internal.widget.remote.core.CompanionOperation;
import com.android.internal.widget.remote.core.Operation;
import com.android.internal.widget.remote.core.Operations;
import com.android.internal.widget.remote.core.Context;
import com.android.internal.widget.remote.core.RemoteComposeOperation;
import com.android.internal.widget.remote.core.WireBuffer;

import java.util.ArrayList;

/**
 * Describe some basic information for a RemoteCompose document
 *
 * It encodes the version of the document (following semantic versioning) as well
 * as the dimensions of the document in pixels.
 */
public class Header  implements RemoteComposeOperation {
    public final static int MAJOR_VERSION = 0;
    public final static int MINOR_VERSION = 1;
    public final static int PATCH_VERSION = 0;

    int majorVersion;
    int minorVersion;
    int patchVersion;

    int width;
    int height;
    long capabilities;
    public static Companion companion = new Companion();

    /**
     * It encodes the version of the document (following semantic versioning) as well
     * as the dimensions of the document in pixels.
     *
     * @param majorVersion the major version of the RemoteCompose document API
     * @param minorVersion the minor version of the RemoteCompose document API
     * @param patchVersion the patch version of the RemoteCompose document API
     * @param width        the width of the RemoteCompose document
     * @param height       the height of the RemoteCompose document
     * @param capabilities bitmask field storing needed capabilities (unused for now)
     */
    public Header(int majorVersion, int minorVersion, int patchVersion,
                  int width, int height, long capabilities) {
        this.majorVersion = majorVersion;
        this.minorVersion = minorVersion;
        this.patchVersion = patchVersion;
        this.width = width;
        this.height = height;
        this.capabilities = capabilities;
    }

    @Override
    public void write(WireBuffer buffer) {
        write(buffer);
    }

    @Override
    public String toString() {
        return "HEADER v" + majorVersion + "." +
                minorVersion + "." + patchVersion + ", " +
                width + " x " + height + " [" + capabilities + "]";
    }

    @Override
    public void apply(Context context) {
        context.header(majorVersion, minorVersion, patchVersion, width, height, capabilities);
    }

    @Override
    public String deepToString(String indent) {
        return toString();
    }

    public static class Companion implements CompanionOperation {

        @Override
        public String name() {
            return "Header";
        }

        @Override
        public int id() {
            return Operations.HEADER;
        }

        public void apply(WireBuffer buffer, int width, int height, long capabilities) {
            buffer.start(Operations.HEADER);
            buffer.writeInt(MAJOR_VERSION); // major version number of the protocol
            buffer.writeInt(MINOR_VERSION); // minor version number of the protocol
            buffer.writeInt(PATCH_VERSION); // patch version number of the protocol
            buffer.writeInt(width);
            buffer.writeInt(height);
            buffer.writeLong(capabilities);
        }

        @Override
        public void read(WireBuffer buffer, ArrayList<Operation> operations) {
            int majorVersion = buffer.readInt();
            int minorVersion = buffer.readInt();
            int patchVersion = buffer.readInt();
            int width = buffer.readInt();
            int height = buffer.readInt();
            long capabilities = buffer.readLong();
            Header header = new Header(majorVersion, minorVersion, patchVersion,
                    width, height, capabilities);
            operations.add(header);
        }
    }
}
