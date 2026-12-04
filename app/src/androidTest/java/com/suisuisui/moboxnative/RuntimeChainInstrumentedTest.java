package com.suisuisui.moboxnative;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.SystemClock;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Test;
import org.junit.runner.RunWith;

import static org.junit.Assert.*;

/**
 * Runs the bundled ARM64 runtime on an ARM64 Android emulator.
 * MainActivity performs the same first-launch bundled-runtime installation as a user install.
 */
@RunWith(AndroidJUnit4.class)
public final class RuntimeChainInstrumentedTest {
    private static final long INSTALL_TIMEOUT_MS = 20L * 60L * 1000L;

    @Test(timeout = 25L * 60L * 1000L)
    public void bundledProotBox64AndWineRunOnAndroid() throws Exception {
        assertTrue("This integration test must use the bundled runtime flavor",
                BuildConfig.BUNDLED_RUNTIME);

        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        Activity activity = null;
        try {
            Intent launch = new Intent(context, MainActivity.class)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            activity = InstrumentationRegistry.getInstrumentation().startActivitySync(launch);

            long deadline = SystemClock.elapsedRealtime() + INSTALL_TIMEOUT_MS;
            RuntimeBundle bundle = RuntimeBundle.find(context);
            while (bundle == null && SystemClock.elapsedRealtime() < deadline) {
                SystemClock.sleep(1500L);
                bundle = RuntimeBundle.find(context);
            }
            assertNotNull("Bundled Wine 11 runtime did not finish installation within 20 minutes",
                    bundle);

            assertTrue("Android PRoot executable is missing or not executable",
                    bundle.proot().isFile() && bundle.proot().canExecute());
            assertTrue("Android Box64 executable is missing or not executable",
                    bundle.box64().isFile() && bundle.box64().canExecute());
            assertTrue("Wine 11 executable is missing",
                    bundle.wine64().isFile() && bundle.wine64().canExecute());

            RuntimeSmokeTest.Report report = RuntimeSmokeTest.run(context);
            assertNotNull("Runtime smoke test returned no report", report);
            assertTrue("PRoot -> Box64 -> Wine 11 smoke test failed: " + report.detail,
                    report.passed);

            String expectedTemp = context.getDir("proot-tmp", Context.MODE_PRIVATE)
                    .getCanonicalPath();
            assertTrue("App-private PRoot temporary directory was not created",
                    new java.io.File(expectedTemp).isDirectory());
        } finally {
            if (activity != null) {
                Activity toFinish = activity;
                InstrumentationRegistry.getInstrumentation().runOnMainSync(toFinish::finish);
            }
        }
    }
}
