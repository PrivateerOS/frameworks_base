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
package android.platform.test.ravenwood;

import org.junit.runner.Description;

/**
 * Provide hook points created by {@link RavenwoodAwareTestRunner}. This is a version
 * that's used on a device side test.
 *
 * All methods are no-op in real device tests.
 *
 * TODO: Use some kind of factory to provide different implementation for the device test
 * and the ravenwood test.
 */
public class RavenwoodAwareTestRunnerHook {
    private RavenwoodAwareTestRunnerHook() {
    }

    public static void onRavenwoodRuleEnter(RavenwoodAwareTestRunner runner,
            Description description, RavenwoodRule rule) throws Throwable {
    }

    public static void onRavenwoodRuleExit(RavenwoodAwareTestRunner runner,
            Description description, RavenwoodRule rule) throws Throwable {
    }
}
