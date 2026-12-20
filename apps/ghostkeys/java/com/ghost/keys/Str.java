package com.ghost.keys;

import android.content.Context;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class Str {

    private static final Map<String, String[]> T = new HashMap<>();

    private static void add(String k, String en, String ar) {
        T.put(k, new String[]{en, ar});
    }

    static {
        add("subtitle", "No language key, endless clipboard, glide typing",
                "\u0643\u064A\u0628\u0648\u0631\u062F \u0628\u062F\u0648\u0646 \u0632\u0631\u0627\u0631 \u0644\u063A\u0629\u060C \u0648\u062D\u0627\u0641\u0638\u0629 \u0644\u0627 \u062A\u0646\u062A\u0647\u064A");
        add("status_ready", "\u2705  GhostKeys is your keyboard",
                "\u2705  GhostKeys \u0647\u0648 \u0643\u064A\u0628\u0648\u0631\u062F\u0643");
        add("status_enabled", "\u26A0\uFE0F  Enabled, but not selected",
                "\u26A0\uFE0F  \u0645\u0641\u0639\u0651\u0644 \u0628\u0633 \u0645\u0634 \u0645\u062E\u062A\u0627\u0631");
        add("status_off", "\u26A0\uFE0F  Not enabled yet",
                "\u26A0\uFE0F  \u0645\u0634 \u0645\u0641\u0639\u0651\u0644 \u0644\u0633\u0651\u0629");
        add("enable", "Enable keyboard", "\u062A\u0641\u0639\u064A\u0644 \u0627\u0644\u0643\u064A\u0628\u0648\u0631\u062F");
        add("choose", "Choose keyboard", "\u0627\u062E\u062A\u064A\u0627\u0631 \u0627\u0644\u0643\u064A\u0628\u0648\u0631\u062F");

        add("app_lang", "App language", "\u0644\u063A\u0629 \u0627\u0644\u062A\u0637\u0628\u064A\u0642");
        add("lang_system", "Follow system", "\u062D\u0633\u0628 \u0627\u0644\u0646\u0638\u0627\u0645");

        add("size", "Keyboard height", "\u0627\u0631\u062A\u0641\u0627\u0639 \u0627\u0644\u0643\u064A\u0628\u0648\u0631\u062F");
        add("theme", "Theme", "\u0627\u0644\u0645\u0638\u0647\u0631");
        add("theme_system", "Follow system", "\u062D\u0633\u0628 \u0627\u0644\u0646\u0638\u0627\u0645");
        add("theme_dark", "Always dark", "\u063A\u0627\u0645\u0642 \u062F\u0627\u064A\u0645\u064B\u0627");
        add("theme_light", "Always light", "\u0641\u0627\u062A\u062D \u062F\u0627\u064A\u0645\u064B\u0627");
        add("accent", "Accent colour", "\u0644\u0648\u0646 \u0627\u0644\u062A\u0645\u064A\u064A\u0632");

        add("shape", "Key shape", "\u0634\u0643\u0644 \u0627\u0644\u0645\u0641\u0627\u062A\u064A\u062D");
        add("radius", "Corner roundness", "\u0627\u0633\u062A\u062F\u0627\u0631\u0629 \u0627\u0644\u062D\u0648\u0627\u0641");
        add("gap", "Space between keys", "\u0627\u0644\u0645\u0633\u0627\u0641\u0629 \u0628\u064A\u0646 \u0627\u0644\u0645\u0641\u0627\u062A\u064A\u062D");
        add("label", "Letter size", "\u062D\u062C\u0645 \u0627\u0644\u062D\u0631\u0648\u0641");
        add("borders", "Key outlines", "\u062D\u062F\u0648\u062F \u0627\u0644\u0645\u0641\u0627\u062A\u064A\u062D");
        add("numbers", "Number row", "\u0635\u0641 \u0627\u0644\u0623\u0631\u0642\u0627\u0645");

        add("feedback", "Feedback", "\u0627\u0644\u0627\u0633\u062A\u062C\u0627\u0628\u0629");
        add("haptics", "Vibrate on press", "\u0627\u0647\u062A\u0632\u0627\u0632 \u0639\u0646\u062F \u0627\u0644\u0636\u063A\u0637");
        add("haptic_ms", "Vibration length", "\u0645\u062F\u0629 \u0627\u0644\u0627\u0647\u062A\u0632\u0627\u0632");
        add("sound", "Click sound", "\u0635\u0648\u062A \u0627\u0644\u0636\u063A\u0637");
        add("bubble", "Magnify the pressed key", "\u062A\u0643\u0628\u064A\u0631 \u0627\u0644\u062D\u0631\u0641 \u0639\u0646\u062F \u0627\u0644\u0636\u063A\u0637");

        add("typing", "Typing", "\u0627\u0644\u0643\u062A\u0627\u0628\u0629");
        add("suggestions", "Suggestions", "\u0627\u0644\u0627\u0642\u062A\u0631\u0627\u062D\u0627\u062A");
        add("autocap", "Capitalise after a full stop", "\u0643\u0627\u0628\u064A\u062A\u0627\u0644 \u0628\u0639\u062F \u0627\u0644\u0646\u0642\u0637\u0629");
        add("glide", "Glide typing", "\u0627\u0644\u062A\u0645\u0631\u064A\u0631 \u0639\u0644\u0649 \u0627\u0644\u062D\u0631\u0648\u0641");
        add("swipe_lang", "Spacebar swipe changes language", "\u0633\u062D\u0628 \u0627\u0644\u0645\u0633\u0637\u0631\u0629 \u064A\u063A\u064A\u0631 \u0627\u0644\u0644\u063A\u0629");
        add("longpress", "Long press delay", "\u062A\u0623\u062E\u064A\u0631 \u0627\u0644\u0636\u063A\u0637 \u0627\u0644\u0645\u0637\u0648\u0651\u0644");
        add("voice", "Voice typing", "\u0627\u0644\u0643\u062A\u0627\u0628\u0629 \u0628\u0627\u0644\u0635\u0648\u062A");
        add("voice_grant", "Allow the microphone", "\u0627\u0644\u0633\u0645\u0627\u062D \u0628\u0627\u0644\u0645\u0627\u064A\u0643");
        add("voice_ok", "Microphone allowed, tap the middle of the spacebar and speak",
                "\u0627\u0644\u0645\u0627\u064A\u0643 \u0645\u0633\u0645\u0648\u062D\u060C \u0627\u0636\u063A\u0637 \u0648\u0633\u0637 \u0627\u0644\u0645\u0633\u0637\u0631\u0629 \u0648\u0627\u062A\u0643\u0644\u0645");

        add("phrases", "Quick phrases", "\u0627\u0644\u0627\u062E\u062A\u0635\u0627\u0631\u0627\u062A");
        add("phrases_hint", "Type the short word, press space, the long text appears",
                "\u0627\u0643\u062A\u0628 \u0627\u0644\u0643\u0644\u0645\u0629 \u0627\u0644\u0642\u0635\u064A\u0631\u0629 \u0648\u0627\u0636\u063A\u0637 \u0645\u0633\u0627\u0641\u0629\u060C \u064A\u0638\u0647\u0631 \u0627\u0644\u0646\u0635 \u0627\u0644\u0637\u0648\u064A\u0644");
        add("phrase_key", "short word", "\u0643\u0644\u0645\u0629 \u0642\u0635\u064A\u0631\u0629");
        add("phrase_value", "the text it becomes", "\u0627\u0644\u0646\u0635 \u0627\u0644\u0637\u0648\u064A\u0644");
        add("phrase_add", "Add phrase", "\u0625\u0636\u0627\u0641\u0629 \u0627\u062E\u062A\u0635\u0627\u0631");
        add("phrase_empty", "No phrases yet", "\u0645\u0641\u064A\u0634 \u0627\u062E\u062A\u0635\u0627\u0631\u0627\u062A \u0644\u0633\u0651\u0629");
        add("phrase_hold", "Long press a phrase to delete it", "\u0627\u0636\u063A\u0637 \u0645\u0637\u0648\u0651\u0644 \u0639\u0644\u0649 \u0627\u0644\u0627\u062E\u062A\u0635\u0627\u0631 \u0644\u062D\u0630\u0641\u0647");

        add("p_clip", "Clipboard", "\u0627\u0644\u062D\u0627\u0641\u0638\u0629");
        add("p_emoji", "Emoji", "\u0625\u064A\u0645\u0648\u062C\u064A");
        add("p_edit", "Edit", "\u062A\u0639\u062F\u064A\u0644");
        add("p_calc", "Calculator", "\u0622\u0644\u0629 \u062D\u0627\u0633\u0628\u0629");
        add("p_email", "Email", "\u0625\u064A\u0645\u064A\u0644");
        add("p_settings", "Settings", "\u0627\u0644\u0625\u0639\u062F\u0627\u062F\u0627\u062A");
        add("p_clear", "Clear", "\u0645\u0633\u062D");
        add("p_recent", "Recent", "\u0627\u0644\u0623\u062E\u064A\u0631\u0629");
        add("p_empty", "Nothing saved yet", "\u0645\u0641\u064A\u0634 \u062D\u0627\u062C\u0629 \u0645\u062D\u0641\u0648\u0638\u0629");
        add("p_insert", "Insert result", "\u0625\u062F\u0631\u0627\u062C \u0627\u0644\u0646\u0627\u062A\u062C");
        add("p_copy", "Copy", "\u0646\u0633\u062E");
        add("p_cut", "Cut", "\u0642\u0635");
        add("p_paste", "Paste", "\u0644\u0635\u0642");
        add("p_select", "Select all", "\u062A\u062D\u062F\u064A\u062F \u0627\u0644\u0643\u0644");
        add("p_undo", "Undo", "\u062A\u0631\u0627\u062C\u0639");
    }

    public static boolean arabic(Context c) {
        String l = Prefs.get(c).getString("app_lang", "system");
        if ("ar".equals(l)) return true;
        if ("en".equals(l)) return false;
        return Locale.getDefault().getLanguage().startsWith("ar");
    }

    public static String t(Context c, String key) {
        String[] v = T.get(key);
        if (v == null) return key;
        return arabic(c) ? v[1] : v[0];
    }
}
