package com.ghost.keys;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;

import java.util.ArrayList;
import java.util.List;

public class ClipStore {

    private static final String PREF = "ghost_clips";
    private static final String KEY = "items";
    private static final int MAX = 500;

    private final SharedPreferences sp;
    private final List<String> items = new ArrayList<>();
    private Runnable onChange;

    public ClipStore(Context c) {
        sp = c.getSharedPreferences(PREF, Context.MODE_PRIVATE);
        load();
    }

    private void load() {
        items.clear();
        try {
            JSONArray a = new JSONArray(sp.getString(KEY, "[]"));
            for (int i = 0; i < a.length(); i++) {
                String s = a.optString(i, null);
                if (s != null && !s.isEmpty()) items.add(s);
            }
        } catch (Exception ignored) {
        }
    }

    private void save() {
        JSONArray a = new JSONArray();
        for (String s : items) a.put(s);
        sp.edit().putString(KEY, a.toString()).apply();
    }

    public void setOnChange(Runnable r) {
        onChange = r;
    }

    public synchronized void add(String text) {
        if (text == null) return;
        String t = text.trim();
        if (t.isEmpty()) return;
        items.remove(text);
        items.remove(t);
        items.add(0, t);
        while (items.size() > MAX) items.remove(items.size() - 1);
        save();
        if (onChange != null) onChange.run();
    }

    public synchronized List<String> list() {
        return new ArrayList<>(items);
    }

    public synchronized void remove(String text) {
        items.remove(text);
        save();
        if (onChange != null) onChange.run();
    }

    public synchronized void clear() {
        items.clear();
        save();
        if (onChange != null) onChange.run();
    }
}
