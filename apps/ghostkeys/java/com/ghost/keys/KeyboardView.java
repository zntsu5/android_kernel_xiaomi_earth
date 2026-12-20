package com.ghost.keys;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.List;

public class KeyboardView extends View {

    private static final String TAG = "GhostKeys";

    public interface Listener {
        void onText(String s);
        void onAction(int action);
        void onLanguageSwitch(int direction);
        void onClipButton();
        void onHideButton();
    }

    private final Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint key = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint icon = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Handler handler = new Handler(Looper.getMainLooper());

    private Layouts.Layout layout;
    private Listener listener;
    private final List<RectF> rects = new ArrayList<>();
    private final List<Layouts.Key> keys = new ArrayList<>();

    private int pressed = -1;
    private boolean shift;
    private boolean dark;

    private float downX;
    private boolean swiped;
    private Runnable repeatRunnable;

    private float keyH, gap, side, bottomPad, toolbarH, density;
    private final RectF clipBtn = new RectF();
    private final RectF hideBtn = new RectF();

    public KeyboardView(Context c) {
        super(c);
        density = getResources().getDisplayMetrics().density;
        keyH = 48 * density;
        gap = 4 * density;
        side = 5 * density;
        bottomPad = 8 * density;
        toolbarH = 34 * density;
        setClickable(true);
        setFocusable(false);
        text.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        text.setTextAlign(Paint.Align.CENTER);
        icon.setStyle(Paint.Style.STROKE);
        icon.setStrokeWidth(1.8f * density);
        icon.setStrokeCap(Paint.Cap.ROUND);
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
        requestLayout();
        invalidate();
    }

    public Layouts.Layout getLayout() {
        return layout;
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        int w = MeasureSpec.getSize(widthSpec);
        int rows = layout == null ? 4 : layout.rows.size();
        int h = (int) (toolbarH + gap + rows * keyH + rows * gap + bottomPad);
        setMeasuredDimension(w, h);
        buildRects(w);
    }

