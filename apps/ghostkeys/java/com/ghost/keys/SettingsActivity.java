package com.ghost.keys;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

public class SettingsActivity extends Activity {

    private static final int[] ACCENTS = {
            0xFF8B7CF6, 0xFF4C8DFF, 0xFF3ECF8E, 0xFFFF8A3D, 0xFFE5484D
    };

    private int dp(float v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(0xFF121116);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(24), dp(20), dp(32));
        scroll.addView(root);

        TextView title = new TextView(this);
        title.setText("GhostKeys settings");
        title.setTextSize(22);
        title.setTextColor(0xFFEFEAF7);
        root.addView(title);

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
        final String[] names = {"Follow system", "Always dark", "Always light"};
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

        root.addView(label("Haptics"));

        Switch haptics = new Switch(this);
        haptics.setChecked(Prefs.haptics(this));
        haptics.setText("Vibrate on key press");
        haptics.setTextColor(0xFFEFEAF7);
        haptics.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(android.widget.CompoundButton b, boolean checked) {
                Prefs.set(SettingsActivity.this, "haptics", checked);
            }
        });
        root.addView(haptics);

        TextView hint = new TextView(this);
        hint.setText("Changes apply the next time the keyboard opens.");
        hint.setTextSize(13);
        hint.setTextColor(0xFF8F88A0);
        hint.setPadding(0, dp(24), 0, 0);
        root.addView(hint);

        setContentView(scroll);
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
