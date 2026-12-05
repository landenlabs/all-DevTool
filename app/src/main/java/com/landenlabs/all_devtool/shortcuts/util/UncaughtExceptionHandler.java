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

import android.os.Build;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.StrictMode;
import android.text.TextUtils;
import android.util.Log;
import android.widget.TextView;

import androidx.annotation.NonNull;

import com.landenlabs.all_devtool.R;

import java.io.PrintWriter;
import java.io.StringWriter;

/**
 * Chain an uncaught exception handler in front of the existing default handler
 * (Firebase Crashlytics installs its own at startup and still receives every crash).
 * <p>
 * The crash trace is saved to preferences and shown on the next app launch
 * with an option to email it.
 *
 * @author Dennis Lang
 */
public class UncaughtExceptionHandler implements Thread.UncaughtExceptionHandler {

    private static final String CRASH_REPORT = "CrashReport";
    private static boolean s_installed = false;

    private final SharedPreferences prefs;
    private final Thread.UncaughtExceptionHandler originalHandler;

    private UncaughtExceptionHandler(@NonNull Context context) {
        prefs = context.getApplicationContext().getSharedPreferences(CRASH_REPORT, Context.MODE_PRIVATE);
        originalHandler = Thread.getDefaultUncaughtExceptionHandler();
    }

    /**
     * Install handler (once per process) and show any crash report saved by a previous run.
     */
    public static void install(@NonNull Activity activity) {
        StrictMode.ThreadPolicy policy = StrictMode.allowThreadDiskReads();
        try {
            UncaughtExceptionHandler handler = new UncaughtExceptionHandler(activity);
            if (!s_installed) {
                s_installed = true;
                Thread.setDefaultUncaughtExceptionHandler(handler);
            }

            String msg = handler.prefs.getString(CRASH_REPORT, "");
            if (!TextUtils.isEmpty(msg)) {
                handler.prefs.edit().remove(CRASH_REPORT).apply();
                showCrashDialog(activity, msg);
            }
        } finally {
            StrictMode.setThreadPolicy(policy);
        }
    }

    @Override
    public void uncaughtException(@NonNull Thread thread, @NonNull Throwable ex) {
        Log.e("UncaughtException", ex.getLocalizedMessage(), ex);
        saveCrashReport(thread, ex);

        if (originalHandler != null) {
            originalHandler.uncaughtException(thread, ex);
        }
    }

    /**
     * Save stack trace in preferences to display on next app run.
     */
    @SuppressWarnings("deprecation")
    private static long getThreadId(Thread thread) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA) {
            return thread.threadId();
        }
        return thread.getId();      // Thread.threadId() needs API 36
    }

    private void saveCrashReport(Thread thread, Throwable ex) {
        try {
            StringWriter stack = new StringWriter();
            try (PrintWriter printWriter = new PrintWriter(stack)) {
                ex.printStackTrace(printWriter);
            }
            String report = "Thread:" + thread.getName() + "@" + getThreadId(thread) + "\n"
                    + "Exception:\n" + ex.getMessage() + "\n"
                    + "Cause\n" + ex.getCause() + "\n"
                    + "Stack:\n" + stack + "\n";

            StrictMode.ThreadPolicy policy = StrictMode.allowThreadDiskWrites();
            // commit() - process is about to die, apply() may not finish.
            prefs.edit().putString(CRASH_REPORT, report).commit();
            StrictMode.setThreadPolicy(policy);
        } catch (Throwable ignore) {
        }
    }

    /**
     * Show previous crash trace in dialog with option to email it.
     */
    private static void showCrashDialog(@NonNull Activity activity, @NonNull String msg) {
        AlertDialog dialog = new AlertDialog.Builder(activity)
                .setView(R.layout.crash_dlg)
                .show();

        TextView crashText = dialog.findViewById(R.id.crash_text);
        crashText.setText(msg);
        dialog.findViewById(R.id.crash_cont_btn).setOnClickListener(v -> dialog.dismiss());
        dialog.findViewById(R.id.crash_email_btn).setOnClickListener(v -> {
            dialog.dismiss();
            activity.startActivity(Ui.newEmailIntent(activity, "", "Crash report", "Trace\n\n" + msg, ""));
        });
    }
}