    private void buildRects(int w) {
        rects.clear();
        keys.clear();
        if (layout == null || w <= 0) return;

        float top = toolbarH + gap;
        float usable = Math.max(1, w - 2 * side);

        clipBtn.set(w - side - 34 * density, gap, w - side, toolbarH);
        hideBtn.set(side, gap, side + 34 * density, toolbarH);

        for (List<Layouts.Key> row : layout.rows) {
            float total = 0;
            for (Layouts.Key k : row) total += k.weight;
            if (total <= 0) total = 1;
            float x = side;
            for (Layouts.Key k : row) {
                float cell = usable * (k.weight / total);
                float kw = Math.max(1, cell - gap);
                rects.add(new RectF(x, top, x + kw, top + keyH));
                keys.add(k);
                x += cell;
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

            drawToolbar(c);

            for (int i = 0; i < rects.size(); i++) {
                drawKey(c, i);
            }
        } catch (Throwable t) {
            Log.e(TAG, "draw failed", t);
        }
    }

    private void drawKey(Canvas c, int i) {
        RectF r = rects.get(i);
        Layouts.Key k = keys.get(i);
        boolean isPressed = i == pressed;

        int fill;
        if (k.style == Layouts.T_ACCENT) {
            fill = color(0xFF8B7CF6, 0xFF6750A4);
        } else if (isPressed) {
            fill = color(0xFF3B3846, 0xFFD6D1E3);
        } else if (k.style == Layouts.T_SPECIAL) {
            fill = color(0xFF1C1B22, 0xFFE2DFEA);
        } else {
            fill = color(0xFF24232A, 0xFFFFFFFF);
        }
        if (k.action == Layouts.A_SHIFT && shift) {
            fill = color(0xFF8B7CF6, 0xFF6750A4);
        }

        key.setColor(fill);
        float rad = Math.min(r.height(), r.width()) * 0.26f;
        c.drawRoundRect(r, rad, rad, key);

        boolean onAccent = k.style == Layouts.T_ACCENT || (k.action == Layouts.A_SHIFT && shift);
        int fg = onAccent ? 0xFFFFFFFF : color(0xFFEFEAF7, 0xFF1B1A20);

        if (k.action == Layouts.A_SHIFT) {
            drawIcon(c, r, fg, 0);
            return;
        }
        if (k.action == Layouts.A_BACKSPACE) {
            drawIcon(c, r, fg, 1);
            return;
        }
        if (k.action == Layouts.A_ENTER) {
            drawIcon(c, r, fg, 2);
            return;
        }
        if (k.style == Layouts.T_SPACE) {
            text.setColor(color(0xFF9E97AE, 0xFF6E6880));
            text.setTextSize(Math.min(keyH * 0.26f, r.width() * 0.10f));
            float sy = r.centerY() - (text.descent() + text.ascent()) / 2f;
            c.drawText(layout.name, r.centerX(), sy, text);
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
                : Math.min(keyH * 0.42f, r.width() * 0.62f);
        text.setColor(fg);
        text.setTextSize(size);
        float cy = r.centerY() - (text.descent() + text.ascent()) / 2f;
        c.drawText(label, r.centerX(), cy, text);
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

    private void drawToolbar(Canvas c) {
        float cx = clipBtn.centerX();
        float cy = clipBtn.centerY();
        float s = 6.5f * density;
        icon.setColor(color(0xFF9E97AE, 0xFF6E6880));
        icon.setStyle(Paint.Style.STROKE);
        RectF body = new RectF(cx - s, cy - s * 0.8f, cx + s, cy + s);
        c.drawRoundRect(body, 2 * density, 2 * density, icon);
        RectF tab = new RectF(cx - s * 0.4f, cy - s * 1.3f, cx + s * 0.4f, cy - s * 0.6f);
        c.drawRoundRect(tab, 1.5f * density, 1.5f * density, icon);

        float hx = hideBtn.centerX();
        float hy = hideBtn.centerY();
        c.drawLine(hx - 6 * density, hy - 2 * density, hx, hy + 4 * density, icon);
        c.drawLine(hx + 6 * density, hy - 2 * density, hx, hy + 4 * density, icon);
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
                    if (y < toolbarH) {
                        if (clipBtn.contains(x, y)) {
                            if (listener != null) listener.onClipButton();
                        } else if (hideBtn.contains(x, y)) {
                            if (listener != null) listener.onHideButton();
                        }
                        return true;
                    }
                    pressed = hit(x, y);
                    swiped = false;
                    downX = x;
                    if (pressed >= 0) {
                        performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP,
                                HapticFeedbackConstants.FLAG_IGNORE_GLOBAL_SETTING);
                        invalidate();
                        Layouts.Key k = keys.get(pressed);
                        if (k.action == Layouts.A_BACKSPACE) {
                            if (listener != null) listener.onAction(Layouts.A_BACKSPACE);
                            startRepeat();
                        }
                    }
                    return true;

                case MotionEvent.ACTION_MOVE:
                    if (pressed >= 0 && keys.get(pressed).style == Layouts.T_SPACE && !swiped) {
                        float dx = x - downX;
                        if (Math.abs(dx) > 50 * density) {
                            swiped = true;
                            if (listener != null) listener.onLanguageSwitch(dx > 0 ? 1 : -1);
                        }
                    }
                    return true;

                case MotionEvent.ACTION_UP:
                    stopRepeat();
                    if (pressed >= 0) {
                        Layouts.Key k = keys.get(pressed);
                        if (k.style == Layouts.T_SPACE) {
                            if (!swiped && listener != null) listener.onText(" ");
                        } else if (k.action != Layouts.A_BACKSPACE) {
                            handleKey(k);
                        }
                    }
                    pressed = -1;
                    swiped = false;
                    invalidate();
                    return true;

                case MotionEvent.ACTION_CANCEL:
                    stopRepeat();
                    pressed = -1;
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
        if (layout.id.equals("en") && shift && out.length() == 1) {
            out = out.toUpperCase();
        }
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
