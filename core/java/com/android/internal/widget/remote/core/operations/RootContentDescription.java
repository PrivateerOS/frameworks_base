/*
 * Copyright (C) 2024 The Android Open Source Project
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
import com.android.internal.widget.remote.core.Context;
import com.android.internal.widget.remote.core.Operation;
import com.android.internal.widget.remote.core.Operations;
import com.android.internal.widget.remote.core.RemoteComposeOperation;
import com.android.internal.widget.remote.core.WireBuffer;

import java.util.ArrayList;

/**
 * Describe a content description for the document
 */
public class RootContentDescription implements RemoteComposeOperation {
    int contentDescription;

    public static Companion companion = new Companion();

    /**
     * Encodes a content description for the document
     *
     * @param contentDescription content description for the document
     */
    public RootContentDescription(int contentDescription) {
        this.contentDescription = contentDescription;
    }

    @Override
    public void write(WireBuffer buffer) {
        write(buffer);
    }

    @Override
    public String toString() {
        return "ROOT_CONTENT_DESCRIPTION " + contentDescription;
    }

    @Override
    public void apply(Context context) {
        context.setDocumentContentDescription(contentDescription);
    }

    @Override
    public String deepToString(String indent) {
        return toString();
    }

    public static class Companion implements CompanionOperation {

        @Override
        public String name() {
            return "RootContentDescription";
        }

        @Override
        public int id() {
            return Operations.ROOT_CONTENT_DESCRIPTION;
        }

        public void apply(WireBuffer buffer, int contentDescription) {
            buffer.start(Operations.ROOT_CONTENT_DESCRIPTION);
            buffer.writeInt(contentDescription);
        }

        @Override
        public void read(WireBuffer buffer, ArrayList<Operation> operations) {
            int contentDescription = buffer.readInt();
            RootContentDescription header = new RootContentDescription(contentDescription);
            operations.add(header);
        }
    }
}
