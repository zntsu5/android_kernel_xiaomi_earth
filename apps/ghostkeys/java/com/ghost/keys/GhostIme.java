package com.ghost.keys;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.res.Configuration;
import android.media.AudioManager;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.inputmethodservice.InputMethodService;
import android.util.Log;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

public class GhostIme extends InputMethodService
        implements KeyboardView.Listener, ClipboardManager.OnPrimaryClipChangedListener {

    private static final String TAG = "GhostKeys";

    private KeyboardView kv;
    private FrameLayout root;
    private LinearLayout panel;
    private LinearLayout panelList;
    private ClipStore store;
    private Phrases phrases;
    private AudioManager am;
    private Suggestions sugg;
    private ClipboardManager cm;

    private Layouts.Layout en = Layouts.english();
    private Layouts.Layout ar = Layouts.arabic();
    private final Layouts.Layout sym = Layouts.symbols();
    private final Layouts.Layout sym2 = Layouts.symbols2();
    private final Layouts.Layout har = Layouts.harakat();

    private boolean arabic;
    private boolean dark;
    private String word = "";
    private String calcExpr = "";
    private String calcResult = "";
    private TextView calcView;
    private SpeechRecognizer recognizer;
    private long lastSpace;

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
        phrases = new Phrases(this);
        am = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
        sugg = new Suggestions(this);
        cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
    }

    @Override
    public View onCreateInputView() {
        root = new FrameLayout(this);
        panel = null;
        panelList = null;
        rebuildLayouts();
        kv = new KeyboardView(this);
        kv.setListener(this);
        kv.setLayout(arabic ? ar : en);
        kv.setLanguage(arabic ? "\u0639" : "EN");
        root.addView(kv, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return root;
    }

    @Override
    public void onStartInputView(EditorInfo info, boolean restarting) {
        super.onStartInputView(info, restarting);
        try {
            boolean systemDark = (getResources().getConfiguration().uiMode
                    & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
            int mode = Prefs.theme(this);
            dark = mode == Prefs.THEME_DARK || (mode == Prefs.THEME_SYSTEM && systemDark);
            rebuildLayouts();
            if (kv != null) {
                kv.applyPrefs();
                kv.setDark(dark);
                kv.setSuggestions(null);
            }
            word = "";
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

    @Override
    public void onFinishInputView(boolean finishingInput) {
        super.onFinishInputView(finishingInput);
        if (recognizer != null) {
            try {
                recognizer.cancel();
            } catch (Throwable ignored) {
            }
        }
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
            CharSequence t = clipText(clip);
            if (t != null) store.add(t.toString());
        } catch (Throwable e) {
            Log.w(TAG, "clipboard read failed", e);
        }
    }

    private CharSequence clipText(ClipData clip) {
        ClipData.Item item = clip.getItemAt(0);
        CharSequence t = item.getText();
        if (t == null) t = item.getHtmlText();
        if (t == null && item.getUri() != null) t = item.getUri().toString();
        return t;
    }

    private void captureCurrentClip() {
        try {
            ClipData clip = cm.getPrimaryClip();
            if (clip == null || clip.getItemCount() == 0) return;
            CharSequence t = clipText(clip);
            if (t != null) store.add(t.toString());
        } catch (Throwable ignored) {
        }
    }

    @Override
    public void onText(String s) {
        try {
            InputConnection ic = getCurrentInputConnection();
            if (ic == null) return;
            click();
            if (" ".equals(s)) {
                long now = android.os.SystemClock.uptimeMillis();
                if (now - lastSpace < 400) {
                    ic.deleteSurroundingText(1, 0);
                    ic.commitText(". ", 1);
                    lastSpace = 0;
                    word = "";
                    updateSuggestions();
                    return;
                }
                lastSpace = now;
                if (word.length() > 0) {
                    String ph = phrases.expand(word);
                    if (ph != null) {
                        ic.deleteSurroundingText(word.length(), 0);
                        ic.commitText(ph.endsWith(" ") ? ph : ph + " ", 1);
                        word = "";
                        updateSuggestions();
                        return;
                    }
                    if (word.length() > 1) sugg.learn(word);
                }
                word = "";
            } else if (s.length() == 1 && Character.isLetter(s.charAt(0))) {
                lastSpace = 0;
                if (!arabic && Prefs.autoCap(this)) s = autoCap(ic, s);
                word = word + s;
            } else {
                lastSpace = 0;
                word = "";
            }
            ic.commitText(s, 1);
            updateSuggestions();
        } catch (Throwable e) {
            Log.w(TAG, "commit failed", e);
        }
    }

    private String autoCap(InputConnection ic, String s) {
        try {
            CharSequence before = ic.getTextBeforeCursor(3, 0);
            String b = before == null ? "" : before.toString().trim();
            if (b.isEmpty() || ".!?\n".indexOf(b.charAt(b.length() - 1)) >= 0) {
                return s.toUpperCase();
            }
        } catch (Throwable ignored) {
        }
        return s;
    }

    private void click() {
        if (am == null || !Prefs.sound(this)) return;
        try {
            am.playSoundEffect(AudioManager.FX_KEYPRESS_STANDARD, 0.6f);
        } catch (Throwable ignored) {
        }
    }

    private void rebuildLayouts() {
        en = Layouts.english(Prefs.numbers(this));
        ar = Layouts.arabic(Prefs.numbers(this));
    }

    private void updateSuggestions() {
        if (kv == null) return;
        if (!Prefs.suggestions(this) || word.isEmpty()) {
            kv.setSuggestions(null);
        } else {
            kv.setSuggestions(sugg.query(word, 3));
        }
    }

    @Override
    public void onSuggestion(String w) {
        try {
            InputConnection ic = getCurrentInputConnection();
            if (ic == null) return;
            if (word.length() > 0) ic.deleteSurroundingText(word.length(), 0);
            ic.commitText(w + " ", 1);
            sugg.learn(w);
            word = "";
            updateSuggestions();
        } catch (Throwable e) {
            Log.w(TAG, "suggestion failed", e);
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
                    if (sel != null && sel.length() > 0) {
                        ic.commitText("", 1);
                    } else {
                        ic.deleteSurroundingText(1, 0);
                    }
                }
                if (word.length() > 0) word = word.substring(0, word.length() - 1);
                updateSuggestions();
                break;
            case Layouts.A_ENTER:
                if (ic != null) {
                    ic.sendKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER));
                    ic.sendKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER));
                }
                if (word.length() > 1) sugg.learn(word);
                word = "";
                updateSuggestions();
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
            case Layouts.A_HAR:
                if (kv != null) kv.setLayout(har);
                break;
            case Layouts.A_AT:
                if (ic != null) ic.commitText("@", 1);
                word = "";
                updateSuggestions();
                togglePanel(PANEL_EMAIL);
                break;
            case Layouts.A_CALC:
                togglePanel(PANEL_CALC);
                break;
            case Layouts.A_LEFT:
                if (ic != null) arrow(ic, KeyEvent.KEYCODE_DPAD_LEFT);
                break;
            case Layouts.A_RIGHT:
                if (ic != null) arrow(ic, KeyEvent.KEYCODE_DPAD_RIGHT);
                break;
            case Layouts.A_VOICE:
                startVoice();
                break;
            default:
                break;
        }
    }

    @Override
    public void onGlide(String path) {
        try {
            String w = sugg.glide(path);
            if (w == null) return;
            InputConnection ic = getCurrentInputConnection();
            if (ic == null) return;
            click();
            ic.commitText(w + " ", 1);
            sugg.learn(w);
            word = "";
            updateSuggestions();
        } catch (Throwable e) {
            Log.w(TAG, "glide failed", e);
        }
    }

    @Override
    public void onLanguageSwitch(int direction) {
        arabic = !arabic;
        word = "";
        if (kv != null) {
            kv.setLayout(arabic ? ar : en);
            kv.setSuggestions(null);
            kv.setLanguage(arabic ? "\u0639" : "EN");
        }
    }

    @Override
    public void onHideButton() {
        requestHideSelf(0);
    }

    private static final int PANEL_CLIPS = 1;
    private static final int PANEL_EMOJI = 2;
    private static final int PANEL_EDIT = 3;
    private static final int PANEL_CALC = 4;
    private static final int PANEL_EMAIL = 5;
    private static final String RECENT_KEY = "emoji_recent";
    private int panelKind;

    private static final String EMOJIS =
            "\uD83D\uDE00 \uD83D\uDE03 \uD83D\uDE04 \uD83D\uDE01 \uD83D\uDE06 \uD83D\uDE05 \uD83D\uDE02 \uD83E\uDD23 "
          + "\uD83D\uDE0A \uD83D\uDE07 \uD83D\uDE42 \uD83D\uDE43 \uD83D\uDE09 \uD83D\uDE0C \uD83D\uDE0D \uD83E\uDD70 "
          + "\uD83D\uDE18 \uD83D\uDE17 \uD83D\uDE19 \uD83D\uDE1A \uD83D\uDE0B \uD83D\uDE1B \uD83D\uDE1D \uD83D\uDE1C "
          + "\uD83E\uDD2A \uD83E\uDD28 \uD83E\uDDD0 \uD83E\uDD13 \uD83D\uDE0E \uD83E\uDD73 \uD83D\uDE0F \uD83D\uDE12 "
          + "\uD83D\uDE1E \uD83D\uDE14 \uD83D\uDE1F \uD83D\uDE15 \uD83D\uDE41 \uD83D\uDE23 \uD83D\uDE16 \uD83D\uDE2B "
          + "\uD83D\uDE29 \uD83E\uDD7A \uD83D\uDE22 \uD83D\uDE2D \uD83D\uDE24 \uD83D\uDE20 \uD83D\uDE21 \uD83E\uDD2C "
          + "\uD83E\uDD2F \uD83D\uDE33 \uD83E\uDD75 \uD83E\uDD76 \uD83D\uDE31 \uD83D\uDE28 \uD83D\uDE30 \uD83D\uDE25 "
          + "\uD83D\uDE13 \uD83E\uDD17 \uD83E\uDD14 \uD83E\uDD2D \uD83E\uDD2B \uD83E\uDD25 \uD83D\uDE36 \uD83D\uDE10 "
          + "\uD83D\uDE11 \uD83D\uDE2C \uD83D\uDE44 \uD83D\uDE2F \uD83D\uDE26 \uD83D\uDE27 \uD83D\uDE2E \uD83D\uDE32 "
          + "\uD83E\uDD71 \uD83D\uDE34 \uD83E\uDD24 \uD83D\uDE2A \uD83D\uDE35 \uD83E\uDD10 \uD83E\uDD74 \uD83E\uDD22 "
          + "\uD83E\uDD2E \uD83E\uDD27 \uD83D\uDE37 \uD83E\uDD12 \uD83E\uDD15 \uD83E\uDD11 \uD83E\uDD20 \uD83D\uDE08 "
          + "\uD83D\uDC7F \uD83D\uDC7B \uD83D\uDC80 \uD83D\uDC7D \uD83E\uDD16 \uD83D\uDCA9 "
          + "\uD83D\uDC4D \uD83D\uDC4E \uD83D\uDC4C \u270C\uFE0F \uD83E\uDD1E \uD83E\uDD1F \uD83E\uDD18 \uD83E\uDD19 "
          + "\uD83D\uDC48 \uD83D\uDC49 \uD83D\uDC46 \uD83D\uDC47 \u261D\uFE0F \u270B \uD83E\uDD1A \uD83D\uDD96 "
          + "\uD83D\uDC4B \uD83E\uDD1D \uD83D\uDE4F \uD83D\uDCAA \uD83E\uDD1B \uD83D\uDC4F \uD83D\uDC50 "
          + "\u2764\uFE0F \uD83E\uDDE1 \uD83D\uDC9B \uD83D\uDC9A \uD83D\uDC99 \uD83D\uDC9C \uD83D\uDDA4 \uD83E\uDD0D "
          + "\uD83D\uDC94 \u2763\uFE0F \uD83D\uDC95 \uD83D\uDC9E \uD83D\uDC93 \uD83D\uDC97 \uD83D\uDC96 \uD83D\uDC98 "
          + "\uD83D\uDD25 \u2728 \u2B50 \uD83C\uDF1F \uD83D\uDCAB \u26A1 \uD83D\uDCA5 \uD83D\uDCA6 "
          + "\uD83C\uDF89 \uD83C\uDF8A \uD83C\uDF88 \uD83C\uDF81 \uD83C\uDFC6 \uD83E\uDD47 \uD83C\uDFAF \u2705 "
          + "\u274C \u26A0\uFE0F \u2753 \u2757 \uD83D\uDCAF \uD83D\uDC4C "
          + "\uD83C\uDF39 \uD83C\uDF38 \uD83C\uDF3A \uD83C\uDF3B \uD83C\uDF37 \uD83C\uDF31 \uD83C\uDF32 \uD83C\uDF33 "
          + "\uD83C\uDF34 \uD83C\uDF35 \uD83C\uDF40 \uD83C\uDF41 \uD83C\uDF42 "
          + "\uD83D\uDC36 \uD83D\uDC31 \uD83D\uDC2D \uD83D\uDC39 \uD83D\uDC30 \uD83E\uDD8A \uD83D\uDC3B \uD83D\uDC3C "
          + "\uD83D\uDC28 \uD83D\uDC2F \uD83E\uDD81 \uD83D\uDC2E \uD83D\uDC37 \uD83D\uDC38 \uD83D\uDC35 \uD83D\uDC14 "
          + "\uD83D\uDC27 \uD83D\uDC26 \uD83E\uDD85 \uD83E\uDD8B \uD83D\uDC1D \uD83D\uDC22 \uD83D\uDC0D \uD83D\uDC19 "
          + "\uD83E\uDD80 \uD83D\uDC2C \uD83D\uDC33 "
          + "\uD83C\uDF4E \uD83C\uDF4A \uD83C\uDF4B \uD83C\uDF4C \uD83C\uDF49 \uD83C\uDF47 \uD83C\uDF53 \uD83C\uDF52 "
          + "\uD83C\uDF51 \uD83C\uDF4D \uD83E\uDD5D \uD83C\uDF45 \uD83E\uDD51 \uD83C\uDF5E \uD83E\uDDC0 \uD83C\uDF57 "
          + "\uD83C\uDF54 \uD83C\uDF5F \uD83C\uDF55 \uD83C\uDF2D \uD83C\uDF7F \uD83C\uDF69 \uD83C\uDF6A \uD83C\uDF82 "
          + "\uD83C\uDF70 \uD83C\uDF6B \uD83C\uDF6C \uD83C\uDF6D \u2615 \uD83C\uDF75 \uD83C\uDF7A \uD83C\uDF77 "
          + "\u26BD \uD83C\uDFC0 \uD83C\uDFC8 \u26BE \uD83C\uDFBE \uD83C\uDFD0 \uD83C\uDFB1 \uD83C\uDFD3 "
          + "\uD83C\uDFB8 \uD83C\uDFB9 \uD83C\uDFBA \uD83C\uDFBB \uD83E\uDD41 \uD83C\uDFA4 \uD83C\uDFA7 "
          + "\uD83D\uDCF1 \uD83D\uDCBB \u2328\uFE0F \uD83D\uDDA5 \uD83D\uDCF7 \uD83D\uDCF9 \uD83C\uDFA5 \uD83D\uDCFA "
          + "\u23F0 \u231A \uD83D\uDCA1 \uD83D\uDD0B \uD83D\uDD0C \uD83D\uDCB0 \uD83D\uDCB3 \uD83D\uDCE6 "
          + "\uD83D\uDCEB \uD83D\uDCEC \uD83D\uDCDD \uD83D\uDCD6 \uD83D\uDCDA \u270F\uFE0F \uD83D\uDCCC \uD83D\uDCCE "
          + "\uD83D\uDD12 \uD83D\uDD11 \uD83D\uDD28 \uD83D\uDD27 \uD83D\uDD17 \uD83D\uDCCA \uD83D\uDCC8 \uD83D\uDCC9 "
          + "\uD83D\uDCC5 \uD83D\uDE97 \uD83D\uDE95 \uD83D\uDE8C \uD83D\uDE93 \uD83D\uDE91 \uD83D\uDE92 \uD83D\uDEB2 "
          + "\uD83D\uDEF5 \uD83C\uDFCD \u2708\uFE0F \uD83D\uDE80 \uD83D\uDEF8 \uD83D\uDE81 \u26F5 \uD83D\uDEA4 "
          + "\uD83C\uDFE0 \uD83C\uDFE1 \uD83C\uDFE2 \uD83C\uDFE5 \uD83C\uDFE6 \uD83C\uDFE8 \uD83C\uDFEB \uD83D\uDD4C";

    @Override
    public void onClipButton() {
        try {
            togglePanel(PANEL_CLIPS);
        } catch (Throwable e) {
            Log.w(TAG, "panel failed", e);
        }
    }

    @Override
    public void onEmojiButton() {
        try {
            togglePanel(PANEL_EMOJI);
        } catch (Throwable e) {
            Log.w(TAG, "emoji panel failed", e);
        }
    }

    @Override
    public void onSettingsButton() {
        openSettings();
    }

    @Override
    public void onCalcButton() {
        try {
            togglePanel(PANEL_CALC);
        } catch (Throwable e) {
            Log.w(TAG, "calc panel failed", e);
        }
    }

    @Override
    public void onEditButton() {
        try {
            togglePanel(PANEL_EDIT);
        } catch (Throwable e) {
            Log.w(TAG, "edit panel failed", e);
        }
    }

    private void togglePanel(int kind) {
        if (panel != null && panel.getVisibility() == View.VISIBLE && panelKind == kind) {
            hidePanel();
            return;
        }
        buildPanel(kind);
        panelKind = kind;
        panel.setVisibility(View.VISIBLE);
    }

    private int dp(float v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }

    private void buildPanel(int kind) {
        if (panel != null && panel.getParent() != null) {
            ((ViewGroup) panel.getParent()).removeView(panel);
        }
        panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setBackgroundColor(dark ? 0xFF121116 : 0xFFEFEDF4);
        panel.setPadding(dp(10), dp(6), dp(10), dp(6));

        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);

        TextView title = new TextView(this);
        title.setText(Str.t(this, kind == PANEL_EMOJI ? "p_emoji"
                : kind == PANEL_EDIT ? "p_edit"
                : kind == PANEL_CALC ? "p_calc"
                : kind == PANEL_EMAIL ? "p_email" : "p_clip"));
        title.setTextSize(15);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        title.setTextColor(dark ? 0xFFEFEAF7 : 0xFF1B1A20);
        head.addView(title, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView settings = new TextView(this);
        settings.setText(Str.t(this, "p_settings"));
        settings.setTextSize(13);
        settings.setPadding(dp(10), dp(6), dp(10), dp(6));
        settings.setTextColor(dark ? 0xFFB9A8FF : 0xFF6750A4);
        settings.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openSettings();
            }
        });
        head.addView(settings);

        if (kind == PANEL_CLIPS) {
            TextView clear = new TextView(this);
            clear.setText(Str.t(this, "p_clear"));
            clear.setTextSize(13);
            clear.setPadding(dp(10), dp(6), dp(10), dp(6));
            clear.setTextColor(dark ? 0xFFB9A8FF : 0xFF6750A4);
            clear.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    store.clear();
                    refreshClips();
                }
            });
            head.addView(clear);
        }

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

        if (kind == PANEL_EMOJI) refreshEmoji();
        else if (kind == PANEL_EDIT) refreshEdit();
        else if (kind == PANEL_CALC) refreshCalc();
        else if (kind == PANEL_EMAIL) refreshEmail();
        else refreshClips();
    }

    private void refreshEmail() {
        if (panelList == null) return;
        panelList.removeAllViews();
        String[] domains = {"gmail.com", "yahoo.com", "outlook.com", "hotmail.com",
                "icloud.com", "proton.me", "live.com", "me.com"};
        LinearLayout row = null;
        for (int i = 0; i < domains.length; i++) {
            if (i % 2 == 0) {
                row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                panelList.addView(row, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            }
            final String d = domains[i];
            TextView b = tile(d, 15);
            b.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    onText(d);
                    hidePanel();
                }
            });
            row.addView(b, cellParams(46));
        }
    }

    private void refreshCalc() {
        if (panelList == null) return;
        panelList.removeAllViews();

        calcView = new TextView(this);
        calcView.setTextSize(24);
        calcView.setGravity(Gravity.END);
        calcView.setPadding(dp(16), dp(12), dp(16), dp(12));
        calcView.setTextColor(dark ? 0xFFEFEAF7 : 0xFF1B1A20);
        GradientDrawable dbg = new GradientDrawable();
        dbg.setCornerRadius(dp(12));
        dbg.setColor(dark ? 0xFF24232A : 0xFFFFFFFF);
        calcView.setBackground(dbg);
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        dlp.bottomMargin = dp(6);
        calcView.setLayoutParams(dlp);
        panelList.addView(calcView);
        updateCalc();

        String[][] grid = {
                {"C", "\u232B", "(", ")"},
                {"7", "8", "9", "\u00F7"},
                {"4", "5", "6", "\u00D7"},
                {"1", "2", "3", "\u2212"},
                {"0", ".", "=", "+"}
        };
        for (String[] r : grid) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            panelList.addView(row, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            for (String key : r) {
                final String k = key;
                TextView b = tile(key, 19);
                b.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        calcKey(k);
                    }
                });
                row.addView(b, cellParams(44));
            }
        }

        TextView insert = tile("Insert result", 15);
        insert.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!calcResult.isEmpty()) {
                    onText(calcResult);
                    hidePanel();
                }
            }
        });
        LinearLayout.LayoutParams ilp = cellParams(44);
        ilp.topMargin = dp(4);
        panelList.addView(insert, ilp);
    }

    private TextView tile(String text, int size) {
        TextView b = new TextView(this);
        b.setText(text);
        b.setTextSize(size);
        b.setGravity(Gravity.CENTER);
        b.setTextColor(dark ? 0xFFEFEAF7 : 0xFF1B1A20);
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(12));
        bg.setColor(dark ? 0xFF24232A : 0xFFFFFFFF);
        b.setBackground(bg);
        return b;
    }

    private LinearLayout.LayoutParams cellParams(int heightDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(heightDp), 1f);
        lp.setMargins(dp(3), dp(3), dp(3), dp(3));
        return lp;
    }

    private void calcKey(String k) {
        if ("C".equals(k)) {
            calcExpr = "";
            calcResult = "";
        } else if ("\u232B".equals(k)) {
            if (calcExpr.length() > 0) calcExpr = calcExpr.substring(0, calcExpr.length() - 1);
            calcResult = "";
        } else if ("=".equals(k)) {
            calcResult = Calc.eval(calcExpr);
        } else {
            calcExpr = calcExpr + k;
            calcResult = "";
        }
        updateCalc();
    }

    private void updateCalc() {
        if (calcView == null) return;
        String shown = calcExpr.isEmpty() ? "0" : calcExpr;
        if (!calcResult.isEmpty()) shown = shown + "\n= " + calcResult;
        calcView.setText(shown);
    }

    private void refreshEdit() {
        if (panelList == null) return;
        panelList.removeAllViews();
        String[] labels = {Str.t(this, "p_copy"), Str.t(this, "p_cut"), Str.t(this, "p_paste"),
                Str.t(this, "p_select"), Str.t(this, "p_undo"), "\u25C0", "\u25B6"};
        LinearLayout row = null;
        for (int i = 0; i < labels.length; i++) {
            if (i % 4 == 0) {
                row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                panelList.addView(row, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            }
            final int what = i + 1;
            TextView b = new TextView(this);
            b.setText(labels[i]);
            b.setTextSize(14);
            b.setGravity(Gravity.CENTER);
            b.setTextColor(dark ? 0xFFEFEAF7 : 0xFF1B1A20);
            GradientDrawable bg = new GradientDrawable();
            bg.setCornerRadius(dp(12));
            bg.setColor(dark ? 0xFF24232A : 0xFFFFFFFF);
            b.setBackground(bg);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(46), 1f);
            lp.setMargins(dp(3), dp(3), dp(3), dp(3));
            b.setLayoutParams(lp);
            b.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    editAction(what);
                }
            });
            row.addView(b);
        }
    }

    private void editAction(int what) {
        try {
            InputConnection ic = getCurrentInputConnection();
            if (ic == null) return;
            switch (what) {
                case 1:
                    ic.performContextMenuAction(android.R.id.copy);
                    break;
                case 2:
                    ic.performContextMenuAction(android.R.id.cut);
                    break;
                case 3:
                    ic.performContextMenuAction(android.R.id.paste);
                    break;
                case 4:
                    ic.performContextMenuAction(android.R.id.selectAll);
                    break;
                case 5:
                    ic.performContextMenuAction(android.R.id.undo);
                    break;
                case 6:
                    arrow(ic, KeyEvent.KEYCODE_DPAD_LEFT);
                    break;
                case 7:
                    arrow(ic, KeyEvent.KEYCODE_DPAD_RIGHT);
                    break;
                default:
                    break;
            }
        } catch (Throwable e) {
            Log.w(TAG, "edit action failed", e);
        }
    }

    private void startVoice() {
        try {
            if (checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)
                    != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                Intent i = new Intent(this, SettingsActivity.class);
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(i);
                return;
            }
            if (recognizer == null) {
                recognizer = SpeechRecognizer.createSpeechRecognizer(this);
                recognizer.setRecognitionListener(new RecognitionListener() {
                    @Override
                    public void onReadyForSpeech(android.os.Bundle params) {
                    }

                    @Override
                    public void onBeginningOfSpeech() {
                    }

                    @Override
                    public void onRmsChanged(float rmsdB) {
                    }

                    @Override
                    public void onBufferReceived(byte[] buffer) {
                    }

                    @Override
                    public void onEndOfSpeech() {
                    }

                    @Override
                    public void onError(int error) {
                        Log.w(TAG, "voice error " + error);
                    }

                    @Override
                    public void onResults(android.os.Bundle results) {
                        try {
                            ArrayList<String> list = results.getStringArrayList(
                                    SpeechRecognizer.RESULTS_RECOGNITION);
                            if (list != null && !list.isEmpty()) {
                                String said = list.get(0);
                                if (said != null && !said.isEmpty()) onText(said + " ");
                            }
                        } catch (Throwable e) {
                            Log.w(TAG, "voice result failed", e);
                        }
                    }

                    @Override
                    public void onPartialResults(android.os.Bundle partial) {
                    }

                    @Override
                    public void onEvent(int type, android.os.Bundle params) {
                    }
                });
            }
            Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, arabic ? "ar-EG" : "en-US");
            i.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1);
            recognizer.startListening(i);
        } catch (Throwable e) {
            Log.w(TAG, "voice failed", e);
        }
    }

    private void arrow(InputConnection ic, int code) {
        ic.sendKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, code));
        ic.sendKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, code));
    }

    private List<String> recents() {
        List<String> out = new ArrayList<>();
        String raw = Prefs.get(this).getString(RECENT_KEY, "");
        for (String s : raw.split("\n")) if (!s.isEmpty()) out.add(s);
        return out;
    }

    private void pushRecent(String e) {
        List<String> r = recents();
        r.remove(e);
        r.add(0, e);
        while (r.size() > 16) r.remove(r.size() - 1);
        StringBuilder sb = new StringBuilder();
        for (String s : r) {
            if (sb.length() > 0) sb.append('\n');
            sb.append(s);
        }
        Prefs.get(this).edit().putString(RECENT_KEY, sb.toString()).apply();
    }

    private void refreshClips() {
        if (panelList == null) return;
        panelList.removeAllViews();
        List<String> items = store.list();
        if (items.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText(Str.t(this, "p_empty"));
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
            GradientDrawable bgd = new GradientDrawable();
            bgd.setCornerRadius(dp(12));
            bgd.setColor(dark ? 0xFF24232A : 0xFFFFFFFF);
            row.setBackground(bgd);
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
                    refreshClips();
                    return true;
                }
            });
            panelList.addView(row);
        }
    }

    private void refreshEmoji() {
        if (panelList == null) return;
        panelList.removeAllViews();

        List<String> recent = recents();
        if (!recent.isEmpty()) {
            TextView h = new TextView(this);
            h.setText(Str.t(this, "p_recent"));
            h.setTextSize(12);
            h.setPadding(dp(4), dp(4), dp(4), dp(2));
            h.setTextColor(dark ? 0xFF8F88A0 : 0xFF6E6880);
            panelList.addView(h);
            LinearLayout rr = new LinearLayout(this);
            rr.setOrientation(LinearLayout.HORIZONTAL);
            panelList.addView(rr, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            for (final String e : recent) {
                TextView cell = new TextView(this);
                cell.setText(e);
                cell.setTextSize(24);
                cell.setGravity(Gravity.CENTER);
                cell.setPadding(0, dp(7), 0, dp(7));
                cell.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        pushRecent(e);
                        onText(e);
                    }
                });
                rr.addView(cell, new LinearLayout.LayoutParams(0,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            }
        }

        String[] all = EMOJIS.split(" ");
        LinearLayout row = null;
        int col = 0;
        for (final String e : all) {
            if (e.isEmpty()) continue;
            if (col == 0) {
                row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                panelList.addView(row, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            }
            TextView cell = new TextView(this);
            cell.setText(e);
            cell.setTextSize(24);
            cell.setGravity(Gravity.CENTER);
            cell.setPadding(0, dp(7), 0, dp(7));
            cell.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    pushRecent(e);
                    onText(e);
                }
            });
            row.addView(cell, new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            col = (col + 1) % 8;
        }
    }

    private void hidePanel() {
        if (panel != null) panel.setVisibility(View.GONE);
    }

    private void openSettings() {
        try {
            Intent i = new Intent(this, SettingsActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Throwable e) {
            Log.w(TAG, "settings failed", e);
        }
    }
}
