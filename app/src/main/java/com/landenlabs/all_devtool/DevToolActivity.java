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

package com.landenlabs.all_devtool;

import static com.landenlabs.all_devtool.shortcuts.util.LLog.LLOG;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.ListView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.viewpager2.widget.ViewPager2;

import com.google.android.material.tabs.TabLayout;
import com.landenlabs.all_devtool.shortcuts.ShortcutUtil;
import com.landenlabs.all_devtool.shortcuts.util.ALogNotification;
import com.landenlabs.all_devtool.shortcuts.util.SendAnalytics;
import com.landenlabs.all_devtool.shortcuts.util.Ui;
import com.landenlabs.all_devtool.shortcuts.util.UncaughtExceptionHandler;
import com.landenlabs.all_devtool.shortcuts.util.Utils;

import java.util.Locale;

/**
 * Main activity for Dev Tool
 * <p/>
 * Dev Tool - Display useful developer information such as:
 * <ul>
 * <li> Build system information
 * <li> Text / Font examples with vertical space usage.
 * <li> Theme changer with UI samples.
 * <li> Screen space (pixels and DP's)
 * <li> System attributes and icons
 * </ul>
 * Reference links:
 * <ul>
 * <li> <a href="http://joerg-richter.fuyosoft.com/?p=181"> Alert dialog theme </a>
 * <li> <a href="http://stackoverflow.com/questions/2422562/how-to-change-theme-for-alertdialog"> Alert dialog theme  </a>
 * <li> <a href="https://sites.google.com/site/androidhowto/how-to-1/customize-alertdialog-theme"> Alert dialog theme </a>
 * <li> <a href="http://joshclemm.com/blog/?p=136"> Tab  </a>
 * <li> <a href="http://www.androidhive.info/2011/08/android-tab-layout-tutorial"> Tab </a>
 * <li> <A href="http://developer.android.com/training/implementing-navigation/lateral.html"> Swipe  </a>
 * <li> <a href="http://stackoverflow.com/questions/8191529/get-theme-attributes-programmatically"> Get attributes </a>
 * </ul>
 *
 * @author Dennis Lang
 * @version v1.1  Nov-2014 Released
 * @see <a href="https://LanDenLabs.com/android"> Author site </a>
 */
public class DevToolActivity extends AppCompatActivity {

    protected String startFrag;
    /** adb test harness, debug builds only. */
    @Nullable
    private TestHarness m_testHarness;

