package com.ghost.keys;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.PopupWindow;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

public class KeyboardView extends View {

    private static final String TAG = "GhostKeys";

    public interface Listener {
        void onText(String s);
        void onAction(int action);
        void onLanguageSwitch(int direction);
        void onClipButton();
        void onEmojiButton();
        void onSettingsButton();
        void onEditButton();
        void onCalcButton();
        void onGlide(String path);
        void onHideButton();
        void onSuggestion(String word);
    }

    private final Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint keyPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint icon = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint hint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Handler handler = new Handler(Looper.getMainLooper());

    private Layouts.Layout layout;
    private Listener listener;
    private final List<RectF> rects = new ArrayList<>();
    private final List<Layouts.Key> keys = new ArrayList<>();
    private final List<String> suggestions = new ArrayList<>();
    private final List<RectF> suggRects = new ArrayList<>();
    private float viewWidth;

    private int pressed = -1;
    private boolean shift;
    private boolean dark;
    private boolean haptics = true;
    private int accent = 0xFF8B7CF6;

    private float downX, downY;
    private boolean swiped;
    private boolean moved;
    private boolean popupShown;
    private int bubbleIndex = -1;
    private boolean gliding;
    private int swipeDir;
    private String langLabel = "";
    private final StringBuilder glidePath = new StringBuilder();
    private final List<Float> trailX = new ArrayList<>();
    private final List<Float> trailY = new ArrayList<>();
    private final Paint trail = new Paint(Paint.ANTI_ALIAS_FLAG);
    private boolean popupVisible;
    private String[] popupAlts;
    private int popupIndex;
    private final List<RectF> popupRects = new ArrayList<>();
    private Runnable repeatRunnable;
    private Runnable longPressRunnable;

    private float keyH, gap, side, bottomPad, stripH, density;
    private float radiusPx, labelPx;
    private boolean borders;
    private int hapticMs, longPressMs;
    private boolean glideOn, swipeOn;
    private android.os.Vibrator vib;
    private final RectF clipBtn = new RectF();
    private final RectF hideBtn = new RectF();
    private final RectF emojiBtn = new RectF();
    private final RectF settingsBtn = new RectF();
    private final RectF editBtn = new RectF();

    public KeyboardView(Context c) {
        super(c);
        density = getResources().getDisplayMetrics().density;
        gap = Prefs.gapDp(c) * density;
        vib = (android.os.Vibrator) c.getSystemService(Context.VIBRATOR_SERVICE);
        side = 4 * density;
        bottomPad = 8 * density;
        stripH = 40 * density;
        keyH = Prefs.keyHeightDp(c) * density;
        haptics = Prefs.haptics(c);
        accent = Prefs.accent(c);
        setClickable(true);
        setFocusable(false);
        text.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        text.setTextAlign(Paint.Align.CENTER);
        hint.setTextAlign(Paint.Align.RIGHT);
        icon.setStyle(Paint.Style.STROKE);
        icon.setStrokeWidth(1.8f * density);
        icon.setStrokeCap(Paint.Cap.ROUND);
    }

    public void applyPrefs() {
        Context c = getContext();
        keyH = Prefs.keyHeightDp(c) * density;
        haptics = Prefs.haptics(c);
        accent = Prefs.accent(c);
        gap = Prefs.gapDp(c) * density;
        radiusPx = Prefs.radius(c) * density;
        labelPx = Prefs.labelSize(c) * density;
        borders = Prefs.borders(c);
        hapticMs = Prefs.hapticMs(c);
        longPressMs = Prefs.longPressMs(c);
        glideOn = Prefs.glide(c);
        swipeOn = Prefs.swipeLang(c);
        requestLayout();
        invalidate();
    }

    public void setDark(boolean d) {
        dark = d;
        invalidate();
    }

    public void setListener(Listener l) {
        listener = l;
    }

