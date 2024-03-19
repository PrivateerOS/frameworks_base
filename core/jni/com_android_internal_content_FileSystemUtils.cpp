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

#define LOG_TAG "FileSystemUtils"

#include "com_android_internal_content_FileSystemUtils.h"

#include <android-base/unique_fd.h>
#include <elf.h>
#include <errno.h>
#include <fcntl.h>
#include <linux/fs.h>
#include <nativehelper/ScopedUtfChars.h>
#include <nativehelper/jni_macros.h>
#include <sys/ioctl.h>
#include <sys/stat.h>
#include <sys/types.h>
#include <utils/Log.h>

#include <array>
#include <fstream>
#include <vector>

#include "core_jni_helpers.h"
using namespace std::literals;

namespace android {

bool punchHolesInELF(const char *filePath, off64_t zipOffset) {
    ALOGD("Punching holes in file : %s starting at %llu", filePath, zipOffset);

    // Open Elf file
    Elf64_Ehdr ehdr;
    std::ifstream inputStream;
    inputStream.open(filePath, std::ifstream::in);

    // If this is a zip file, set the offset so that we can read elf file directly
    inputStream.seekg(zipOffset);

    // read executable headers
    inputStream.read((char *)&ehdr, sizeof(ehdr));

    // read the program headers from elf file
    uint64_t programHeaderOffset = ehdr.e_phoff;
    uint16_t programHeaderNum = ehdr.e_phnum;

    ALOGD("Punching holes in file : %s programHeaderOffset: %llu programHeaderNum: %llu", filePath,
          programHeaderOffset, programHeaderNum);

    // if this is a zip file, also consider elf offset inside a zip file
    inputStream.seekg(zipOffset + programHeaderOffset);

    std::vector<Elf64_Phdr> programHeaders;
    for (int headerIndex = 0; headerIndex < programHeaderNum; headerIndex++) {
        Elf64_Phdr header;
        inputStream.read((char *)&header, sizeof(header));
        // Dont jump to punch holes yet, read sequentially
        if (header.p_type != PT_LOAD) {
            continue;
        }
        programHeaders.push_back(header);
    }

    inputStream.close();

    struct stat beforePunch;
    lstat(filePath, &beforePunch);
    ALOGD("Size before punching holes st_blocks: %llu, st_blksize: %lld, st_size: %lld",
          beforePunch.st_blocks, beforePunch.st_blksize, beforePunch.st_size);
    ALOGD("Total number of LOAD segments %llu", programHeaders.size());

    // TODO: change file mode?
    android::base::unique_fd fd(open(filePath, O_RDWR | O_CLOEXEC, 0));
    for (int index = 0; programHeaders.size() >= 2 && index < programHeaders.size() - 1; index++) {
        // find LOAD segments from  program headers, calculate padding and punch holes
        uint64_t punchOffset = programHeaders[index].p_offset + programHeaders[index].p_filesz;
        uint64_t punchLen = programHeaders[index + 1].p_offset - punchOffset;
        // if we have a uncompressed file which is being opened from APK, filename will be
        fallocate(fd, FALLOC_FL_PUNCH_HOLE | FALLOC_FL_KEEP_SIZE, zipOffset + punchOffset,
                  punchLen);
    }

    struct stat afterPunch;
    lstat(filePath, &afterPunch);
    ALOGD("Size after punching holes st_blocks: %llu, st_blksize: %lld, st_size: %lld",
          afterPunch.st_blocks, afterPunch.st_blksize, afterPunch.st_size);

    return true;
}

static void com_android_internal_content_FileSystemUtils_nativePunchSharedLibs(JNIEnv *env,
                                                                               jclass clazz,
                                                                               jstring path) {
    ScopedUtfChars filePath(env, path);
    punchHolesInELF(filePath.c_str());
}

static const std::array gMethods = {
        MAKE_JNI_NATIVE_METHOD("nativePunchSharedLibs", "(Ljava/lang/String;)V",
                               com_android_internal_content_FileSystemUtils_nativePunchSharedLibs),
};

int register_com_android_internal_content_FileSystemUtils(JNIEnv *env) {
    return RegisterMethodsOrDie(env, "com/android/internal/content/FileSystemUtils",
                                gMethods.data(), gMethods.size());
}

}; // namespace android
