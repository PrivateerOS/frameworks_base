BASE_PATH := $(call my-dir)
LOCAL_PATH:= $(call my-dir)

include $(CLEAR_VARS)

# setup for skia optimizations
#
ifneq ($(ARCH_ARM_HAVE_VFP),true)
    LOCAL_CFLAGS += -DSK_SOFTWARE_FLOAT
endif

ifeq ($(ARCH_ARM_HAVE_NEON),true)
    LOCAL_CFLAGS += -D__ARM_HAVE_NEON
endif

# our source files
#
LOCAL_SRC_FILES:= \
    bitmap.cpp

LOCAL_SHARED_LIBRARIES := \
    libandroid_runtime \
    libskia

LOCAL_C_INCLUDES += \
    frameworks/base/native/include \
    frameworks/base/core/jni/android/graphics

LOCAL_MODULE:= libjnigraphics

LOCAL_CFLAGS += -Wall -Werror -Wunused -Wunreachable-code

ifneq ($(TARGET_ARCH),$(filter $(TARGET_ARCH),mips mips64))
# TODO: This is to work around b/19059885. Remove after root cause is fixed
# MIPS doesn't support GNU hash style.
LOCAL_LDFLAGS := -Wl,--hash-style=both
endif

include $(BUILD_SHARED_LIBRARY)