    public void setLayout(Layouts.Layout l) {
        layout = l;
        shift = false;
        pressed = -1;
        bubbleIndex = -1;
        popupVisible = false;
        popupShown = false;
        gliding = false;
        glidePath.setLength(0);
        trailX.clear();
        trailY.clear();
        requestLayout();
        invalidate();
    }

    public Layouts.Layout getLayout() {
        return layout;
    }

    public void setSuggestions(List<String> s) {
        suggestions.clear();
        if (s != null) suggestions.addAll(s);
        invalidate();
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        int w = MeasureSpec.getSize(widthSpec);
        int rows = layout == null ? 4 : layout.rows.size();
        float pref = Prefs.keyHeightDp(getContext()) * density;
        float maxKey = (getResources().getDisplayMetrics().heightPixels * 0.42f
                - stripH - (rows + 1) * gap - bottomPad) / rows;
        keyH = Math.max(30 * density, Math.min(pref, maxKey));
        int h = (int) (stripH + gap + rows * keyH + rows * gap + bottomPad);
        setMeasuredDimension(w, h);
        buildRects(w);
    }

    private void buildRects(int w) {
        rects.clear();
        keys.clear();
        suggRects.clear();
        if (layout == null || w <= 0) return;

        float iconW = 34 * density;
        float top = stripH + gap;
        float usable = Math.max(1, w - 2 * side);

        float badge = 34 * density;
        float slot = Math.max(iconW, (w - badge - side) / 5f);
        float iy = (stripH - iconW) / 2f;
        settingsBtn.set(badge + slot * 0 + (slot - iconW) / 2f, iy, badge + slot * 0 + (slot + iconW) / 2f, iy + iconW);
        editBtn.set(badge + slot * 1 + (slot - iconW) / 2f, iy, badge + slot * 1 + (slot + iconW) / 2f, iy + iconW);
        emojiBtn.set(badge + slot * 2 + (slot - iconW) / 2f, iy, badge + slot * 2 + (slot + iconW) / 2f, iy + iconW);
        clipBtn.set(badge + slot * 3 + (slot - iconW) / 2f, iy, badge + slot * 3 + (slot + iconW) / 2f, iy + iconW);
        hideBtn.set(badge + slot * 4 + (slot - iconW) / 2f, iy, badge + slot * 4 + (slot + iconW) / 2f, iy + iconW);

        viewWidth = w;
        layoutSuggestions();

        float unit = usable / Math.max(1, layout.units);
        for (List<Layouts.Key> row : layout.rows) {
            float x = side;
            for (Layouts.Key k : row) {
                float kw = k.span * unit;
                rects.add(new RectF(x, top, x + Math.max(1, kw - gap), top + keyH));
                keys.add(k);
                x += kw;
            }
            top += keyH + gap;
        }
    }

    private int color(int darkColor, int lightColor) {
        return dark ? darkColor : lightColor;
    }

    @Override
    protected void onDraw(Canvas c) {
        try {
            bg.setColor(color(0xFF121116, 0xFFEFEDF4));
            c.drawRect(0, 0, getWidth(), getHeight(), bg);
            if (layout == null) return;
            for (int i = 0; i < rects.size(); i++) drawKey(c, i);
            try {
                drawStrip(c);
            } catch (Throwable t) {
                Log.w(TAG, "strip failed", t);
            }
            if (swipeDir != 0) drawSwipeHint(c);
            if (gliding) drawTrail(c);
            if (bubbleIndex >= 0) drawBubble(c);
            if (popupVisible) drawPopup(c);
        } catch (Throwable t) {
            Log.e(TAG, "draw failed", t);
        }
    }

    private void layoutSuggestions() {
        suggRects.clear();
        if (suggestions == null || suggestions.isEmpty()) return;
        int n = Math.min(3, suggestions.size());
        float left = 6 * density;
        float right = (viewWidth > 0 ? viewWidth : getWidth()) - 6 * density;
        if (right <= left) return;
        float gap = 5 * density;
        float w = (right - left - gap * (n - 1)) / n;
        for (int i = 0; i < n; i++) {
            float l = left + i * (w + gap);
            suggRects.add(new RectF(l, 4 * density, l + w, stripH - 4 * density));
        }
    }

