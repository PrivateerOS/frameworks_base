package android.platform.test.ravenwood;

import static java.lang.annotation.ElementType.METHOD;
import static java.lang.annotation.ElementType.TYPE;

import android.util.Log;

import org.junit.internal.builders.AllDefaultPossibilitiesBuilder;
import org.junit.runner.Description;
import org.junit.runner.Runner;
import org.junit.runner.manipulation.Filter;
import org.junit.runner.manipulation.Filterable;
import org.junit.runner.manipulation.InvalidOrderingException;
import org.junit.runner.manipulation.NoTestsRemainException;
import org.junit.runner.manipulation.Orderable;
import org.junit.runner.manipulation.Orderer;
import org.junit.runner.manipulation.Sortable;
import org.junit.runner.manipulation.Sorter;
import org.junit.runner.notification.RunNotifier;
import org.junit.runners.BlockJUnit4ClassRunner;
import org.junit.runners.model.RunnerBuilder;
import org.junit.runners.model.TestClass;

import java.lang.annotation.Inherited;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.lang.reflect.InvocationTargetException;

public class RavenwoodAwareTestRunner extends Runner implements Filterable, Orderable {
    private static final String TAG = "Ravenwood";

    @Inherited
    @Target({TYPE})
    @Retention(RetentionPolicy.RUNTIME)
    public @interface InnerRunner {
        Class<? extends Runner> value();
    }

    /**
     * An annotation similar to JUnit's BeforeClass, but this gets executed before
     * the inner runner is instantiated, and only on Ravenwood.
     * It can be used to initialize what's needed by the inner runner.
     */
    @Target({METHOD})
    @Retention(RetentionPolicy.RUNTIME)
    public @interface RavenwoodTestRunnerInitializing {
    }

    /** Keeps track of the runner on the current thread. */
    private static final ThreadLocal<RavenwoodAwareTestRunner> sCurrentRunner = new ThreadLocal<>();

    static RavenwoodAwareTestRunner getCurrentRunner() {
        var runner = sCurrentRunner.get();
        if (runner == null) {
            throw new RuntimeException("Current test runner not set!");
        }
        return runner;
    }

    private final Runner mRealRunner;
    private final TestClass mTestClass;

    public RavenwoodAwareTestRunner(Class<?> testClass) {
        mTestClass = new TestClass(testClass);

        Log.v(TAG, "RavenwoodAwareTestRunner starting for " + testClass.getCanonicalName());

        // Find the real runner.
        final Class<? extends Runner> realRunnerClass;
        final InnerRunner innerRunnerAnnotation = mTestClass.getAnnotation(InnerRunner.class);
        if (innerRunnerAnnotation != null) {
            realRunnerClass = innerRunnerAnnotation.value();
        } else {
            // Default runner.
            realRunnerClass = BlockJUnit4ClassRunner.class;
        }

        try {
            Log.i(TAG, "Initializing the inner runner: " + realRunnerClass);
            mRealRunner = instantiateRealRunner(realRunnerClass, testClass);
        } catch (InstantiationException | IllegalAccessException
                 | InvocationTargetException | NoSuchMethodException e) {
            throw logAndFail("Failed to instantiate " + realRunnerClass, e);
        }
    }

    private Runner instantiateRealRunner(
            Class<? extends Runner> realRunnerClass,
            Class<?> testClass)
            throws NoSuchMethodException, InvocationTargetException, InstantiationException,
            IllegalAccessException {
        try {
            return realRunnerClass.getConstructor(Class.class).newInstance(testClass);
        } catch (NoSuchMethodException e) {
            var constructor = realRunnerClass.getConstructor(Class.class, RunnerBuilder.class);
            return constructor.newInstance(testClass, new AllDefaultPossibilitiesBuilder());
        }
    }

    private Error logAndFail(String message, Throwable exception) {
        Log.e(TAG, message, exception);
        throw new AssertionError(message, exception);
    }


    @Override
    public Description getDescription() {
        return mRealRunner.getDescription();
    }

    @Override
    public void run(RunNotifier notifier) {
        sCurrentRunner.set(this);
        try {
            mRealRunner.run(notifier);
        } finally {
            sCurrentRunner.remove();
        }
    }

    @Override
    public void filter(Filter filter) throws NoTestsRemainException {
        if (mRealRunner instanceof Filterable r) {
            r.filter(filter);
        }
    }

    @Override
    public void order(Orderer orderer) throws InvalidOrderingException {
        if (mRealRunner instanceof Orderable r) {
            r.order(orderer);
        }
    }

    @Override
    public void sort(Sorter sorter) {
        if (mRealRunner instanceof Sortable r) {
            r.sort(sorter);
        }
    }
}
