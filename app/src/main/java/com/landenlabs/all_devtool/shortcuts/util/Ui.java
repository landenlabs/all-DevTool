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

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.net.MailTo;
import android.net.Uri;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Adapter;
import android.widget.ExpandableListView;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.FloatRange;
import androidx.fragment.app.FragmentActivity;

import java.lang.ref.WeakReference;
import java.util.function.Consumer;
import com.landenlabs.all_devtool.R;

@SuppressWarnings("Convert2Lambda")
public class Ui {

    public static final String HTML_CENTER_BOX = "<div style='min-height:128px;'><table height='100%%' width='100%%'><tr valign='middle'><td style='border: 2px solid; border-radius: 25px;'><center>%s</center></table></div>";

    @SuppressWarnings("unchecked")
    public static <E extends View> E viewById(View rootView, int id) {
        return rootView.findViewById(id);
    }

    public static <E extends View> E viewById(FragmentActivity fact, int id) {
        return fact.findViewById(id);
    }

    public static void ToastBig(Activity activity, String str) {
        LayoutInflater inflater = activity.getLayoutInflater();
        View layout = inflater.inflate(R.layout.toast_big, activity.findViewById(R.id.toast_layout_root));

        TextView text = Ui.viewById(layout, R.id.text);
        text.setText(str);

        Toast toast = new Toast(activity);
        toast.setGravity(Gravity.CENTER_VERTICAL, 0, 0);
        toast.setDuration(Toast.LENGTH_LONG);
        setToastView(toast, layout);
        toast.show();
    }

    /**
     * Custom toast view, deprecated in API 30 (blocked only when app is in background).
     * No replacement keeps the large centered toast, so keep it.
     */
    @SuppressWarnings("deprecation")
    private static void setToastView(Toast toast, View layout) {
        toast.setView(layout);
    }

    private static WeakReference<AlertDialog> s_lastMessageDialog;
    private static String s_lastMessage;

    /**
     * Show dismissible message dialog. If the same message is already showing, return that
     * dialog instead of stacking another copy on top of it.
     */
    public static AlertDialog ShowMessage(Activity activity, String message) {
        AlertDialog lastDialog = (s_lastMessageDialog != null) ? s_lastMessageDialog.get() : null;
        if (lastDialog != null && lastDialog.isShowing() && message.equals(s_lastMessage)) {
            return lastDialog;
        }
        AlertDialog dialog = new AlertDialog.Builder(activity).setMessage(message)
                .setPositiveButton("More", null)
                .setNegativeButton("Close", (dlg, which) -> dlg.dismiss())
                .setCancelable(true)
                .show();
        dialog.setCanceledOnTouchOutside(true);
        TextView textView = dialog.findViewById(android.R.id.message);
        if (textView != null) {
            textView.setSingleLine(false);
            textView.setTextSize(20);
        }
        s_lastMessageDialog = new WeakReference<>(dialog);
        s_lastMessage = message;
        return dialog;
    }

    /**
     * Dismiss message dialog shown by {@link #ShowMessage}.
     * @return true if a dialog was showing.
     */
    public static boolean dismissMessage() {
        AlertDialog lastDialog = (s_lastMessageDialog != null) ? s_lastMessageDialog.get() : null;
        if (lastDialog != null && lastDialog.isShowing()) {
            lastDialog.dismiss();
            return true;
        }
        return false;
    }

    public static AlertDialog ShowFileDlg(Activity activity, String message) {
        AlertDialog dialog = new AlertDialog.Builder(activity).setMessage(message)
                .setPositiveButton("More", null)
                .setNegativeButton("Close", null)
                .setNeutralButton("Disk", null)
                .show();
        dialog.setCanceledOnTouchOutside(true);
        TextView textView = dialog.findViewById(android.R.id.message);
        textView.setSingleLine(false);
        textView.setTextSize(20);
        return dialog;
    }

    @SuppressWarnings({"WeakerAccess"})
    public static Intent newEmailIntent(Context context, String address, String subject, String body, String cc) {
        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.putExtra(Intent.EXTRA_EMAIL, new String[]{address});
        intent.putExtra(Intent.EXTRA_TEXT, body);
        intent.putExtra(Intent.EXTRA_SUBJECT, subject);
        intent.putExtra(Intent.EXTRA_CC, cc);
        intent.setType("message/rfc822");
        return intent;
    }