    private void drawStrip(Canvas c) {
        int shown = Math.min(Math.min(suggestions.size(), suggRects.size()), 3);
        for (int i = 0; i < shown; i++) {
            RectF r = suggRects.get(i);
            RectF chip = new RectF(r.left + 3 * density, r.top + 6 * density,
                    r.right - 3 * density, r.bottom - 6 * density);
            keyPaint.setColor(color(0xFF1C1B22, 0xFFE4E1EC));
            float chipRad = chip.height() * 0.34f;
            c.drawRoundRect(chip, chipRad, chipRad, keyPaint);

            text.setColor(color(0xFFEFEAF7, 0xFF1B1A20));
            text.setTextSize(15 * density);
            text.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            String s = suggestions.get(i);
            if (s.length() > 12) s = s.substring(0, 12) + "\u2026";
            float cy = r.centerY() - (text.descent() + text.ascent()) / 2f;
            c.drawText(s, r.centerX(), cy, text);
        }
        text.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));

        if (suggestions != null && !suggestions.isEmpty()) return;

        if (langLabel != null && !langLabel.isEmpty()) {
            text.setColor(color(0xFF7F7890, 0xFF8A83A0));
            text.setTextSize(12 * density);
            text.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            float ly = stripH / 2f - (text.descent() + text.ascent()) / 2f;
            c.drawText(langLabel, 12 * density, ly, text);
            text.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        }

        float s = 7 * density;
        int fg = color(0xFF9E97AE, 0xFF6E6880);

        float ex = emojiBtn.centerX();
        float ey = emojiBtn.centerY();
        icon.setColor(fg);
        icon.setStyle(Paint.Style.STROKE);
        c.drawCircle(ex, ey, s, icon);
        icon.setStyle(Paint.Style.FILL);
        c.drawCircle(ex - s * 0.35f, ey - s * 0.25f, s * 0.13f, icon);
        c.drawCircle(ex + s * 0.35f, ey - s * 0.25f, s * 0.13f, icon);
        icon.setStyle(Paint.Style.STROKE);
        RectF mouth = new RectF(ex - s * 0.45f, ey - s * 0.1f, ex + s * 0.45f, ey + s * 0.55f);
        c.drawArc(mouth, 20, 140, false, icon);

        float cx = clipBtn.centerX();
        float cy = clipBtn.centerY();
        RectF body = new RectF(cx - s, cy - s * 0.8f, cx + s, cy + s);
        c.drawRoundRect(body, 2 * density, 2 * density, icon);
        RectF tab = new RectF(cx - s * 0.4f, cy - s * 1.3f, cx + s * 0.4f, cy - s * 0.6f);
        c.drawRoundRect(tab, 1.5f * density, 1.5f * density, icon);

        float hx = hideBtn.centerX();
        float hy = hideBtn.centerY();
        c.drawLine(hx - 6 * density, hy - 2 * density, hx, hy + 4 * density, icon);
        c.drawLine(hx + 6 * density, hy - 2 * density, hx, hy + 4 * density, icon);

        float gx = settingsBtn.centerX();
        float gy = settingsBtn.centerY();
        float gs = s * 0.6f;
        c.drawCircle(gx, gy, gs, icon);
        c.drawCircle(gx, gy, gs * 0.4f, icon);
        for (int i = 0; i < 6; i++) {
            double a = i * Math.PI / 3.0;
            float c1 = (float) Math.cos(a);
            float s1 = (float) Math.sin(a);
            c.drawLine(gx + c1 * gs, gy + s1 * gs,
                    gx + c1 * gs * 1.65f, gy + s1 * gs * 1.65f, icon);
        }

        float qx = editBtn.centerX();
        float qy = editBtn.centerY();
        c.drawLine(qx - s * 0.75f, qy + s * 0.75f, qx + s * 0.7f, qy - s * 0.7f, icon);
        c.drawLine(qx - s * 0.75f, qy + s * 0.75f, qx - s * 0.2f, qy + s * 0.9f, icon);


    }

    private void drawKey(Canvas c, int i) {
        RectF r = rects.get(i);
        Layouts.Key k = keys.get(i);
        boolean isPressed = i == pressed;

        int fill;
        if (k.style == Layouts.T_ACCENT) {
            fill = accent;
        } else if (isPressed) {
            fill = color(0xFF3B3846, 0xFFD6D1E3);
        } else if (k.style == Layouts.T_SPECIAL) {
            fill = color(0xFF1C1B22, 0xFFE2DFEA);
        } else {
            fill = color(0xFF24232A, 0xFFFFFFFF);
        }
        if (k.action == Layouts.A_SHIFT && shift) fill = accent;

        keyPaint.setColor(fill);
        float rad = Math.min(radiusPx, Math.min(r.height(), r.width()) / 2f);
        c.drawRoundRect(r, rad, rad, keyPaint);
        if (borders && k.style != Layouts.T_ACCENT) {
            keyPaint.setStyle(Paint.Style.STROKE);
            keyPaint.setStrokeWidth(1 * density);
            keyPaint.setColor(color(0xFF3A3844, 0xFFD2CDDF));
            c.drawRoundRect(r, rad, rad, keyPaint);
            keyPaint.setStyle(Paint.Style.FILL);
        }

        boolean onAccent = k.style == Layouts.T_ACCENT || (k.action == Layouts.A_SHIFT && shift);
        int fg = onAccent ? 0xFFFFFFFF : color(0xFFEFEAF7, 0xFF1B1A20);

        if (k.action == Layouts.A_SHIFT) { drawIcon(c, r, fg, 0); return; }
        if (k.action == Layouts.A_BACKSPACE) { drawIcon(c, r, fg, 1); return; }
        if (k.action == Layouts.A_ENTER) { drawIcon(c, r, fg, 2); return; }
        if (k.style == Layouts.T_SPACE) {
            drawSpaceContent(c, r, fg);
            return;
        }

        String label = k.label;
        if (layout.id.equals("en") && k.style == Layouts.T_NORMAL && k.output != null
                && shift && label.length() == 1) {
            label = label.toUpperCase();
        }
        if (label.isEmpty()) return;

        float size = k.style == Layouts.T_SPECIAL
                ? Math.min(keyH * 0.30f, r.width() * 0.42f)
                : Math.min(labelPx, r.width() * 0.62f);
        text.setColor(fg);
        text.setTextSize(size);
        float cy = r.centerY() - (text.descent() + text.ascent()) / 2f + keyH * 0.06f;
        c.drawText(label, r.centerX(), cy, text);

        String[] alts = Layouts.alts(k.label);
        if (alts != null && alts.length > 0 && k.style == Layouts.T_NORMAL) {
            StringBuilder mb = new StringBuilder();
            for (String alt : alts) {
                if (mb.length() + alt.length() > 3) break;
                mb.append(alt);
            }
            String mark = mb.toString();
            hint.setColor(color(0xFF7F7890, 0xFF8A83A0));
            hint.setTextSize(Math.min(keyH * 0.21f, r.width() * 0.24f));
            float hy = r.top + hint.getTextSize() + 2 * density;
            c.drawText(mark, r.right - 5 * density, hy, hint);
        }
    }

    private void drawSpaceContent(Canvas c, RectF r, int fg) {
        float d = density;
        icon.setColor(fg);
        icon.setStyle(Paint.Style.STROKE);
        icon.setStrokeWidth(1.8f * d);
        icon.setStrokeCap(Paint.Cap.ROUND);

        float mx = r.centerX();
        float my = r.centerY();
        RectF mic = new RectF(mx - 3.2f * d, my - 8 * d, mx + 3.2f * d, my + 1.5f * d);
        c.drawRoundRect(mic, 3.2f * d, 3.2f * d, icon);
        RectF arc = new RectF(mx - 6.5f * d, my - 5 * d, mx + 6.5f * d, my + 6 * d);
        c.drawArc(arc, 0, 180, false, icon);
        c.drawLine(mx, my + 6 * d, mx, my + 10 * d, icon);

        float ay = r.centerY();
        float ax1 = r.left + r.width() * 0.13f;
        float ax2 = r.right - r.width() * 0.13f;
        float t = 4.5f * d;
        c.drawLine(ax1 + t, ay - t, ax1 - t, ay, icon);
        c.drawLine(ax1 - t, ay, ax1 + t, ay + t, icon);
        c.drawLine(ax2 - t, ay - t, ax2 + t, ay, icon);
        c.drawLine(ax2 + t, ay, ax2 - t, ay + t, icon);

        icon.setStyle(Paint.Style.FILL);
    }

    private void drawIcon(Canvas c, RectF r, int fg, int which) {
        float cx = r.centerX();
        float cy = r.centerY();
        float s = Math.min(r.height(), r.width()) * 0.17f;
        icon.setColor(fg);
        icon.setStrokeWidth(1.9f * density);
        if (which == 0) {
            Path p = new Path();
            p.moveTo(cx, cy - s);
            p.lineTo(cx + s, cy);
            p.lineTo(cx + s * 0.45f, cy);
            p.lineTo(cx + s * 0.45f, cy + s * 0.95f);
            p.lineTo(cx - s * 0.45f, cy + s * 0.95f);
            p.lineTo(cx - s * 0.45f, cy);
            p.lineTo(cx - s, cy);
            p.close();
            icon.setStyle(Paint.Style.FILL);
            c.drawPath(p, icon);
            icon.setStyle(Paint.Style.STROKE);
        } else if (which == 1) {
            Path p = new Path();
            p.moveTo(cx - s * 1.3f, cy);
            p.lineTo(cx - s * 0.25f, cy - s * 0.9f);
            p.lineTo(cx + s * 1.25f, cy - s * 0.9f);
            p.lineTo(cx + s * 1.25f, cy + s * 0.9f);
            p.lineTo(cx - s * 0.25f, cy + s * 0.9f);
            p.close();
            c.drawPath(p, icon);
            c.drawLine(cx, cy - s * 0.32f, cx + s * 0.55f, cy + s * 0.32f, icon);
            c.drawLine(cx + s * 0.55f, cy - s * 0.32f, cx, cy + s * 0.32f, icon);
        } else {
            c.drawLine(cx + s, cy - s * 0.9f, cx + s, cy + s * 0.35f, icon);
            c.drawLine(cx + s, cy + s * 0.35f, cx - s * 0.85f, cy + s * 0.35f, icon);
            c.drawLine(cx - s * 0.85f, cy + s * 0.35f, cx - s * 0.3f, cy - s * 0.15f, icon);
            c.drawLine(cx - s * 0.85f, cy + s * 0.35f, cx - s * 0.3f, cy + s * 0.85f, icon);
        }
    }

    private int hit(float x, float y) {
        for (int i = 0; i < rects.size(); i++) {
            if (rects.get(i).contains(x, y)) return i;
        }
        return -1;
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        try {
            float x = e.getX();
            float y = e.getY();

            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    moved = false;
                    popupShown = false;
                    if (y < stripH) {
                        if (hideBtn.contains(x, y)) {
                            if (listener != null) listener.onHideButton();
                        } else if (clipBtn.contains(x, y)) {
                            if (listener != null) listener.onClipButton();
                        } else if (emojiBtn.contains(x, y)) {
                            if (listener != null) listener.onEmojiButton();
                        } else if (settingsBtn.contains(x, y)) {
                            if (listener != null) listener.onSettingsButton();
                        } else if (editBtn.contains(x, y)) {
                            if (listener != null) listener.onEditButton();

                        } else {
                            for (int i = 0; i < suggRects.size() && i < suggestions.size(); i++) {
                                if (suggRects.get(i).contains(x, y)) {
                                    if (listener != null) listener.onSuggestion(suggestions.get(i));
                                    break;
                                }
                            }
                        }
                        return true;
                    }
                    pressed = hit(x, y);
                    swiped = false;
                    downX = x;
                    downY = y;
                    if (pressed >= 0) {
                        if (haptics) {
                            if (vib != null && hapticMs > 0) {
                                try {
                                    vib.vibrate(hapticMs);
                                } catch (Throwable ignored) {
                                }
                            } else {
                                performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP,
                                        HapticFeedbackConstants.FLAG_IGNORE_GLOBAL_SETTING);
                            }
                        }
                        invalidate();
                        final Layouts.Key k = keys.get(pressed);
                        if (k.action == Layouts.A_BACKSPACE) {
                            if (listener != null) listener.onAction(Layouts.A_BACKSPACE);
                            startRepeat();
                        }
                        final String[] alts = Layouts.alts(k.label);
                        if ((alts != null && alts.length > 0) || k.action == Layouts.A_HAR
                                || k.action == Layouts.A_SYM) {
                            longPressRunnable = new Runnable() {
                                @Override
                                public void run() {
                                    if (pressed >= 0 && !moved) {
                                        int act = keys.get(pressed).action;
                                        if (act == Layouts.A_HAR || act == Layouts.A_SYM) {
                                            pressed = -1;
                                            invalidate();
                                            if (listener != null) listener.onCalcButton();
                                            return;
                                        }
                                        if (alts != null && alts.length > 0) {
                                            showPopup(pressed, alts);
                                            popupShown = true;
                                        }
                                    }
                                }
                            };
                            handler.postDelayed(longPressRunnable, Math.max(150, longPressMs));
                        }
                    }
                    return true;

                case MotionEvent.ACTION_MOVE:
                    if (popupVisible) {
                        for (int i = 0; i < popupRects.size(); i++) {
                            if (popupRects.get(i).contains(x, y)) {
                                popupIndex = i;
                                invalidate();
                                break;
                            }
                        }
                        return true;
                    }
                    if (Math.abs(x - downX) > 12 * density || Math.abs(y - downY) > 12 * density) {
                        moved = true;
                        if (longPressRunnable != null) handler.removeCallbacks(longPressRunnable);
                    }
                    int hit = glideOn ? hitTest(x, y) : -1;
                    if (hit >= 0) {
                        Layouts.Key hk = keys.get(hit);
                        if (hk.style == Layouts.T_NORMAL && hk.label.length() == 1
                                && Character.isLetter(hk.label.charAt(0))) {
                            char ch = hk.label.charAt(0);
                            if (glidePath.length() == 0
                                    || glidePath.charAt(glidePath.length() - 1) != ch) {
                                glidePath.append(ch);
                                trailX.add(x);
                                trailY.add(y);
                                if (glidePath.length() >= 3) {
                                    gliding = true;
                                    bubbleIndex = -1;
                                }
                                invalidate();
                            }
                        }
                    }
                    if (swipeOn && pressed >= 0 && pressed < keys.size()
                            && keys.get(pressed).style == Layouts.T_SPACE && !swiped) {
                        if (Math.abs(x - downX) > 40 * density) {
                            swiped = true;
                            swipeDir = x > downX ? 1 : -1;
                            invalidate();
                        }
                    }
                    return true;

                case MotionEvent.ACTION_UP:
                    if (longPressRunnable != null) handler.removeCallbacks(longPressRunnable);
                    stopRepeat();
                    bubbleIndex = -1;
                    if (swipeDir != 0) {
                        int d = swipeDir;
                        swipeDir = 0;
                        swiped = false;
                        pressed = -1;
                        invalidate();
                        if (listener != null) listener.onLanguageSwitch(d);
                        return true;
                    }
                    if (gliding) {
                        gliding = false;
                        String path = glidePath.toString();
                        glidePath.setLength(0);
                        trailX.clear();
                        trailY.clear();
                        pressed = -1;
                        invalidate();
                        if (path.length() >= 3 && listener != null) listener.onGlide(path);
                        return true;
                    }
                    if (popupVisible) {
                        String alt = popupAlts[popupIndex];
                        popupVisible = false;
                        popupShown = false;
                        pressed = -1;
                        invalidate();
                        if (listener != null) listener.onText(alt);
                        return true;
                    }
                    if (pressed >= 0 && pressed < keys.size() && !popupShown) {
                        Layouts.Key k = keys.get(pressed);
                        boolean farDrag = Math.abs(x - downX) > 40 * density;
                        boolean pageKey = k.action == Layouts.A_SYM || k.action == Layouts.A_SYM2
                                || k.action == Layouts.A_HAR || k.action == Layouts.A_ALPHA;
                        if (k.style == Layouts.T_SPACE) {
                            if (!swiped && listener != null) spaceZone(rects.get(pressed), x);
                        } else if (k.action != Layouts.A_BACKSPACE) {
                            if (!(farDrag && pageKey)) handleKey(k);
                        }
                    }
                    pressed = -1;
                    swiped = false;
                    popupShown = false;
                    invalidate();
                    return true;

                case MotionEvent.ACTION_CANCEL:
                    if (longPressRunnable != null) handler.removeCallbacks(longPressRunnable);
                    stopRepeat();
                    popupVisible = false;
                    bubbleIndex = -1;
                    swipeDir = 0;
                    pressed = -1;
                    popupShown = false;
                    invalidate();
                    return true;
            }
        } catch (Throwable t) {
            Log.e(TAG, "touch failed", t);
            pressed = -1;
            invalidate();
        }
        return true;
    }

    private void showPopup(int idx, String[] alts) {
        try {
            RectF r = rects.get(idx);
            float itemW = 46 * density;
            float itemH = 44 * density;
            float totalW = alts.length * itemW;
            float left = r.centerX() - totalW / 2f;
            left = Math.max(6 * density, Math.min(left, getWidth() - totalW - 6 * density));
            float top = r.top - itemH - 8 * density;
            if (top < 0) top = r.top + keyH + 8 * density;
            popupRects.clear();
            for (int i = 0; i < alts.length; i++) {
                popupRects.add(new RectF(left + i * itemW, top,
                        left + (i + 1) * itemW, top + itemH));
            }
            popupAlts = alts;
            popupIndex = 0;
            popupVisible = true;
            invalidate();
        } catch (Throwable t) {
            Log.w(TAG, "popup failed", t);
        }
    }

    public void setLanguage(String label) {
        langLabel = label == null ? "" : label;
        invalidate();
    }

    private void drawSwipeHint(Canvas c) {
        for (int i = 0; i < keys.size(); i++) {
            if (keys.get(i).style != Layouts.T_SPACE) continue;
            RectF r = rects.get(i);
            keyPaint.setColor(accent);
            keyPaint.setAlpha(90);
            c.drawRoundRect(r, 8 * density, 8 * density, keyPaint);
            keyPaint.setAlpha(255);
            text.setColor(accent);
            text.setTextSize(Math.min(keyH * 0.5f, r.width() * 0.2f));
            String mark = swipeDir > 0 ? "\u21C4" : "\u21C4";
            float cy = r.centerY() - (text.descent() + text.ascent()) / 2f;
            c.drawText(mark, r.centerX(), cy, text);
            break;
        }
    }

    private void spaceZone(RectF r, float x) {
        float f = (x - r.left) / Math.max(1f, r.width());
        if (f < 0.20f) listener.onAction(Layouts.A_LEFT);
        else if (f > 0.80f) listener.onAction(Layouts.A_RIGHT);
        else if (f > 0.40f && f < 0.60f) listener.onAction(Layouts.A_VOICE);
        else listener.onText(" ");
    }

    private int hitTest(float x, float y) {
        for (int i = 0; i < rects.size(); i++) {
            if (rects.get(i).contains(x, y)) return i;
        }
        return -1;
    }

    private void drawTrail(Canvas c) {
        if (trailX.size() < 2) return;
        trail.setStyle(Paint.Style.STROKE);
        trail.setStrokeWidth(5 * density);
        trail.setStrokeCap(Paint.Cap.ROUND);
        trail.setColor(accent);
        trail.setAlpha(170);
        for (int i = 1; i < trailX.size(); i++) {
            c.drawLine(trailX.get(i - 1), trailY.get(i - 1), trailX.get(i), trailY.get(i), trail);
        }
        trail.setStyle(Paint.Style.FILL);
        trail.setAlpha(230);
        c.drawCircle(trailX.get(trailX.size() - 1), trailY.get(trailY.size() - 1), 7 * density, trail);
    }

    private void drawBubble(Canvas c) {
        if (bubbleIndex < 0 || bubbleIndex >= rects.size()) return;
        RectF r = rects.get(bubbleIndex);
        String label = keys.get(bubbleIndex).label;
        float h = keyH * 1.1f;
        float w = Math.max(r.width() * 1.3f, 44 * density);
        float left = r.centerX() - w / 2f;
        left = Math.max(2 * density, Math.min(left, getWidth() - w - 2 * density));
        float top = r.top - h - 6 * density;
        if (top < 0) top = r.bottom + 6 * density;
        RectF box = new RectF(left, top, left + w, top + h);
        keyPaint.setColor(color(0xFF2B2A33, 0xFFFFFFFF));
        c.drawRoundRect(box, 12 * density, 12 * density, keyPaint);
        text.setColor(accent);
        text.setTextSize(Math.min(h * 0.55f, w * 0.55f));
        float cy = box.centerY() - (text.descent() + text.ascent()) / 2f;
        c.drawText(label, box.centerX(), cy, text);
    }

    private void drawPopup(Canvas c) {
        if (popupRects.isEmpty()) return;
        RectF first = popupRects.get(0);
        RectF last = popupRects.get(popupRects.size() - 1);
        RectF box = new RectF(first.left - 6 * density, first.top - 6 * density,
                last.right + 6 * density, last.bottom + 6 * density);
        keyPaint.setColor(color(0xFF2B2A33, 0xFFFFFFFF));
        c.drawRoundRect(box, 16 * density, 16 * density, keyPaint);

        for (int i = 0; i < popupRects.size(); i++) {
            RectF r = popupRects.get(i);
            if (i == popupIndex) {
                keyPaint.setColor(accent);
                c.drawRoundRect(r, 11 * density, 11 * density, keyPaint);
            }
            text.setColor(i == popupIndex ? 0xFFFFFFFF : color(0xFFEFEAF7, 0xFF1B1A20));
            text.setTextSize(Math.min(r.height() * 0.55f, r.width() * 0.6f));
            float cy = r.centerY() - (text.descent() + text.ascent()) / 2f;
            c.drawText(popupAlts[i], r.centerX(), cy, text);
        }
    }

    private void handleKey(Layouts.Key k) {
        if (listener == null) return;
        if (k.action == Layouts.A_SHIFT) {
            shift = !shift;
            invalidate();
            return;
        }
        if (k.action != Layouts.A_NONE) {
            listener.onAction(k.action);
            return;
        }
        if (k.output == null) return;
        String out = k.output;
        if (layout.id.equals("en") && shift && out.length() == 1) out = out.toUpperCase();
        listener.onText(out);
        if (shift) {
            shift = false;
            invalidate();
        }
    }

    private void startRepeat() {
        stopRepeat();
        repeatRunnable = new Runnable() {
            @Override
            public void run() {
                if (listener != null) listener.onAction(Layouts.A_BACKSPACE);
                handler.postDelayed(this, 45);
            }
        };
        handler.postDelayed(repeatRunnable, 380);
    }

    private void stopRepeat() {
        if (repeatRunnable != null) {
            handler.removeCallbacks(repeatRunnable);
            repeatRunnable = null;
        }
    }
}
