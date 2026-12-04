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

import static com.landenlabs.all_devtool.shortcuts.util.LLog.LLOG;

import android.content.pm.PackageManager;
import android.content.res.TypedArray;
import android.graphics.Bitmap;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.fragment.app.FragmentManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.adapter.FragmentStateAdapter;
import androidx.viewpager2.widget.ViewPager2;

import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;
import com.landenlabs.all_devtool.shortcuts.util.SendAnalytics;
import com.landenlabs.all_devtool.shortcuts.util.Utils;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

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
public class TabPagerAdapter extends FragmentStateAdapter {

    private static final int SHARE_MAX_IMAGE_HEIGHT = 3000;

    /** Page name and fragment factory. */
    private record Page(String name, Supplier<DevFragment> creator) { }

    private final List<Page> m_pages = new ArrayList<>(List.of(
            new Page(BuildFragment.s_name, BuildFragment::create),
            new Page(PropFragment.s_name, PropFragment::create),
            new Page(ProcFragment.s_name, ProcFragment::create),
            new Page(DiskFragment.s_name, DiskFragment::create),
            new Page(NetstatFragment.s_name, NetstatFragment::create),
            new Page(NetFragment.s_name, NetFragment::create),
            new Page(SystemFragment.s_name, SystemFragment::create),
            new Page(PackageFragment.s_name, PackageFragment::create),
            new Page(ConsoleFragment.s_name, ConsoleFragment::create),
            new Page(SensorFragment.s_name, SensorFragment::create),
            new Page(ThemeFragment.s_name, ThemeFragment::create),
            new Page(LightFragment.s_name, LightFragment::create),
            new Page(ClockFragment.s_name, ClockFragment::create),
            new Page(GpsFragment.s_name, GpsFragment::create),
            new Page(ScreenFragment.s_name, ScreenFragment::create),
            new Page(TextFragment.s_name, TextFragment::create),
            new Page(IconDrawFragment.s_name, IconDrawFragment::create),
            new Page(IconAttrFragment.s_name, IconAttrFragment::create),
            new Page(NumAttrFragment.s_name, NumAttrFragment::create),
            new Page(NumDimenFragment.s_name, NumDimenFragment::create)
    ));

    /** Bar background alpha while the full window Screen page is shown. */
    private static final int BAR_ALPHA_FULL_SCREEN = 0x60;

    private final FragmentActivity m_activity;
    private final ViewPager2 m_viewPager;
    private final RecyclerView m_pageList;
    private final FragmentManager m_fm;
    @Nullable private final TabLayout m_tabLayout;
    @Nullable private final ListView m_tabRail;
    private Insets m_bars = Insets.NONE;
    private Drawable m_actionBarBackground;

