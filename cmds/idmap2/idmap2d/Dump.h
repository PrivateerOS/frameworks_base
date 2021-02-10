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

#ifndef IDMAP2_IDMAP2D_DUMP_H_
#define IDMAP2_IDMAP2D_DUMP_H_

#include <ostream>
#include <sstream>
#include <string>

#include "android-base/logging.h"  // CHECK

#include "idmap2/Result.h"

using android::idmap2::Result;
using android::idmap2::Unit;

namespace android::idmap2d::dump {

class FileDescriptorBuffer : public std::stringbuf {
 public:
  explicit FileDescriptorBuffer(int fd)
      : fd_(fd), pending_indent_(true), indent_level_(0), stream_(this) {
  }

  int sync() override;

  std::ostream& stream() {
    return stream_;
  }

  void PushIndentLevel() {
    ++indent_level_;
  }

  void PopIndentLevel() {
    CHECK(indent_level_ > 0) << "PopIndentLevel called when level is 0";
    if (indent_level_ > 0) {
      --indent_level_;
    }
  }

 private:
  // this class only borrows the file descriptor: specifically, it
  // assumes the fd has been opened and will be closed by the caller
  int fd_;
  bool pending_indent_;
  size_t indent_level_;
  std::ostream stream_;

  bool write_all(const char* buf, size_t count) const;

  static constexpr size_t kIndentSize = 2;
};

// NOLINTNEXTLINE(runtime/references)
Result<Unit> ListAllIdmapFiles(FileDescriptorBuffer& buffer);

// NOLINTNEXTLINE(runtime/references)
Result<Unit> DumpAllIdmapFiles(FileDescriptorBuffer& buffer, bool verbose);

// NOLINTNEXTLINE(runtime/references)
Result<Unit> DumpIdmapFile(FileDescriptorBuffer& buffer, const std::string& idmap_path,
                           bool verbose);

}  // namespace android::idmap2d::dump

#endif  // IDMAP2_IDMAP2D_DUMP_H_
