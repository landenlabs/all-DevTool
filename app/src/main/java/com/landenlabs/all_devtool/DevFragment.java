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

import static com.landenlabs.all_devtool.GlobalInfo.s_globalInfo;
import static com.landenlabs.all_devtool.shortcuts.util.LLog.LLOG;

import android.app.Activity;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.SubMenu;
import android.view.View;
import android.view.Window;
import android.widget.ListView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.view.MenuCompat;
import androidx.core.view.MenuProvider;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.Lifecycle;

import com.landenlabs.all_devtool.shortcuts.util.SendAnalytics;
import com.landenlabs.all_devtool.shortcuts.util.SysUtils;
import com.landenlabs.all_devtool.shortcuts.util.Utils;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Base class for all DevTool fragments.
 *
 * @author Dennis Lang
 */
public abstract class DevFragment extends Fragment {
    protected SubMenu subMenu;

    public abstract String getName();

    // ============================================================================================
    // Export (share) methods

    /**
     * @return List view to export when sharing page, or null to share a screen grab.
     */
    @Nullable
    protected ListView getShareListView() {
        return null;
    }

    /**
     * @return Images of page content (full list if {@link #getShareListView()} is provided).
     */
    public List<Bitmap> getBitmaps(int maxHeight) {
        ListView listView = getShareListView();
        if (listView != null) {
            return Utils.getListViewAsBitmaps(listView, maxHeight);
        }
        List<Bitmap> bitmapList = new ArrayList<>();
        Bitmap bitmap = Utils.grabScreen(requireActivity());
        if (bitmap != null && !bitmap.isRecycled()) {
            bitmapList.add(bitmap);
        } else {
            Toast.makeText(getActivity(), "Failed to grab screen\nExit App & retry", Toast.LENGTH_LONG).show();
        }
        return bitmapList;
    }

    /**
     * @return Page list content as CSV rows, or null if page has no list.
     */
    @Nullable
    public List<String> getListAsCsv() {
        ListView listView = getShareListView();
        return (listView != null) ? Utils.getListViewAsCSV(listView) : null;
    }

    // Menu methods
    protected final MenuProvider menuProvider = new MenuProvider() {
        @Override
        public void onCreateMenu(@NonNull Menu menu, @NonNull MenuInflater menuInflater) {
            MenuCompat.setGroupDividerEnabled(menu, true);
            // menuInflater.inflate(menuRes, menu);    // R.menu.menus
            onMenuCreate(menu, menuInflater);
        }

        @Override
        public void onPrepareMenu(@NonNull Menu menu) {
            // This is called right before the menu is shown.
            // You can access and modify items from the activity's menu.
        }

        @Override
        public boolean onMenuItemSelected(@NonNull MenuItem menuItem) {
            // Return true if handled, false to allow the activity to handle it.
            return onMenuSelected(menuItem);
        }
    };
    protected void onMenuCreate(@NonNull Menu menu, @NonNull MenuInflater menuInflater) { }
    protected boolean onMenuSelected(@NonNull MenuItem menuItem) { return false; }

    // ============================================================================================
    // Fragment methods

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        // System bar insets are applied once to the activity root layout, see DevToolActivity.
        requireActivity().addMenuProvider(menuProvider, getViewLifecycleOwner(), Lifecycle.State.RESUMED);
    }

    // Coming into foreground - update analytics
    @Override
    public void onResume() {
        super.onResume();
        if (this.isVisible())
            SendAnalytics.event(getClass().getSimpleName(), "onResume", "");
    }

    @Override
    public void onStop() {
        SendAnalytics.event(getClass().getSimpleName(), "onStop","");
        super.onStop();
    }

    /**
     * Called when fragment selected (visible)
     */
    public void onSelected() {
        SendAnalytics.event( getClass().getSimpleName(), "selected", getName());
    }

    // ============================================================================================
    // DevFragment methods

    @NonNull
    public <T> T getServiceSafe(String service) {
        return SysUtils.getServiceSafe(requireActivity(), service);
    }

    @NonNull
    Window getWindow() {
        return Objects.requireNonNull(requireActivity().getWindow());
    }

    // ============================================================================================

    /** @return true if any requested permission was granted. */
    protected static boolean anyGranted(@NonNull int[] grantResults) {
        for (int result : grantResults) {
            if (result == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                return true;
            }
        }
        return false;
    }

    /**
     * Runtime permission result, forwarded to the current page by DevToolActivity.
     * Replaces deprecated Fragment.onRequestPermissionsResult().
     */
    public void onPermissionsResult(@NonNull String[] permissions, @NonNull int[] grantResults) {
    }

    protected boolean checkPermissions(String... needPermissions) {
        return checkPermissions(requireActivity(), needPermissions);
    }

    /**
     * Request any missing runtime permissions. Result is delivered to the current page's
     * {@link #onPermissionsResult(String[], int[])} by DevToolActivity.
     *
     * @return true if all permissions are already granted.
     */
    public static boolean checkPermissions(@NonNull Activity activity, String... needPermissions) {
        List<String> missing = new ArrayList<>();
        for (String needPermission : needPermissions) {
            if (ContextCompat.checkSelfPermission(activity, needPermission) != PackageManager.PERMISSION_GRANTED) {
                missing.add(needPermission);
            }
        }
        if (!missing.isEmpty() && s_globalInfo.requestPerms != null) {
            LLOG.d("Request permissions ", missing.toString());
            s_globalInfo.requestPerms.launch(missing.toArray(new String[0]));
        }
        return missing.isEmpty();
    }
}
