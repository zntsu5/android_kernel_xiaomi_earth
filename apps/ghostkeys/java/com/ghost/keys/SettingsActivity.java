package com.ghost.keys;

import android.app.Activity;
import android.content.Intent;
import android.provider.Settings;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.inputmethod.InputMethodManager;
import android.view.View;
import android.view.ViewGroup;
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
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(24), dp(20), dp(32));
        scroll.addView(root);

        TextView title = new TextView(this);
        title.setText("GhostKeys");
        title.setTextSize(26);
        title.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL));
        title.setTextColor(0xFFEFEAF7);
        root.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("Keyboard with no language key, endless clipboard and glide typing");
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
        enable.setText("Enable keyboard");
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
        choose.setText("Choose keyboard");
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

        root.addView(label("Keyboard height"));
        final TextView heightValue = new TextView(this);
        heightValue.setTextSize(13);
        heightValue.setTextColor(0xFF9E97AE);
        root.addView(heightValue);
        SeekBar height = new SeekBar(this);
        height.setMax(30);
        height.setProgress(Prefs.keyHeightDp(this) - 34);
        heightValue.setText(Prefs.keyHeightDp(this) + " dp");
        height.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar s, int p, boolean fromUser) {
                int v = 34 + p;
                heightValue.setText(v + " dp");
                Prefs.set(SettingsActivity.this, "key_h", v);
            }

            @Override
            public void onStartTrackingTouch(SeekBar s) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar s) {
            }
        });
        root.addView(height);

        root.addView(label("Theme"));
        RadioGroup themes = new RadioGroup(this);
        themes.setOrientation(RadioGroup.VERTICAL);
        String[] names = {"Follow system", "Always dark", "Always light"};
        int[] values = {Prefs.THEME_SYSTEM, Prefs.THEME_DARK, Prefs.THEME_LIGHT};
        int current = Prefs.theme(this);
        for (int i = 0; i < names.length; i++) {
            RadioButton rb = new RadioButton(this);
            rb.setText(names[i]);
            rb.setTextColor(0xFFEFEAF7);
            rb.setTextSize(15);
            rb.setId(1000 + values[i]);
            if (values[i] == current) rb.setChecked(true);
            themes.addView(rb);
        }
        themes.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(RadioGroup g, int id) {
                Prefs.set(SettingsActivity.this, "theme", id - 1000);
            }
        });
        root.addView(themes);

        root.addView(label("Accent colour"));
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

        root.addView(label("Feedback"));
        root.addView(toggle("Vibrate on key press", "haptics", Prefs.haptics(this)));
        root.addView(toggle("Click sound", "sound", Prefs.sound(this)));
        root.addView(toggle("Magnify the key while pressing", "bubble", Prefs.bubble(this)));
        root.addView(toggle("Capitalise after a full stop", "autocap", Prefs.autoCap(this)));

        root.addView(label("Quick phrases"));
        TextView hint = new TextView(this);
        hint.setText("Type the short word, press space, and the long text appears.");
        hint.setTextSize(13);
        hint.setTextColor(0xFF8F88A0);
        root.addView(hint);

        phraseList = new LinearLayout(this);
        phraseList.setOrientation(LinearLayout.VERTICAL);
        phraseList.setPadding(0, dp(8), 0, dp(8));
        root.addView(phraseList);

        final EditText key = new EditText(this);
        key.setHint("short word");
        key.setTextColor(0xFFEFEAF7);
        key.setHintTextColor(0xFF7F7890);
        key.setInputType(InputType.TYPE_CLASS_TEXT);
        root.addView(key);

        final EditText value = new EditText(this);
        value.setHint("the text it becomes");
        value.setTextColor(0xFFEFEAF7);
        value.setHintTextColor(0xFF7F7890);
        value.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        root.addView(value);

        Button add = new Button(this);
        add.setText("Add phrase");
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
            statusView.setText("\u2705  GhostKeys is your keyboard");
            statusView.setTextColor(0xFF3ECF8E);
        } else if (enabled) {
            statusView.setText("\u26A0\uFE0F  Enabled, but not selected. Tap Choose keyboard.");
            statusView.setTextColor(0xFFFFB454);
        } else {
            statusView.setText("\u26A0\uFE0F  Not enabled yet. Tap Enable keyboard, then pick GhostKeys.");
            statusView.setTextColor(0xFFFFB454);
        }
    }

    private void refreshPhrases() {
        if (phraseList == null) return;
        phraseList.removeAllViews();
        Map<String, String> all = phrases.all();
        if (all.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText("No phrases yet");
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

    private Switch toggle(String text, final String key, boolean value) {
        Switch s = new Switch(this);
        s.setText(text);
        s.setTextSize(15);
        s.setTextColor(0xFFEFEAF7);
        s.setChecked(value);
        s.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(android.widget.CompoundButton b, boolean checked) {
                Prefs.set(SettingsActivity.this, key, checked);
            }
        });
        return s;
    }

    private TextView label(String s) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(15);
        t.setTextColor(0xFFB9A8FF);
        t.setPadding(0, dp(24), 0, dp(6));
        return t;
    }
}
