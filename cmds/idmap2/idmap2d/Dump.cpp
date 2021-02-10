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

#include "idmap2d/Dump.h"

#include <dirent.h>     // opendir, readdir, closedir, DT_REG
#include <sys/types.h>  // opendir, closedir
#include <algorithm>
#include <cstring>  // strerror, strstr
#include <fstream>
#include <string>
#include <vector>

#include "idmap2/FileUtils.h"
#include "idmap2/Idmap.h"
#include "idmap2/PrettyPrintVisitor.h"
#include "idmap2/RawPrintVisitor.h"
#include "idmap2/Result.h"

using android::idmap2::Error;
using android::idmap2::Idmap;
using android::idmap2::PrettyPrintVisitor;
using android::idmap2::RawPrintVisitor;
using android::idmap2::utils::kIdmapCacheDir;

namespace {

Result<std::vector<std::string>> GetIdmapPaths() {
  std::vector<std::string> paths;
  auto dir = opendir(kIdmapCacheDir);
  if (dir == nullptr) {
    return Error("failed to open idmap cache dir: %d %s", errno, strerror(errno));
  }
  while (auto entry = readdir(dir)) {
    if (entry->d_type == DT_REG && strstr(entry->d_name, "@idmap") != nullptr) {
      std::string path(kIdmapCacheDir);
      path.append("/");
      path.append(entry->d_name);
      paths.emplace_back(path);
    }
  }
  std::sort(paths.begin(), paths.end());
  closedir(dir);
  return paths;
}

}  // namespace

namespace android::idmap2d::dump {

int FileDescriptorBuffer::sync() {
  const std::string contents = str();
  const char* ptr = contents.c_str();
  while (*ptr != '\0') {
    if (pending_indent_) {
      for (size_t i = 0; i < indent_level_; i++) {
        if (!write_all("  ", kIndentSize)) {
          return -1;
        }
      }
      pending_indent_ = false;
    }
    const char* newline = strchr(ptr, '\n');
    if (newline == nullptr) {
      newline = ptr + strlen(ptr);
    } else {
      ++newline;
      pending_indent_ = true;
    }
    if (!write_all(ptr, newline - ptr)) {
      return -1;
    }
    ptr = newline;
  }
  str("");
  return 0;
}

bool FileDescriptorBuffer::write_all(const char* buf, size_t count) const {
  size_t offset = 0;
  while (count - offset > 0) {
    const ssize_t bytes_written = ::write(fd_, buf + offset, count - offset);
    if (bytes_written == -1) {
      return false;
    }
    offset += bytes_written;
  }
  return true;
}

// NOLINTNEXTLINE(runtime/references)
Result<Unit> ListAllIdmapFiles(FileDescriptorBuffer& buffer) {
  auto paths = GetIdmapPaths();
  if (!paths) {
    return paths.GetError();
  }
  for (auto& path : *paths) {
    buffer.stream() << path << std::endl;
  }
  return Unit{};
}

// NOLINTNEXTLINE(runtime/references)
Result<Unit> DumpAllIdmapFiles(FileDescriptorBuffer& buffer, bool verbose) {
  auto paths = GetIdmapPaths();
  if (!paths) {
    return paths.GetError();
  }
  for (auto& path : *paths) {
    buffer.stream() << path << std::endl;
    buffer.PushIndentLevel();
    auto ok = DumpIdmapFile(buffer, path, verbose);
    if (!ok) {
      return ok.GetError();
    }
    buffer.PopIndentLevel();
  }
  return Unit{};
}

// NOLINTNEXTLINE(runtime/references)
Result<Unit> DumpIdmapFile(FileDescriptorBuffer& buffer, const std::string& idmap_path,
                           bool verbose) {
  std::ifstream fin(idmap_path);
  auto idmap = Idmap::FromBinaryStream(fin);
  fin.close();
  if (!idmap) {
    return idmap.GetError();
  }
  if (verbose) {
    RawPrintVisitor visitor(buffer.stream());
    (*idmap)->accept(&visitor);
  } else {
    PrettyPrintVisitor visitor(buffer.stream());
    (*idmap)->accept(&visitor);
  }
  return Unit{};
}

}  // namespace android::idmap2d::dump
