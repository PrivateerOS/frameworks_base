/*
 * Copyright (C) 2024 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *s
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.google.android.lint.aidl

import com.android.tools.lint.checks.infrastructure.LintDetectorTest
import com.android.tools.lint.checks.infrastructure.TestLintTask
import com.android.tools.lint.detector.api.Detector
import com.android.tools.lint.detector.api.Issue

class RequiresNoPermissionVerifierDetectorTest : LintDetectorTest() {
    override fun getDetector(): Detector = RequiresNoPermissionVerifierDetector()
    override fun getIssues(): List<Issue> = listOf(
        RequiresNoPermissionVerifierDetector
            .ISSUE_WRONG_REQUIRES_NO_PERMISSION
    )

    override fun lint(): TestLintTask = super.lint().allowMissingSdk()

    fun testRequiresNoPermissionMethodPerformsPermissionCheck_shouldWarn() {
        lint()
            .files(
                java(
                    """
                        import android.content.Context;
                        import android.test.ITest;
                        public class Foo extends ITest.Stub {
                            private Context mContext;

                            @Override
                            @android.annotation.RequiresNoPermission
                            public void test() {
                                mContext.enforceCallingOrSelfPermission("android.permission.READ_CONTACTS", "foo");
                            }
                        }
                    """
                )
                    .indented(),
                *stubs
            )
            .run()
            .expect(
                """
                    src/Foo.java:7: Error: Method performing permission check should not be annotated with @RequiresNoPermission. [WrongRequiresNoPermission]
                        @android.annotation.RequiresNoPermission
                        ~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
                    1 errors, 0 warnings
                """
            )
    }

    fun testRequiresNoPermissionMethodPerformsPermissionCheckCallChain_shouldWarn() {
        lint()
            .files(
                java(
                    """
                        import android.content.Context;
                        import android.test.ITest;
                        public class Foo extends ITest.Stub {
                            private Context mContext;

                            @Override
                            @android.annotation.RequiresNoPermission
                            public void test() {
                                helper1();
                            }

                            private void helper1() {
                                helper2();
                            }

                            private void helper2() {
                                helper3();
                                helper4();
                            }

                            private void helper3() {
                            }

                            private void helper4() {
                                mContext.enforceCallingOrSelfPermission("android.permission.READ_CONTACTS", "foo");
                            }
                        }
                    """
                )
                    .indented(),
                *stubs
            )
            .run()
            .expect(
                """
                    src/Foo.java:7: Error: Method performing permission check should not be annotated with @RequiresNoPermission. [WrongRequiresNoPermission]
                        @android.annotation.RequiresNoPermission
                        ~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
                    1 errors, 0 warnings
                """
            )
    }

    companion object {
        val stubs = arrayOf(
            aidlStub,
            contextStub,
            binderStub,
            permissionMethodStub,
            permissionNameStub
        )
    }
}
