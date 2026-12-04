/*
 * Copyright (c) 2026 Dennis Lang (LanDen Labs)
 * Permission is hereby granted, free of charge, to any person obtaining a copy of this software and
 * associated documentation files (the "Software"), to deal in the Software without restriction, including
 * without limitation the rights to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is furnished to do so, subject to the
 * following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all copies or substantial
 * portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT NOT
 * LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN
 * NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY,
 * WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE
 * SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.
 *
 * @author Dennis Lang
 * @see https://LanDenLabs.com/
 */

package com.landenlabs.all_devtool.shortcuts.util;

import android.content.Context;
import android.os.Bundle;

import androidx.annotation.NonNull;

import com.google.firebase.analytics.FirebaseAnalytics;
import com.google.firebase.crashlytics.FirebaseCrashlytics;
import com.landenlabs.all_devtool.BuildConfig;

/**
 * Firebase Analytics events and Crashlytics crash reporting.
 * <p>
 * Collection is disabled for debug builds so development runs do not pollute the console.
 * <p>
 * Enable / Disable firebase console analytics -> debugView
 *    adb shell setprop debug.firebase.analytics.app com.landenlabs.all_devtool
 *    adb shell setprop debug.firebase.analytics.app .none
 * Optionally enable verbose logging
 *     adb shell setprop log.tag.FA VERBOSE
 *     adb shell setprop log.tag.FA-SVC VERBOSE
 *     adb logcat -v time -s FA FA-SVC
 *
 * https://console.firebase.google.com/project/all-devtool/analytics/
 * https://console.firebase.google.com/project/all-devtool/crashlytics/
 *
 * @author Dennis Lang
 */
public class SendAnalytics {
    private static FirebaseAnalytics firebaseAnalytics;
    private static FirebaseCrashlytics crashlytics;

    public static void init(@NonNull Context context) {
        boolean collect = !BuildConfig.DEBUG;
        firebaseAnalytics = FirebaseAnalytics.getInstance(context.getApplicationContext());
        firebaseAnalytics.setAnalyticsCollectionEnabled(collect);

        crashlytics = FirebaseCrashlytics.getInstance();
        crashlytics.setCrashlyticsCollectionEnabled(collect);
    }

    public static void event(String category, String action, String label) {
        if (firebaseAnalytics != null) {
            Bundle params = new Bundle();
            params.putString("action", action);
            params.putString("label", label);
            firebaseAnalytics.logEvent(category, params);
        }
        if (crashlytics != null) {
            // Breadcrumb trail attached to the next crash report.
            crashlytics.log(category + " " + action + " " + label);
        }
    }

    /**
     * Report a caught (non-fatal) exception to Crashlytics.
     */
    public static void exception(@NonNull Throwable ex) {
        if (crashlytics != null) {
            crashlytics.recordException(ex);
        }
    }
}