    /**
     * @param tabLayout  top tab bar (narrow layout) or null
     * @param tabRail    side list of page names (wide layout) or null
     */
    TabPagerAdapter(FragmentActivity fa, ViewPager2 viewPager,
            @Nullable TabLayout tabLayout, @Nullable ListView tabRail) {
        super(fa);
        m_activity = fa;
        m_fm = fa.getSupportFragmentManager();
        m_tabLayout = tabLayout;
        m_tabRail = tabRail;

        if (Build.VERSION.SDK_INT >= 29) {
            // /proc/net no longer readable - https://developer.android.com/about/versions/10/privacy/changes
            m_pages.removeIf(page -> page.name().equals(NetstatFragment.s_name));
        }
        if (!fa.getPackageManager().hasSystemFeature(PackageManager.FEATURE_CAMERA_FLASH)) {
            // Light page drives the camera flash, nothing to show without one (ex: most tablets).
            m_pages.removeIf(page -> page.name().equals(LightFragment.s_name));
        }

        m_viewPager = viewPager;
        m_viewPager.setAdapter(this);
        // ViewPager2 shows pages in a RecyclerView, pad each page container as it is attached.
        m_pageList = (RecyclerView) m_viewPager.getChildAt(0);
        m_pageList.addOnChildAttachStateChangeListener(new RecyclerView.OnChildAttachStateChangeListener() {
            @Override
            public void onChildViewAttachedToWindow(@NonNull View page) {
                padPage(page);
            }

            @Override
            public void onChildViewDetachedFromWindow(@NonNull View page) {
            }
        });
        m_viewPager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                DevFragment devFragment = getFragment(position);
                if (devFragment != null) {
                    devFragment.onSelected();
                }
                setBarsTranslucent(isFullScreenPage(position));
                if (tabRail != null) {
                    tabRail.setItemChecked(position, true);
                    tabRail.smoothScrollToPosition(position);
                }
            }
        });

        if (tabLayout != null) {
            boolean smoothScroll = false;
            new TabLayoutMediator(tabLayout, m_viewPager, true, smoothScroll,
                    (tab, position) -> tab.setText(getTabName(position))
            ).attach();
            tabLayout.addOnLayoutChangeListener((v, left, top, right, bottom,
                    oldLeft, oldTop, oldRight, oldBottom) -> {
                if (bottom - top != oldBottom - oldTop) {
                    padPages();
                }
            });
        }

        if (tabRail != null) {
            tabRail.setAdapter(new ArrayAdapter<>(fa, R.layout.tab_rail_row, getPageNames()));
            tabRail.setOnItemClickListener((parent, view, position, id) ->
                    m_viewPager.setCurrentItem(position, false));
            tabRail.setItemChecked(m_viewPager.getCurrentItem(), true);
        }
    }

    // ========================================================================
    // Implement FragmentStateAdapter

    @NonNull
    @Override
    public Fragment createFragment(int tabIdx) {
        return m_pages.get(tabIdx).creator().get();
    }

    @Override
    public int getItemCount() {
        return m_pages.size();
    }

    // ========================================================================
    // Page layout

    /**
     * Called by activity with window insets (status + action bar, navigation bar, cutout, keyboard).
     */
    public void setSystemBarInsets(@NonNull Insets bars) {
        m_bars = bars;
        if (m_tabLayout != null) {
            setMargins(m_tabLayout, bars.left, bars.top, bars.right, 0);
        }
        if (m_tabRail != null) {
            setMargins(m_tabRail, bars.left, bars.top, 0, bars.bottom);
        }
        padPages();
    }

    /**
     * @return Padding which keeps page content clear of the system bars and tab bar / rail.
     */
    @NonNull
    public Rect getPagePadding() {
        int tabsHeight = (m_tabLayout == null) ? 0 : m_tabLayout.getHeight();
        int railWidth = (m_tabRail == null) ? 0 : m_tabRail.getLayoutParams().width;
        return new Rect(m_bars.left + railWidth, m_bars.top + tabsHeight, m_bars.right, m_bars.bottom);
    }

    /** Screen page draws under all bars to measure the full window. */
    private boolean isFullScreenPage(int position) {
        return position >= 0 && position < m_pages.size()
                && ScreenFragment.s_name.equals(m_pages.get(position).name());
    }

    private void padPages() {
        for (int idx = 0; idx < m_pageList.getChildCount(); idx++) {
            padPage(m_pageList.getChildAt(idx));
        }
    }

    private void padPage(@NonNull View page) {
        int position = m_pageList.getChildAdapterPosition(page);
        Rect pad = getPagePadding();
        if (isFullScreenPage(position)) {
            page.setPadding(0, 0, 0, 0);
            if (getFragment(position) instanceof ScreenFragment screenFragment) {
                screenFragment.setBarPadding(pad);
            }
        } else {
            page.setPadding(pad.left, pad.top, pad.right, pad.bottom);
        }
    }

    private static void setMargins(@NonNull View view, int left, int top, int right, int bottom) {
        ViewGroup.MarginLayoutParams lp = (ViewGroup.MarginLayoutParams) view.getLayoutParams();
        if (lp.leftMargin != left || lp.topMargin != top || lp.rightMargin != right || lp.bottomMargin != bottom) {
            lp.setMargins(left, top, right, bottom);
            view.setLayoutParams(lp);
        }
    }

    /** Make action bar, tab bar and rail see-through so the Screen page shows under them. */
    private void setBarsTranslucent(boolean translucent) {
        int alpha = translucent ? BAR_ALPHA_FULL_SCREEN : 0xff;
        setActionBarAlpha(alpha);
        setBackgroundAlpha(m_tabLayout, alpha);
        setBackgroundAlpha(m_tabRail, alpha);
    }

    /**
     * AppCompat wraps the action bar background in a drawable which ignores setAlpha,
     * so replace the background with a copy of the theme's action bar background.
     */
    private void setActionBarAlpha(int alpha) {
        ActionBar actionBar = (m_activity instanceof AppCompatActivity appCompatActivity)
                ? appCompatActivity.getSupportActionBar() : null;
        if (actionBar == null) {
            return;
        }
        if (m_actionBarBackground == null) {
            TypedArray attrs = m_activity.obtainStyledAttributes(null, androidx.appcompat.R.styleable.ActionBar,
                    androidx.appcompat.R.attr.actionBarStyle, 0);
            Drawable themeBackground = attrs.getDrawable(androidx.appcompat.R.styleable.ActionBar_background);
            attrs.recycle();
            if (themeBackground == null || themeBackground.getConstantState() == null) {
                return;
            }
            m_actionBarBackground = themeBackground.getConstantState().newDrawable().mutate();
        }
        m_actionBarBackground.setAlpha(alpha);
        actionBar.setBackgroundDrawable(m_actionBarBackground);
    }

    private static void setBackgroundAlpha(@Nullable View view, int alpha) {
        Drawable background = (view == null) ? null : view.getBackground();
        if (background != null) {
            background.mutate().setAlpha(alpha);
            view.invalidate();
        }
    }

    // ========================================================================

    /** Select page, without animation. */
    public void selectPage(int tabIdx) {
        m_viewPager.setCurrentItem(tabIdx, false);
    }

    /** @return page names, in tab order. */
    @NonNull
    public List<String> getPageNames() {
        List<String> names = new ArrayList<>(m_pages.size());
        for (Page page : m_pages) {
            names.add(page.name());
        }
        return names;
    }

    private String getTabName(int tabIdx) {
        return m_pages.get(tabIdx).name();
    }

    /**
     * @return Fragment for currently visible page, or null.
     */
    @Nullable
    public DevFragment getCurrentFragment() {
        return getFragment(m_viewPager.getCurrentItem());
    }

    /**
     * @return Fragment for page if it has been created, else null.
     * FragmentStateAdapter tags fragments "f" + getItemId(position).
     */
    @Nullable
    private DevFragment getFragment(int tabIdx) {
        return (DevFragment) m_fm.findFragmentByTag("f" + getItemId(tabIdx));
    }

    /***
     * Find tab index for matching page by name.
     *
     * @param defIdx  - default to return on no match.
     * @return tab index to matching fragName, else defIdx.
     */
    public int findFragPos(String fragName, int defIdx) {
        for (int tabIdx = 0; tabIdx < m_pages.size(); tabIdx++) {
            if (m_pages.get(tabIdx).name().equalsIgnoreCase(fragName)) {
                return tabIdx;
            }
        }
        return defIdx;   // No match
    }

    /**
     * Execute sharing for current page.
     */
    public void sharePage() {
        int tabIdx = m_viewPager.getCurrentItem();
        String fragName = getTabName(tabIdx);
        DevFragment devFrag = getFragment(tabIdx);
        try {
            if (devFrag != null) {
                List<String> shareCSV = devFrag.getListAsCsv();
                List<Bitmap> shareImages = devFrag.getBitmaps(SHARE_MAX_IMAGE_HEIGHT);
                Utils.shareList(devFrag.getContext(), shareImages, shareCSV, fragName,
                        fragName.toLowerCase() + ".png");
                return;
            }
        } catch (Exception ex) {
            LLOG.e("share failed - ", ex.getMessage());
            SendAnalytics.exception(ex);
        }
        Toast.makeText(m_viewPager.getContext(),
                "Unable to share, switch screens and try again", Toast.LENGTH_LONG).show();
    }
}
