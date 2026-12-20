package com.ghost.keys;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.LinkedHashMap;
import java.util.Map;

public class Phrases {

    private static final String PREF = "ghost_phrases";
    private static final String KEY = "items";

    private final SharedPreferences sp;

    public Phrases(Context c) {
        sp = c.getSharedPreferences(PREF, Context.MODE_PRIVATE);
    }

    public Map<String, String> all() {
        Map<String, String> m = new LinkedHashMap<>();
        String raw = sp.getString(KEY, "");
        for (String line : raw.split("\n")) {
            int i = line.indexOf('=');
            if (i > 0 && i < line.length() - 1) {
                m.put(line.substring(0, i), line.substring(i + 1));
            }
        }
        return m;
    }

    public String expand(String word) {
        if (word == null || word.isEmpty()) return null;
        return all().get(word);
    }

    public void put(String key, String value) {
        if (key == null || key.trim().isEmpty()) return;
        Map<String, String> m = all();
        m.put(key.trim(), value);
        save(m);
    }

    public void remove(String key) {
        Map<String, String> m = all();
        m.remove(key);
        save(m);
    }

    private void save(Map<String, String> m) {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String> e : m.entrySet()) {
            if (sb.length() > 0) sb.append('\n');
            sb.append(e.getKey().replace('\n', ' ')).append('=').append(e.getValue().replace('\n', ' '));
        }
        sp.edit().putString(KEY, sb.toString()).apply();
    }
}
