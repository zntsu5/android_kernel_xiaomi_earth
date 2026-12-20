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
        l.row(letters("1234567890"));
        l.row(letters("qwertyuiop"));
        List<Key> r3 = new ArrayList<>();
        r3.add(sp(0.5f, T_NORMAL, A_NONE, ""));
        r3.addAll(letters("asdfghjkl"));
        r3.add(sp(0.5f, T_NORMAL, A_NONE, ""));
        l.row(r3);
        List<Key> r4 = new ArrayList<>();
        r4.add(sp(1.4f, T_SPECIAL, A_SHIFT, ""));
        r4.addAll(letters("zxcvbnm"));
        r4.add(sp(1.4f, T_SPECIAL, A_BACKSPACE, ""));
        l.row(r4);
        List<Key> r5 = new ArrayList<>();
        r5.add(sp(1.2f, T_SPECIAL, A_SYM, "?123"));
        r5.add(sp(1.0f, T_SPECIAL, A_SYM2, "@?"));
        r5.add(new Key(",", ","));
        r5.add(sp(3.0f, T_SPACE, A_NONE, ""));
        r5.add(new Key(".", "."));
        r5.add(sp(1.4f, T_ACCENT, A_ENTER, ""));
        l.row(r5);
        return l;
    }

    public static Layout arabic() {
        Layout l = new Layout("ar", "\u0627\u0644\u0639\u0631\u0628\u064A\u0629", true);
        l.row(letters("\u0661\u0662\u0663\u0664\u0665\u0666\u0667\u0668\u0669\u0660"));
        l.row(letters("\u0636\u0635\u062B\u0642\u0641\u063A\u0639\u0647\u062E\u062D\u062C"));
        l.row(letters("\u0634\u0633\u064A\u0628\u0644\u0627\u062A\u0646\u0645\u0643\u0637"));
        l.row(letters("\u0630\u062F\u0626\u0621\u0624\u0631\u0649\u0629\u0648\u0632\u0638"));
        List<Key> r5 = new ArrayList<>();
        r5.add(sp(1.2f, T_SPECIAL, A_SHIFT, ""));
        r5.add(sp(1.2f, T_SPECIAL, A_SYM, "?123"));
        r5.add(sp(1.0f, T_SPECIAL, A_SYM2, "@?"));
        r5.add(new Key("\u060C", "\u060C"));
        r5.add(sp(2.6f, T_SPACE, A_NONE, ""));
        r5.add(new Key(".", "."));
        r5.add(sp(1.4f, T_ACCENT, A_ENTER, ""));
        l.row(r5);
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

    public static final java.util.Map<String, String[]> ALT = new java.util.HashMap<String, String[]>();

    static {
        ALT.put("a", new String[]{"\u00E1", "\u00E0", "\u00E2", "\u00E4", "\u00E5", "\u00E3"});
        ALT.put("c", new String[]{"\u00E7", "\u0107", "\u010D"});
        ALT.put("d", new String[]{"\u010F"});
        ALT.put("e", new String[]{"\u00E9", "\u00E8", "\u00EA", "\u00EB", "\u0119"});
        ALT.put("i", new String[]{"\u00ED", "\u00EC", "\u00EE", "\u00EF"});
        ALT.put("l", new String[]{"\u0142"});
        ALT.put("n", new String[]{"\u00F1", "\u0144"});
        ALT.put("o", new String[]{"\u00F3", "\u00F2", "\u00F4", "\u00F6", "\u00F5", "\u00F8"});
        ALT.put("r", new String[]{"\u0159"});
        ALT.put("s", new String[]{"\u015B", "\u0161", "\u00DF"});
        ALT.put("t", new String[]{"\u0165"});
        ALT.put("u", new String[]{"\u00FA", "\u00F9", "\u00FB", "\u00FC"});
        ALT.put("y", new String[]{"\u00FD", "\u00FF"});
        ALT.put("z", new String[]{"\u017A", "\u017E"});
        ALT.put("\u0627", new String[]{"\u0623", "\u0625", "\u0622"});
        ALT.put("\u064A", new String[]{"\u0626"});
        ALT.put("\u0648", new String[]{"\u0624"});
        ALT.put("\u0647", new String[]{"\u0629"});
        ALT.put("\u0644", new String[]{"\u0644\u0627"});
        ALT.put("\u0649", new String[]{"\u064A"});
        ALT.put(".", new String[]{"\u2026"});
        ALT.put(",", new String[]{"\u060C"});
        ALT.put("?", new String[]{"\u061F"});
        ALT.put("!", new String[]{"\u00A1"});
    }

    static {
        ALT.put("1", new String[]{"!"});
        ALT.put("2", new String[]{"@"});
        ALT.put("3", new String[]{"#"});
        ALT.put("4", new String[]{"$"});
        ALT.put("5", new String[]{"%"});
        ALT.put("6", new String[]{"^"});
        ALT.put("7", new String[]{"&"});
        ALT.put("8", new String[]{"*"});
        ALT.put("9", new String[]{"("});
        ALT.put("0", new String[]{")"});
        ALT.put("\u0661", new String[]{"!"});
        ALT.put("\u0662", new String[]{"@"});
        ALT.put("\u0663", new String[]{"#"});
        ALT.put("\u0664", new String[]{"$"});
        ALT.put("\u0665", new String[]{"%"});
        ALT.put("\u0666", new String[]{"^"});
        ALT.put("\u0667", new String[]{"&"});
        ALT.put("\u0668", new String[]{"*"});
        ALT.put("\u0669", new String[]{"("});
        ALT.put("\u0660", new String[]{")"});
        ALT.put("\u0649", new String[]{"\u064A"});
    }

    public static String[] alts(String label) {
        if (label == null) return null;
        return ALT.get(label);
    }
}
