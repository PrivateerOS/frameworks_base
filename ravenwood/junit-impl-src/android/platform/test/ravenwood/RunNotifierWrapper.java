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
import org.junit.runner.Result;
import org.junit.runner.notification.Failure;
import org.junit.runner.notification.RunListener;
import org.junit.runner.notification.RunNotifier;
import org.junit.runner.notification.StoppedByUserException;

/**
 * A simple wrapper class for {@link RunNotifier}.
 */
public class RunNotifierWrapper extends RunNotifier {
    private final RunNotifier mInnerNotifier;

    public RunNotifier getInnerNotifier() {
        return mInnerNotifier;
    }

    public RunNotifierWrapper(RunNotifier innerNotifier) {
        mInnerNotifier = innerNotifier;
    }

    public void addListener(RunListener listener) {
        mInnerNotifier.addListener(listener);
    }

    public void removeListener(RunListener listener) {
        mInnerNotifier.removeListener(listener);
    }

    public void fireTestRunStarted(Description description) {
        mInnerNotifier.fireTestRunStarted(description);
    }

    public void fireTestRunFinished(Result result) {
        mInnerNotifier.fireTestRunFinished(result);
    }

    public void fireTestSuiteStarted(Description description) {
        mInnerNotifier.fireTestSuiteStarted(description);
    }

    public void fireTestSuiteFinished(Description description) {
        mInnerNotifier.fireTestSuiteFinished(description);
    }

    public void fireTestStarted(Description description) throws StoppedByUserException {
        mInnerNotifier.fireTestStarted(description);
    }

    public void fireTestFailure(Failure failure) {
        mInnerNotifier.fireTestFailure(failure);
    }

    public void fireTestAssumptionFailed(Failure failure) {
        mInnerNotifier.fireTestAssumptionFailed(failure);
    }

    public void fireTestIgnored(Description description) {
        mInnerNotifier.fireTestIgnored(description);
    }

    public void fireTestFinished(Description description) {
        mInnerNotifier.fireTestFinished(description);
    }

    public void pleaseStop() {
        mInnerNotifier.pleaseStop();
    }

    public void addFirstListener(RunListener listener) {
        mInnerNotifier.addFirstListener(listener);
    }
}