    /**
     * Dump info about view and its children into StringBuffer returned.
     */
    public static StringBuilder dumpViews(View view, int level) {
        StringBuilder sb  = new StringBuilder();
        String prefix;
        for (int i = 0; i < level; i++) {
            sb.append("  ");
        }
        prefix = sb.toString();

        sb = new StringBuilder();
        sb.append(String.format("hasOnClick=%-5b focusable=%-5b inTouch=%-5b vis=%-5b shown=%-5b %2d ",
                view.hasOnClickListeners(),
                view.isFocusable(),
                view.isFocusableInTouchMode(),
                view.getVisibility() == View.VISIBLE,
                view.isShown(),
                level
        ));
        sb.append(prefix).append(view.getClass().getSimpleName());
        if (!TextUtils.isEmpty(view.getContentDescription())) {
            sb.append(" desc=").append(view.getContentDescription());
        }
        if (view instanceof TextView) {
            sb.append(" text=").append(((TextView)view).getText());
        }

        sb.append("\n");

        if (view instanceof ViewGroup) {
            ViewGroup viewGroup = (ViewGroup)view;
            for (int idx = 0; idx < viewGroup.getChildCount(); idx++){
                View child = viewGroup.getChildAt(idx);
                sb.append(dumpViews(child, level+1));
            }

            if (view instanceof ListView) {
                ExpandableListView expView = (ExpandableListView) view;
                Adapter adapter = expView.getAdapter();
                int cnt = adapter.getCount();
                for (int idx = 0; idx < cnt; idx++) {
                    Object obj = adapter.getItem(idx);
                    if (obj instanceof View) {
                        sb.append(dumpViews((View) obj, level + 1));
                    }
                }
            }
        }

        return sb;
    }


    /***
     * Display html message in webView in a dialog.
     * @param htmlStr html, or format string and argument.
     */
    public static void showWebMessage(final Context context, String... htmlStr) {
        String fullHtmlStr = (htmlStr.length > 1) ? String.format(htmlStr[0], htmlStr[1]) : htmlStr[0];
        showWebDialog(context, webView -> webView.loadDataWithBaseURL(
                "file:///android_asset/", fullHtmlStr, "text/html", "utf-8", null));
    }

    /***
     * Display image (url) in webView in a dialog.
     */
    public static void showWebImage(final Context context, String imagePath) {
        showWebDialog(context, webView -> webView.loadUrl(imagePath));
    }

    /**
     * Show zoomable WebView dialog. Links open in external browser, mailto: links open email app.
     */
    private static void showWebDialog(final Context context, Consumer<WebView> loader) {
        WebView webView = new WebView(context);
        webView.setBackgroundColor(Color.TRANSPARENT);
        webView.setBackgroundResource(R.drawable.about_bg);
        webView.getSettings().setBuiltInZoomControls(true);
        webView.setMinimumHeight(128 * 2);
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                String url = request.getUrl().toString();
                if (url.startsWith("mailto:")) {
                    MailTo mt = MailTo.parse(url);
                    context.startActivity(newEmailIntent(context, mt.getTo(), mt.getSubject(), mt.getBody(), mt.getCc()));
                } else {
                    context.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
                }
                return true;
            }
        });
        loader.accept(webView);

        new AlertDialog.Builder(context)
                .setView(webView)
                .setNegativeButton("Close", (dialog, id) -> dialog.dismiss())
                .show();
    }

    /**
     * Blends to colors according to target percent1.
     *
     * @param color1 first color to blend
     * @param color2 second color to blend
     * @param percent1  percent of color1
     *
     * @return blended color = (color1 * percent1) + (color2 * (1-percent1)
     */
    public static int blendColors(int color1, int color2, @FloatRange(from = 0, to = 1) float percent1) {
        float percent2 = (1f - percent1);
        float a = (Color.alpha(color1) * percent1) + (Color.alpha(color2) * percent2);
        float r = (Color.red(color1) * percent1) + (Color.red(color2) * percent2);
        float g = (Color.green(color1) * percent1) + (Color.green(color2) * percent2);
        float b = (Color.blue(color1) * percent1) + (Color.blue(color2) * percent2);
        return Color.argb((int) a, (int) r, (int) g, (int) b);
    }
}
