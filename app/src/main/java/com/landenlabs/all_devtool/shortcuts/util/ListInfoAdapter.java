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
import android.graphics.Typeface;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseExpandableListAdapter;
import android.widget.ExpandableListView;
import android.widget.TextView;

import androidx.annotation.Nullable;

import com.landenlabs.all_devtool.R;

import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Shared ExpandableListView adapter over a list of {@link ListInfo}.
 * Group rows show field + value, child rows show the ListInfo value map entries.
 * Layout must contain TextViews R.id.buildField and R.id.buildValue.
 */
public class ListInfoAdapter extends BaseExpandableListAdapter implements View.OnClickListener {

    private static final int GROUP_PAD_LEFT = 10;
    private static final int CHILD_PAD_LEFT = 40;

    protected final LayoutInflater m_inflater;
    protected final List<ListInfo> m_list;
    protected final int m_layoutId;
    @Nullable
    private final ExpandableListView m_toggleListView;

    private Supplier<String> m_filter;
    private boolean m_filterGroups;
    private boolean m_monoGroups;
    private boolean m_monoChildren;

    /**
     * @param list           data, read live (caller may modify and call notifyDataSetChanged).
     * @param layoutId       row layout for group and child rows.
     * @param toggleListView if not null, clicking a group row toggles its expand/collapse
     *                       (consumes the click). If null, ExpandableListView default handling.
     */
    public ListInfoAdapter(Context context, List<ListInfo> list, int layoutId,
            @Nullable ExpandableListView toggleListView) {
        m_inflater = LayoutInflater.from(context);
        m_list = list;
        m_layoutId = layoutId;
        m_toggleListView = toggleListView;
    }

    /**
     * Highlight rows matching filter (see {@link Utils#matchesFilter}) with ROW_COLOR_MATCH.
     * Child rows are always tested, group rows only if filterGroups is true.
     */
    public ListInfoAdapter setFilter(Supplier<String> filter, boolean filterGroups) {
        m_filter = filter;
        m_filterGroups = filterGroups;
        return this;
    }

    /** Use monospace typeface on the field text of group and/or child rows. */
    public ListInfoAdapter setMonospace(boolean groups, boolean children) {
        m_monoGroups = groups;
        m_monoChildren = children;
        return this;
    }

    // ---------------------------------------------------------------------------------------------
    // Hooks

    /** Background color when row does not match filter. */
    protected int rowColor(int groupPosition) {
        return ((groupPosition & 1) == 1) ? 0 : Utils.ROW_COLOR_ALT;
    }

    protected String groupFieldText(int groupPosition, ListInfo listInfo) {
        return listInfo.fieldStr();
    }

    protected String childValueText(String value) {
        return value;
    }

    /** Child row layout, override along with getChildType/getChildTypeCount if it varies. */
    protected int childLayoutId(String key, String value) {
        return m_layoutId;
    }

    // ---------------------------------------------------------------------------------------------

    private boolean matches(String text) {
        return m_filter != null && Utils.matchesFilter(text, m_filter.get());
    }

    @Nullable
    private Map<String, String> childMap(int groupPosition) {
        ListInfo listInfo = getGroup(groupPosition);
        return (listInfo == null) ? null : listInfo.valueListStr();
    }

    @Override
    public int getGroupCount() {
        return m_list.size();
    }

    @Override
    public int getChildrenCount(int groupPosition) {
        ListInfo listInfo = getGroup(groupPosition);
        return (listInfo == null) ? 0 : listInfo.getCount();
    }

    @Override
    @Nullable
    public ListInfo getGroup(int groupPosition) {
        return (groupPosition >= 0 && groupPosition < m_list.size())
                ? m_list.get(groupPosition) : null;
    }

    @Override
    @Nullable
    public Map.Entry<String, String> getChild(int groupPosition, int childPosition) {
        Map<String, String> map = childMap(groupPosition);
        if (map == null || childPosition < 0 || childPosition >= map.size())
            return null;
        Iterator<Map.Entry<String, String>> it = map.entrySet().iterator();
        for (int idx = 0; idx < childPosition; idx++)
            it.next();
        return it.next();
    }

    @Override
    public long getGroupId(int groupPosition) {
        return groupPosition;
    }

    @Override
    public long getChildId(int groupPosition, int childPosition) {
        return childPosition;
    }

    @Override
    public boolean hasStableIds() {
        return false;
    }

    @Override
    public boolean isChildSelectable(int groupPosition, int childPosition) {
        return true;
    }

    /**
     * Generate summary (group row) presentation view object.
     */
    @Override
    public View getGroupView(int groupPosition, boolean isExpanded,
            View convertView, ViewGroup parent) {
        ListInfo listInfo = m_list.get(groupPosition);

        View summaryView = convertView;
        if (null == summaryView) {
            summaryView = m_inflater.inflate(m_layoutId, parent, false);
        }

        TextView textView = Ui.viewById(summaryView, R.id.buildField);
        textView.setText(groupFieldText(groupPosition, listInfo));
        textView.setPadding(GROUP_PAD_LEFT, 0, 0, 0);
        if (m_monoGroups)
            textView.setTypeface(Typeface.MONOSPACE);

        textView = Ui.viewById(summaryView, R.id.buildValue);
        textView.setText(listInfo.valueStr());

        String text = listInfo.fieldStr();
        if (listInfo.valueStr() != null)
            text += listInfo.valueStr();
        boolean match = m_filterGroups && matches(text);
        summaryView.setBackgroundColor(match ? Utils.ROW_COLOR_MATCH : rowColor(groupPosition));

        if (m_toggleListView != null) {
            summaryView.setTag(groupPosition);
            summaryView.setOnClickListener(this);
        }
        return summaryView;
    }

    /**
     * Generated expanded detail (child row) view object.
     */
    @Override
    public View getChildView(int groupPosition, int childPosition, boolean isLastChild,
            View convertView, ViewGroup parent) {
        View expandView = convertView;
        Map.Entry<String, String> entry = getChild(groupPosition, childPosition);
        if (entry == null) {
            return (expandView != null) ? expandView
                    : m_inflater.inflate(m_layoutId, parent, false);
        }

        String key = entry.getKey();
        String val = childValueText(entry.getValue());
        if (null == expandView) {
            expandView = m_inflater.inflate(childLayoutId(key, val), parent, false);
        }

        TextView textView = Ui.viewById(expandView, R.id.buildField);
        textView.setText(key);
        textView.setPadding(CHILD_PAD_LEFT, 0, 0, 0);
        if (m_monoChildren)
            textView.setTypeface(Typeface.MONOSPACE);

        textView = Ui.viewById(expandView, R.id.buildValue);
        textView.setText(val);

        boolean match = matches(key + val);
        expandView.setBackgroundColor(match ? Utils.ROW_COLOR_MATCH : rowColor(groupPosition));
        return expandView;
    }

    @Override
    public void onClick(View view) {
        if (m_toggleListView == null || !(view.getTag() instanceof Integer))
            return;
        int grpPos = (Integer) view.getTag();
        if (m_toggleListView.isGroupExpanded(grpPos))
            m_toggleListView.collapseGroup(grpPos);
        else
            m_toggleListView.expandGroup(grpPos);
    }
}
