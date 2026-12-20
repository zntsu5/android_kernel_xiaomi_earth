package com.ghost.keys;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.provider.Settings;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

import java.util.Map;

public class SettingsActivity extends Activity {

    private static final int[] ACCENTS = {
            0xFF8B7CF6, 0xFF4C8DFF, 0xFF3ECF8E, 0xFFFF8A3D, 0xFFE5484D
    };

    private LinearLayout root;
    private LinearLayout phraseList;
    private Phrases phrases;
    private TextView statusView;

    private int dp(float v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        phrases = new Phrases(this);

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(0xFF121116);
        if (Str.arabic(this)) {
            scroll.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        }
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(24), dp(20), dp(32));
        scroll.addView(root);

        TextView title = new TextView(this);
        title.setText("GhostKeys");
        title.setTextSize(26);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        title.setTextColor(0xFFEFEAF7);
        root.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText(Str.t(this, "subtitle"));
        subtitle.setTextSize(13);
        subtitle.setTextColor(0xFF8F88A0);
        subtitle.setPadding(0, dp(2), 0, dp(14));
        root.addView(subtitle);

        statusView = new TextView(this);
        statusView.setTextSize(14);
        statusView.setPadding(dp(14), dp(12), dp(14), dp(12));
        GradientDrawable sbg = new GradientDrawable();
        sbg.setCornerRadius(dp(14));
        sbg.setColor(0xFF24232A);
        statusView.setBackground(sbg);
        root.addView(statusView);

        LinearLayout buttons = new LinearLayout(this);
        buttons.setOrientation(LinearLayout.HORIZONTAL);
        buttons.setPadding(0, dp(10), 0, 0);

