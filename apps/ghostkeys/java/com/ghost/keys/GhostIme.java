package com.ghost.keys;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.inputmethodservice.InputMethodService;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.util.Log;
import android.widget.TextView;

import java.util.List;

public class GhostIme extends InputMethodService
        implements KeyboardView.Listener, ClipboardManager.OnPrimaryClipChangedListener {

    private static final String TAG = "GhostKeys";

    private KeyboardView kv;
    private FrameLayout root;
    private LinearLayout panel;
    private LinearLayout panelList;
    private ClipStore store;
    private ClipboardManager cm;

    private final Layouts.Layout en = Layouts.english();
    private final Layouts.Layout ar = Layouts.arabic();
    private final Layouts.Layout sym = Layouts.symbols();
    private final Layouts.Layout sym2 = Layouts.symbols2();

    private boolean arabic;
    private boolean dark;

    @Override
    public void onCreate() {
        super.onCreate();
        final Thread.UncaughtExceptionHandler prev = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler(new Thread.UncaughtExceptionHandler() {
            @Override
            public void uncaughtException(Thread t, Throwable e) {
                Log.e(TAG, "uncaught in " + t.getName(), e);
                if (prev != null) prev.uncaughtException(t, e);
            }
        });
        store = new ClipStore(this);
        cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
    }

    @Override
    public View onCreateInputView() {
        root = new FrameLayout(this);
        panel = null;
        panelList = null;
        kv = new KeyboardView(this);
        kv.setListener(this);
        kv.setLayout(arabic ? ar : en);
        root.addView(kv, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return root;
    }

    @Override
    public void onStartInputView(EditorInfo info, boolean restarting) {
        super.onStartInputView(info, restarting);
        try {
            dark = (getResources().getConfiguration().uiMode
                    & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
            if (kv != null) kv.setDark(dark);
            hidePanel();
            if (cm != null) {
                cm.removePrimaryClipChangedListener(this);
                cm.addPrimaryClipChangedListener(this);
                captureCurrentClip();
            }
        } catch (Throwable e) {
            Log.w(TAG, "start view failed", e);
        }
    }

    private void captureCurrentClip() {
        try {
            ClipData clip = cm.getPrimaryClip();
            if (clip == null || clip.getItemCount() == 0) return;
            ClipData.Item item = clip.getItemAt(0);
            CharSequence t = item.getText();
            if (t == null) t = item.getHtmlText();
            if (t == null && item.getUri() != null) t = item.getUri().toString();
            if (t != null) store.add(t.toString());
        } catch (Throwable ignored) {
        }
    }

    @Override
    public void onFinishInputView(boolean finishingInput) {
        super.onFinishInputView(finishingInput);
        if (cm != null) cm.removePrimaryClipChangedListener(this);
    }

    @Override
    public boolean onEvaluateFullscreenMode() {
        return false;
    }

    @Override
    public void onPrimaryClipChanged() {
        try {
            if (cm == null) return;
            ClipData clip = cm.getPrimaryClip();
            if (clip == null || clip.getItemCount() == 0) return;
            ClipData.Item item = clip.getItemAt(0);
            CharSequence t = item.getText();
            if (t == null) t = item.getHtmlText();
            if (t == null && item.getUri() != null) t = item.getUri().toString();
            if (t != null) store.add(t.toString());
        } catch (Throwable e) {
            Log.w(TAG, "clipboard read failed", e);
        }
    }

    private long lastSpace;

    @Override
    public void onText(String s) {
        try {
            InputConnection ic = getCurrentInputConnection();
            if (ic == null) return;
            if (" ".equals(s)) {
                long now = android.os.SystemClock.uptimeMillis();
                if (now - lastSpace < 400) {
                    ic.deleteSurroundingText(1, 0);
                    ic.commitText(". ", 1);
                    lastSpace = 0;
                    return;
                }
                lastSpace = now;
            } else {
                lastSpace = 0;
            }
            ic.commitText(s, 1);
        } catch (Throwable e) {
            Log.w(TAG, "commit failed", e);
        }
    }

    @Override
    public void onAction(int action) {
        try {
            handleAction(action);
        } catch (Throwable e) {
            Log.w(TAG, "action failed", e);
        }
    }

    private void handleAction(int action) {
        InputConnection ic = getCurrentInputConnection();
        switch (action) {
            case Layouts.A_BACKSPACE:
                if (ic != null) {
                    CharSequence sel = ic.getSelectedText(0);
                    if (sel != null && sel.length() > 0) ic.commitText("", 1);
                    else ic.deleteSurroundingText(1, 0);
                }
                break;
            case Layouts.A_ENTER:
                if (ic != null) {
                    ic.sendKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER));
                    ic.sendKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER));
                }
                break;
            case Layouts.A_SYM:
                if (kv != null) kv.setLayout(sym);
                break;
            case Layouts.A_SYM2:
                if (kv != null) kv.setLayout(sym2);
                break;
            case Layouts.A_ALPHA:
                if (kv != null) kv.setLayout(arabic ? ar : en);
                break;
            default:
                break;
        }
    }

    @Override
    public void onLanguageSwitch(int direction) {
        arabic = !arabic;
        if (kv != null) kv.setLayout(arabic ? ar : en);
    }

    @Override
    public void onClipButton() {
        try {
            togglePanel();
        } catch (Throwable e) {
            Log.w(TAG, "panel failed", e);
        }
    }

    private void togglePanel() {
        if (panel == null) buildPanel();
        if (panel.getVisibility() == View.VISIBLE) {
            hidePanel();
        } else {
            refreshPanel();
            panel.setVisibility(View.VISIBLE);
        }
    }

    @Override
    public void onHideButton() {
        requestHideSelf(0);
    }

    private int dp(float v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }

    private void buildPanel() {
        panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setBackgroundColor(dark ? 0xFF121116 : 0xFFEFEDF4);
        panel.setPadding(dp(10), dp(8), dp(10), dp(8));

        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);

        TextView title = new TextView(this);
        title.setText("Clipboard");
        title.setTextSize(15);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        title.setTextColor(dark ? 0xFFEFEAF7 : 0xFF1B1A20);
        head.addView(title, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView clear = new TextView(this);
        clear.setText("Clear all");
        clear.setTextSize(13);
        clear.setPadding(dp(10), dp(6), dp(10), dp(6));
        clear.setTextColor(dark ? 0xFFB9A8FF : 0xFF6750A4);
        clear.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                store.clear();
                refreshPanel();
            }
        });
        head.addView(clear);

        panel.addView(head, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        ScrollView sv = new ScrollView(this);
        panelList = new LinearLayout(this);
        panelList.setOrientation(LinearLayout.VERTICAL);
        sv.addView(panelList);
        panel.addView(sv, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        int ph = kv != null && kv.getHeight() > 0 ? kv.getHeight() : dp(270);
        root.addView(panel, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ph));
    }

    private void refreshPanel() {
        if (panelList == null) return;
        panelList.removeAllViews();
        List<String> items = store.list();
        if (items.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText("Nothing saved yet");
            empty.setTextSize(13);
            empty.setPadding(dp(4), dp(16), dp(4), dp(4));
            empty.setTextColor(dark ? 0xFF8F88A0 : 0xFF6E6880);
            panelList.addView(empty);
            return;
        }
        for (final String s : items) {
            TextView row = new TextView(this);
            row.setText(s);
            row.setTextSize(14);
            row.setMaxLines(3);
            row.setPadding(dp(14), dp(10), dp(14), dp(10));
            row.setTextColor(dark ? 0xFFEFEAF7 : 0xFF1B1A20);
            GradientDrawable bg = new GradientDrawable();
            bg.setCornerRadius(dp(12));
            bg.setColor(dark ? 0xFF24232A : 0xFFFFFFFF);
            row.setBackground(bg);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = dp(6);
            row.setLayoutParams(lp);
            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    onText(s);
                    hidePanel();
                }
            });
            row.setOnLongClickListener(new View.OnLongClickListener() {
                @Override
                public boolean onLongClick(View v) {
                    store.remove(s);
                    refreshPanel();
                    return true;
                }
            });
            panelList.addView(row);
        }
    }

    private void hidePanel() {
        if (panel != null) panel.setVisibility(View.GONE);
    }
}