    // Runtime permission launcher, results forwarded to the current page.
    private final ActivityResultLauncher<String[]> requestPerms =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), results -> {
                LLOG.d("Permission results ", results.toString());
                TabPagerAdapter tabAdapter = GlobalInfo.s_globalInfo.tabAdapter;
                DevFragment devFragment = (tabAdapter != null) ? tabAdapter.getCurrentFragment() : null;
                if (devFragment != null && !results.isEmpty()) {
                    String[] permissions = results.keySet().toArray(new String[0]);
                    int[] grants = new int[permissions.length];
                    for (int idx = 0; idx < permissions.length; idx++) {
                        grants[idx] = Boolean.TRUE.equals(results.get(permissions[idx]))
                                ? PackageManager.PERMISSION_GRANTED : PackageManager.PERMISSION_DENIED;
                    }
                    //noinspection deprecation
                    devFragment.onRequestPermissionsResult(DevFragment.MY_PERMISSIONS_REQUEST, permissions, grants);
                }
            });

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Draw edge-to-edge (enforced when targeting API 35+), insets applied to pages by TabPagerAdapter.
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);

        GlobalInfo.s_globalInfo.requestPerms = requestPerms;
        GlobalInfo.s_globalInfo.mainFragActivity = this;
        GlobalInfo.s_globalInfo.isDebug = BuildConfig.DEBUG;
        GlobalInfo.s_globalInfo.pkgName = getPackageName();
        GlobalInfo.s_globalInfo.version = BuildConfig.VERSION_NAME;

        LLOG.d("startup");  // call after global info setup completed.

        SendAnalytics.init(this);
        UncaughtExceptionHandler.install(this);

        Utils.onActivityCreateSetTheme(this);
        setContentView(R.layout.main);

        setTitle(String.format(Locale.US, "%s v%s API=%d",
                GlobalInfo.s_globalInfo.appName, GlobalInfo.s_globalInfo.version, Build.VERSION.SDK_INT));

        // Initialize page pager, narrow layout uses top tab bar, wide layout (layout-w840dp) uses side rail.
        ViewPager2 viewPager = Ui.viewById(this, R.id.pager);
        TabLayout tabLayout = findViewById(R.id.tabs);
        ListView tabRail = findViewById(R.id.tab_rail);
        GlobalInfo.s_globalInfo.tabAdapter = new TabPagerAdapter(this, viewPager, tabLayout, tabRail);

        // Pager fills the window, adapter pads pages (except Screen) to clear the system bars
        // (status, navigation, display cutout and keyboard) and the tab bar.
        // The window content view already includes the (overlay) action bar height in its top inset.
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main_layout), (v, windowInsets) -> {
            Insets bars = windowInsets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            Insets ime = windowInsets.getInsets(WindowInsetsCompat.Type.ime());
            GlobalInfo.s_globalInfo.tabAdapter.setSystemBarInsets(
                    Insets.of(bars.left, bars.top, bars.right, Math.max(bars.bottom, ime.bottom)));
            return WindowInsetsCompat.CONSUMED;
        });

        SendAnalytics.event(getLocalClassName(), "create", "");

        Intent intent = getIntent();
        if (intent != null) {
            String startupFrag = intent.getStringExtra(GlobalInfo.STARTUP_FRAG);
            if (!TextUtils.isEmpty(startupFrag)) {
                startFrag = startupFrag;
            }
        }

        if (!TextUtils.isEmpty(startFrag)) {
            viewPager.setCurrentItem(GlobalInfo.s_globalInfo.tabAdapter.findFragPos(startFrag, 0), false);
        }

        if (BuildConfig.DEBUG) {
            m_testHarness = new TestHarness(this);
        }
    }

    /**
     * Running instance started again (shortcut or adb am start), switch to requested page.
     */
    @Override
    protected void onNewIntent(@NonNull Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        String startupFrag = intent.getStringExtra(GlobalInfo.STARTUP_FRAG);
        if (!TextUtils.isEmpty(startupFrag)) {
            int idx = GlobalInfo.s_globalInfo.tabAdapter.findFragPos(startupFrag, -1);
            if (idx >= 0) {
                GlobalInfo.s_globalInfo.tabAdapter.selectPage(idx);
            }
        }
    }

    /**
     * Create option menu.
     */
    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menus, menu);
        menu.findItem( R.id.menu_lock_orientation).setChecked(GlobalInfo.s_globalInfo.isLockedOrientation);
        if (m_testHarness != null) {
            m_testHarness.setMenu(menu);
        }
        return super.onCreateOptionsMenu(menu);
    }

    @SuppressLint("SourceLockedOrientationActivity")
    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int itemId = item.getItemId();
        if (itemId == R.id.menu_about) {
            showAbout();
            return true;
        } else if (itemId == R.id.menu_web) {
            Intent intent = new Intent(Intent.ACTION_VIEW,
                    Uri.parse("https://LanDenLabs.com"));
            startActivity(intent);
            return true;
        } else if (itemId == R.id.menu_share) {
            GlobalInfo.s_globalInfo.tabAdapter.sharePage();
            //  invalidateOptionsMenu();
            return true;
        } else if (itemId == R.id.menu_shortcuts_on) {
            ShortcutUtil.makeShortcuts();
            return true;
        } else if (itemId == R.id.menu_shortcuts_off) {
            ShortcutUtil.removeShortcuts();
            return true;
        } else if (itemId == R.id.menu_lock_orientation) {
            item.setChecked(!item.isChecked());
            GlobalInfo.s_globalInfo.isLockedOrientation = item.isChecked();
            if (GlobalInfo.s_globalInfo.isLockedOrientation) {
                setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_LOCKED);
            } else {
                setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED);
            }
            return true;
        }

        return super.onOptionsItemSelected(item);
    }

    @Override
    public void onStart() {
        super.onStart();
        GlobalInfo.s_globalInfo.mainFragActivity = this;
        ALogNotification.init(this);
    }

    @Override
    protected void onResume() {
        super.onResume();
        ALogNotification.updateNotification(this, "AllDevTool");
        if (m_testHarness != null) {
            m_testHarness.register();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (m_testHarness != null) {
            m_testHarness.unregister();
        }
    }

    @Override
    public void onStop() {
        super.onStop();
        GlobalInfo.s_globalInfo.mainFragActivity = null;
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        GlobalInfo.s_globalInfo.mainFragActivity = null;
    }

    // ============================================================================================
    // Local methods

    /**
     * Show about information in dialog box.
     * Use html web viewer in AlertDialog.
     */
    private void showAbout() {
        String privacyHtml = String.format("<a href=\"%s\">Privacy Policy</a>",
                getString(R.string.privacy_policy_url));
        String htmlStr = String.format(Utils.LoadData(this, "about.html"),
                BuildConfig.VERSION_NAME, privacyHtml,
                getString(R.string.compileSdkVersion), getString(R.string.buildToolsVersion));
        Ui.showWebMessage(this, Ui.HTML_CENTER_BOX, htmlStr);
        SendAnalytics.event(getLocalClassName(),  "dialog", "about");
    }
}