        Button enable = new Button(this);
        enable.setText(Str.t(this, "enable"));
        enable.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                try {
                    startActivity(new Intent(Settings.ACTION_INPUT_METHOD_SETTINGS));
                } catch (Throwable ignored) {
                }
            }
        });
        buttons.addView(enable, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        Button choose = new Button(this);
        choose.setText(Str.t(this, "choose"));
        choose.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                try {
                    InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
                    if (imm != null) imm.showInputMethodPicker();
                } catch (Throwable ignored) {
                }
            }
        });
        buttons.addView(choose, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        root.addView(buttons);

        root.addView(section("app_lang"));
        String lang = Prefs.get(this).getString("app_lang", "system");
        RadioGroup langs = new RadioGroup(this);
        langs.setOrientation(RadioGroup.VERTICAL);
        addRadio(langs, 2101, Str.t(this, "lang_system"), "system".equals(lang));
        addRadio(langs, 2102, "\u0627\u0644\u0639\u0631\u0628\u064A\u0629", "ar".equals(lang));
        addRadio(langs, 2103, "English", "en".equals(lang));
        langs.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(RadioGroup g, int id) {
                String v = id == 2102 ? "ar" : id == 2103 ? "en" : "system";
                Prefs.get(SettingsActivity.this).edit().putString("app_lang", v).apply();
                recreate();
            }
        });
        root.addView(langs);

        root.addView(section("size"));
        slider("key_h", 34, 64, Prefs.keyHeightDp(this), "dp", 0);

        root.addView(section("theme"));
        RadioGroup themes = new RadioGroup(this);
        themes.setOrientation(RadioGroup.VERTICAL);
        int cur = Prefs.theme(this);
        addRadio(themes, 1000 + Prefs.THEME_SYSTEM, Str.t(this, "theme_system"),
                cur == Prefs.THEME_SYSTEM);
        addRadio(themes, 1000 + Prefs.THEME_DARK, Str.t(this, "theme_dark"),
                cur == Prefs.THEME_DARK);
        addRadio(themes, 1000 + Prefs.THEME_LIGHT, Str.t(this, "theme_light"),
                cur == Prefs.THEME_LIGHT);
        themes.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(RadioGroup g, int id) {
                Prefs.set(SettingsActivity.this, "theme", id - 1000);
            }
        });
        root.addView(themes);

        root.addView(section("accent"));
        LinearLayout colors = new LinearLayout(this);
        colors.setOrientation(LinearLayout.HORIZONTAL);
        for (final int c : ACCENTS) {
            View dot = new View(this);
            GradientDrawable g = new GradientDrawable();
            g.setShape(GradientDrawable.OVAL);
            g.setColor(c);
            dot.setBackground(g);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(44), dp(44));
            lp.rightMargin = dp(14);
            dot.setLayoutParams(lp);
            dot.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Prefs.set(SettingsActivity.this, "accent", c);
                }
            });
            colors.addView(dot);
        }
        root.addView(colors);

        root.addView(section("shape"));
        slider("radius", 0, 20, Prefs.radius(this), "dp", 0);
        slider("gap", 0, 9, Prefs.gapDp(this), "dp", 0);
        slider("label_size", 14, 26, Prefs.labelSize(this), "sp", 0);
        root.addView(toggle("borders", Prefs.borders(this)));

        root.addView(section("feedback"));
        root.addView(toggle("haptics", Prefs.haptics(this)));
        slider("haptic_ms", 5, 60, Prefs.hapticMs(this), "ms", 0);
        root.addView(toggle("sound", Prefs.sound(this)));
        root.addView(toggle("bubble", Prefs.bubble(this)));

        root.addView(section("typing"));
        root.addView(toggle("suggestions", Prefs.suggestions(this)));
        root.addView(toggle("autocap", Prefs.autoCap(this)));
        root.addView(toggle("glide", Prefs.glide(this)));
        root.addView(toggle("swipe_lang", Prefs.swipeLang(this)));
        root.addView(toggle("numbers", Prefs.numbers(this)));
        slider("long_press", 150, 700, Prefs.longPressMs(this), "ms", 50);

        root.addView(section("voice"));
        Button mic = new Button(this);
        boolean granted = checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                == android.content.pm.PackageManager.PERMISSION_GRANTED;
        mic.setText(granted ? Str.t(this, "voice_ok") : Str.t(this, "voice_grant"));
        mic.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, 7);
            }
        });
        root.addView(mic);

        root.addView(section("phrases"));
        TextView hint = new TextView(this);
        hint.setText(Str.t(this, "phrases_hint") + "\n" + Str.t(this, "phrase_hold"));
        hint.setTextSize(13);
        hint.setTextColor(0xFF8F88A0);
        root.addView(hint);

        phraseList = new LinearLayout(this);
        phraseList.setOrientation(LinearLayout.VERTICAL);
        phraseList.setPadding(0, dp(8), 0, dp(8));
        root.addView(phraseList);

        final EditText key = new EditText(this);
        key.setHint(Str.t(this, "phrase_key"));
        key.setTextColor(0xFFEFEAF7);
        key.setHintTextColor(0xFF7F7890);
        key.setInputType(InputType.TYPE_CLASS_TEXT);
        root.addView(key);

        final EditText value = new EditText(this);
        value.setHint(Str.t(this, "phrase_value"));
        value.setTextColor(0xFFEFEAF7);
        value.setHintTextColor(0xFF7F7890);
        value.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        root.addView(value);

        Button add = new Button(this);
        add.setText(Str.t(this, "phrase_add"));
        add.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                phrases.put(key.getText().toString(), value.getText().toString());
                key.setText("");
                value.setText("");
                refreshPhrases();
            }
        });
        root.addView(add);

        refreshPhrases();
        setContentView(scroll);
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateStatus();
    }

    private void updateStatus() {
        if (statusView == null) return;
        boolean enabled = false;
        boolean selected = false;
        try {
            String e = Settings.Secure.getString(getContentResolver(), Settings.Secure.ENABLED_INPUT_METHODS);
            String d = Settings.Secure.getString(getContentResolver(), Settings.Secure.DEFAULT_INPUT_METHOD);
            enabled = e != null && e.contains(getPackageName());
            selected = d != null && d.contains(getPackageName());
        } catch (Throwable ignored) {
        }
        if (selected) {
            statusView.setText(Str.t(this, "status_ready"));
            statusView.setTextColor(0xFF3ECF8E);
        } else if (enabled) {
            statusView.setText(Str.t(this, "status_enabled"));
            statusView.setTextColor(0xFFFFB454);
        } else {
            statusView.setText(Str.t(this, "status_off"));
            statusView.setTextColor(0xFFFFB454);
        }
    }

    private void addRadio(RadioGroup group, int id, String text, boolean checked) {
        RadioButton rb = new RadioButton(this);
        rb.setText(text);
        rb.setTextColor(0xFFEFEAF7);
        rb.setTextSize(15);
        rb.setId(id);
        rb.setChecked(checked);
        group.addView(rb);
    }

    private void slider(final String key, final int min, final int max, int value,
                        final String suffix, final int step) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);

        final TextView shown = new TextView(this);
        shown.setTextSize(13);
        shown.setTextColor(0xFF9E97AE);
        shown.setText(value + " " + suffix);
        box.addView(shown);

        SeekBar bar = new SeekBar(this);
        bar.setMax(max - min);
        bar.setProgress(value - min);
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar s, int p, boolean fromUser) {
                int v = min + p;
                if (step > 0) v = min + Math.round((float) (v - min) / step) * step;
                shown.setText(v + " " + suffix);
                Prefs.set(SettingsActivity.this, key, v);
            }

            @Override
            public void onStartTrackingTouch(SeekBar s) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar s) {
            }
        });
        box.addView(bar);
        root.addView(box);
    }

    private void refreshPhrases() {
        if (phraseList == null) return;
        phraseList.removeAllViews();
        Map<String, String> all = phrases.all();
        if (all.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText(Str.t(this, "phrase_empty"));
            empty.setTextSize(13);
            empty.setTextColor(0xFF7F7890);
            phraseList.addView(empty);
            return;
        }
        for (Map.Entry<String, String> e : all.entrySet()) {
            final String k = e.getKey();
            TextView row = new TextView(this);
            row.setText(k + "  \u2192  " + e.getValue());
            row.setTextSize(14);
            row.setTextColor(0xFFEFEAF7);
            row.setPadding(dp(14), dp(10), dp(14), dp(10));
            GradientDrawable bg = new GradientDrawable();
            bg.setCornerRadius(dp(12));
            bg.setColor(0xFF24232A);
            row.setBackground(bg);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = dp(6);
            row.setLayoutParams(lp);
            row.setOnLongClickListener(new View.OnLongClickListener() {
                @Override
                public boolean onLongClick(View v) {
                    phrases.remove(k);
                    refreshPhrases();
                    return true;
                }
            });
            phraseList.addView(row);
        }
    }

    private Switch toggle(final String key, boolean value) {
        Switch s = new Switch(this);
        s.setText(Str.t(this, key));
        s.setTextSize(15);
        s.setTextColor(0xFFEFEAF7);
        s.setChecked(value);
        s.setPadding(0, dp(6), 0, dp(6));
        s.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(android.widget.CompoundButton b, boolean checked) {
                Prefs.set(SettingsActivity.this, key, checked);
            }
        });
        return s;
    }

    private TextView section(String key) {
        TextView t = new TextView(this);
        t.setText(Str.t(this, key));
        t.setTextSize(16);
        t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        t.setTextColor(0xFFB9A8FF);
        t.setPadding(0, dp(26), 0, dp(6));
        return t;
    }
}
