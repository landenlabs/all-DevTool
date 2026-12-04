package com.landenlabs.all_devtool;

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
/**
 * Tab page adapter manages page UI fragments.
 * <ul>
 * <li> Available tab pages
 * <li> Page names, shown in a top {@link TabLayout} (narrow) or side rail {@link ListView} (wide).
 * <li> Page padding, the pager fills the window under the tab bar / rail and system bars.
 *      All pages are padded to clear the bars, except the Screen page which measures the full window.
 * <li> Helper to share page (grab screen shot)
 * </ul>
 *
 * @author Dennis Lang
 */

import android.annotation.SuppressLint;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.Menu;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.fragment.app.FragmentManager;

import com.landenlabs.all_devtool.shortcuts.util.Ui;

/**
 * Debug build only adb test harness, drive the app without hunting for views to tap.
 * Registered while the main activity is resumed. Results are logged with tag {@value #TAG}.
 * <pre>
 *   adb shell am broadcast -a com.landenlabs.all_devtool.TEST --es page GPS
 *   adb shell am broadcast -a com.landenlabs.all_devtool.TEST --ez dismiss true
 *   adb shell am broadcast -a com.landenlabs.all_devtool.TEST --es click package_load
 *   adb shell am broadcast -a com.landenlabs.all_devtool.TEST --es menu menu_about
 *   adb shell am broadcast -a com.landenlabs.all_devtool.TEST --ez dump true
 *   adb logcat -s DevToolTest
 * </pre>
 * Extras can be combined and run in the order: dismiss, page, click, menu, dump.
 * <ul>
 * <li> page    - select page by name (case insensitive), same names as tab labels.
 * <li> click   - performClick on view, by id resource name, in current page.
 * <li> menu    - run options menu item by id resource name (activity or current page menu).
 * <li> dismiss - close message dialogs and dialog fragments.
 * <li> dump    - log page names and current page.
 * </ul>
 * Also: {@code adb shell am start -n com.landenlabs.all_devtool/.DevToolActivity --es StartupFrag GPS}
 * switches page in a running instance.
 */
public class TestHarness {

    public static final String ACTION = "com.landenlabs.all_devtool.TEST";
    static final String TAG = "DevToolTest";

    private final FragmentActivity m_activity;
    @Nullable private Menu m_menu;

    private final BroadcastReceiver m_receiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            Bundle extras = intent.getExtras();
            if (extras == null) {
                Log.w(TAG, "no command extras");
                return;
            }
            try {
                run(extras);
            } catch (Exception ex) {
                Log.e(TAG, "command failed " + extras, ex);
            }
        }
    };

    TestHarness(@NonNull FragmentActivity activity) {
        m_activity = activity;
    }

    /** Options menu, so menu items can be run. */
    void setMenu(@Nullable Menu menu) {
        m_menu = menu;
    }

    @SuppressLint("UnspecifiedRegisterReceiverFlag")
    void register() {
        ContextCompat.registerReceiver(m_activity, m_receiver, new IntentFilter(ACTION),
                ContextCompat.RECEIVER_EXPORTED);
    }

    void unregister() {
        m_activity.unregisterReceiver(m_receiver);
    }

    private void run(@NonNull Bundle extras) {
        if (extras.getBoolean("dismiss")) {
            dismissDialogs();
        }
        String page = extras.getString("page");
        if (!TextUtils.isEmpty(page)) {
            Log.i(TAG, "page " + page + (selectPage(page) ? " selected" : " not found"));
        }
        String click = extras.getString("click");
        if (!TextUtils.isEmpty(click)) {
            click(click);
        }
        String menu = extras.getString("menu");
        if (!TextUtils.isEmpty(menu)) {
            runMenu(menu);
        }
        if (extras.getBoolean("dump")) {
            TabPagerAdapter adapter = GlobalInfo.s_globalInfo.tabAdapter;
            DevFragment current = adapter.getCurrentFragment();
            Log.i(TAG, "pages " + adapter.getPageNames()
                    + " current=" + (current == null ? "none" : current.getName()));
        }
    }

    /** @return true if page found and selected. */
    boolean selectPage(@NonNull String name) {
        TabPagerAdapter adapter = GlobalInfo.s_globalInfo.tabAdapter;
        int idx = adapter.findFragPos(name, -1);
        if (idx < 0) {
            return false;
        }
        adapter.selectPage(idx);
        return true;
    }

    private int idOf(@NonNull String idName) {
        //noinspection DiscouragedApi
        return m_activity.getResources().getIdentifier(idName, "id", m_activity.getPackageName());
    }

    private void click(@NonNull String idName) {
        int id = idOf(idName);
        DevFragment current = GlobalInfo.s_globalInfo.tabAdapter.getCurrentFragment();
        View root = (current != null && current.getView() != null)
                ? current.getView() : m_activity.getWindow().getDecorView();
        View view = (id == 0) ? null : root.findViewById(id);
        if (view == null) {
            Log.w(TAG, "click " + idName + " view not found");
        } else {
            Log.i(TAG, "click " + idName + " handled=" + view.performClick());
        }
    }

    private void runMenu(@NonNull String idName) {
        int id = idOf(idName);
        if (m_menu == null || id == 0 || m_menu.findItem(id) == null) {
            Log.w(TAG, "menu " + idName + " not found");
            return;
        }
        Log.i(TAG, "menu " + idName + " handled=" + m_menu.performIdentifierAction(id, 0));
    }

    private void dismissDialogs() {
        int count = Ui.dismissMessage() ? 1 : 0;
        count += dismissDialogFragments(m_activity.getSupportFragmentManager());
        Log.i(TAG, "dismissed " + count + " dialogs");
    }

    private static int dismissDialogFragments(@NonNull FragmentManager fm) {
        int count = 0;
        for (Fragment fragment : fm.getFragments()) {
            if (fragment instanceof DialogFragment dialogFragment) {
                dialogFragment.dismissAllowingStateLoss();
                count++;
            } else if (fragment.isAdded()) {
                count += dismissDialogFragments(fragment.getChildFragmentManager());
            }
        }
        return count;
    }
}
