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


import androidx.activity.result.ActivityResultLauncher;

/**
 * Manage global app information in singleton class.
 *
 * @author Dennis Lang
 */
@SuppressWarnings("WeakerAccess")
public class GlobalInfo {

    public final static GlobalInfo s_globalInfo = new GlobalInfo();

    public final static String STARTUP_FRAG = "StartupFrag";

    // Main global info - set by startup activity DevToolActivity.
    public final String appName = "DevTool";
    public String pkgName;
    public String version;
    public boolean isDebug = false;
    public boolean isLockedOrientation = false;

    public DevToolActivity mainFragActivity;
    public TabPagerAdapter tabAdapter;
    public String themeName = "Theme.Holo";  // Default theme set in our style.
    public ActivityResultLauncher<String[]> requestPerms;

    /**
     * Return theme resource for theme index.
     * @param themeIdx (0..17)
     */
    public static int getThemeResId(int themeIdx) {
        return switch (themeIdx) {
            case 0 -> R.style.Theme_00;
            case 1 -> R.style.Theme_01;
            case 2 -> R.style.Theme_02;
            case 3 -> R.style.Theme_03;
            case 4 -> R.style.Theme_04;
            case 5 -> R.style.Theme_05;
            case 6 -> R.style.Theme_06;
            case 7 -> R.style.Theme_07;
            case 8 -> R.style.Theme_08;
            case 9 -> R.style.Theme_09;
            case 10 -> R.style.Theme_10;
            case 11 -> R.style.Theme_11;
            case 12 -> R.style.Theme_12;
            case 13 -> R.style.Theme_13;
            case 14 -> R.style.Theme_14;
            case 15 -> R.style.Theme_15;
            case 16 -> R.style.Theme_16;
            case 17 -> R.style.Theme_17;
            default -> R.style.Theme_06;
        };

    }
}
