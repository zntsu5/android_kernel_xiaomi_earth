package com.ghost.keys;

import java.util.ArrayList;
import java.util.List;

public class Layouts {

    public static final int T_NORMAL = 0;
    public static final int T_SPECIAL = 1;
    public static final int T_ACCENT = 2;
    public static final int T_SPACE = 3;

    public static final int A_NONE = 0;
    public static final int A_SHIFT = 1;
    public static final int A_BACKSPACE = 2;
    public static final int A_ENTER = 3;
    public static final int A_SYM = 4;
    public static final int A_ALPHA = 5;
    public static final int A_SYM2 = 6;

    public static class Key {
        public String label;
        public String output;
        public float weight = 1f;
        public int style = T_NORMAL;
        public int action = A_NONE;

        public Key(String label, String output) {
            this.label = label;
            this.output = output;
        }

        public Key(String label, float weight, int style, int action) {
            this.label = label;
            this.weight = weight;
            this.style = style;
            this.action = action;
        }
    }

    public static class Layout {
        public String id;
        public String name;
        public boolean rtl;
        public List<List<Key>> rows = new ArrayList<>();

        Layout(String id, String name, boolean rtl) {
            this.id = id;
            this.name = name;
            this.rtl = rtl;
        }

        Layout row(String... letters) {
            List<Key> row = new ArrayList<>();
            for (String l : letters) row.add(new Key(l, l));
            rows.add(row);
            return this;
        }

        Layout row(List<Key> row) {
            rows.add(row);
            return this;
        }
    }

    private static Key sp(float w, int style, int action, String label) {
        return new Key(label, w, style, action);
    }

    private static List<Key> letters(String s) {
        List<Key> row = new ArrayList<>();
        for (char c : s.toCharArray()) row.add(new Key(String.valueOf(c), String.valueOf(c)));
        return row;
    }

    public static Layout english() {
        Layout l = new Layout("en", "English", false);
        l.row(letters("qwertyuiop"));
        List<Key> r2 = new ArrayList<>();
        r2.add(sp(0.5f, T_NORMAL, A_NONE, ""));
        r2.addAll(letters("asdfghjkl"));
        r2.add(sp(0.5f, T_NORMAL, A_NONE, ""));
        l.row(r2);
        List<Key> r3 = new ArrayList<>();
        r3.add(sp(1.5f, T_SPECIAL, A_SHIFT, "\u21E7"));
        r3.addAll(letters("zxcvbnm"));
        r3.add(sp(1.5f, T_SPECIAL, A_BACKSPACE, "\u232B"));
        l.row(r3);
        List<Key> r4 = new ArrayList<>();
        r4.add(sp(1.5f, T_SPECIAL, A_SYM, "?123"));
        r4.add(new Key(",", ","));
        r4.add(sp(4.5f, T_SPACE, A_NONE, ""));
        r4.add(new Key(".", "."));
        r4.add(sp(1.5f, T_ACCENT, A_ENTER, "\u23CE"));
        l.row(r4);
        return l;
    }

    public static Layout arabic() {
        Layout l = new Layout("ar", "العربية", true);
        l.row(letters("\u0636\u0635\u062B\u0642\u0641\u063A\u0639\u0647\u062E\u062D\u062C"));
        l.row(letters("\u0634\u0633\u064A\u0628\u0644\u0627\u062A\u0646\u0645\u0643\u0637"));
        List<Key> r3 = new ArrayList<>();
        r3.add(sp(1.5f, T_SPECIAL, A_SHIFT, "\u21E7"));
        r3.addAll(letters("\u0630\u0626\u0621\u0624\u0631\u0644\u0627\u0649\u0629\u0648\u0632\u0638"));
        r3.add(sp(1.5f, T_SPECIAL, A_BACKSPACE, "\u232B"));
        l.row(r3);
        List<Key> r4 = new ArrayList<>();
        r4.add(sp(1.5f, T_SPECIAL, A_SYM, "?123"));
        r4.add(new Key("\u060C", "\u060C"));
        r4.add(sp(4.5f, T_SPACE, A_NONE, ""));
        r4.add(new Key(".", "."));
        r4.add(sp(1.5f, T_ACCENT, A_ENTER, "\u23CE"));
        l.row(r4);
        return l;
    }

    public static Layout symbols() {
        Layout l = new Layout("sym", "?123", false);
        l.row(letters("1234567890"));
        l.row(letters("@#$%&*-+()"));
        List<Key> r3 = new ArrayList<>();
        r3.add(sp(1.5f, T_SPECIAL, A_ALPHA, "ABC"));
        r3.addAll(letters("\"'/:;!?"));
        r3.add(sp(1.5f, T_SPECIAL, A_BACKSPACE, "\u232B"));
        l.row(r3);
        List<Key> r4 = new ArrayList<>();
        r4.add(sp(1.5f, T_SPECIAL, A_SYM2, "=\\<"));
        r4.add(new Key(",", ","));
        r4.add(sp(4.5f, T_SPACE, A_NONE, ""));
        r4.add(new Key(".", "."));
        r4.add(sp(1.5f, T_ACCENT, A_ENTER, "\u23CE"));
        l.row(r4);
        return l;
    }

    public static Layout symbols2() {
        Layout l = new Layout("sym2", "=\\<", false);
        l.row(letters("~`|^<>{}\u00B0"));
        l.row(letters("\u00A3\u00A2\u20AC\u00A5\u221A\u03C0\u00F7\u00D7\u00B6\u2206"));
        List<Key> r3 = new ArrayList<>();
        r3.add(sp(1.5f, T_SPECIAL, A_ALPHA, "ABC"));
        r3.addAll(letters("\\\u00A9\u00AE\u2122\u2713[]"));
        r3.add(sp(1.5f, T_SPECIAL, A_BACKSPACE, "\u232B"));
        l.row(r3);
        List<Key> r4 = new ArrayList<>();
        r4.add(sp(1.5f, T_SPECIAL, A_SYM, "?123"));
        r4.add(new Key(",", ","));
        r4.add(sp(4.5f, T_SPACE, A_NONE, ""));
        r4.add(new Key(".", "."));
        r4.add(sp(1.5f, T_ACCENT, A_ENTER, "\u23CE"));
        l.row(r4);
        return l;
    }
}
