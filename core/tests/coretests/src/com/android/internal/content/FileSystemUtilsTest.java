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

package com.android.internal.content;


import android.content.Context;

import androidx.test.core.app.ApplicationProvider;
import androidx.test.runner.AndroidJUnit4;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.File;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;

@RunWith(AndroidJUnit4.class)
public class FileSystemUtilsTest {

    private static final String FILE_TYPE_APK = ".apk";
    private static final String FILE_TYPE_SHARED_LIB = ".so";

    private Context mContext;

    @Before
    public void setUp() throws Exception {
        mContext = ApplicationProvider.getApplicationContext();
    }

    private File copyFileFromAssets(String filePath, String type) throws Exception {
        File tempFile = File.createTempFile("FileSystemUtilTest", type);
        try (InputStream inputStream = mContext.getAssets().open(filePath)) {
            Files.copy(inputStream, tempFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
        }
        // TODO: set permissions here to get rid of setenforce 0. Test need to load the punched lib
        // to verify its integrity.
        // FileUtils.setPermissions(tempFile, 755, -1, -1);
        return tempFile;
    }

    // copy lib and punch hole in that
    @Test
    public void testPunchHoles_elfFile() throws Exception {
        String fileName = "elf64_aligned.so";
        File elfFile = copyFileFromAssets(fileName, FILE_TYPE_SHARED_LIB);
        FileSystemUtils.punchElFFile(elfFile.toPath().toString());
        System.load(elfFile.toPath().toString());
    }

    // TODO:copy uncompressed apk file and punch holes

    // TODO:copy uncompressed apk file and punch holes in native libs

    // TODO:copy compressed apk file and punch holes in native libs
}
