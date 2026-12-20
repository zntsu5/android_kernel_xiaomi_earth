package com.ghost.keys;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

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
    public static final int A_HAR = 7;
    public static final int A_AT = 8;
    public static final int A_CALC = 9;
    public static final int A_LEFT = 10;
    public static final int A_RIGHT = 11;
    public static final int A_VOICE = 12;

    public static class Key {
        public String label;
        public String output;
        public float span = 20f;
        public int style = T_NORMAL;
        public int action = A_NONE;

        public Key(String label, String output) {
            this.label = label;
            this.output = output;
        }

        public Key(String label, float span, int style, int action) {
            this.label = label;
            this.span = span;
            this.style = style;
            this.action = action;
        }
    }

    public static class Layout {
        public String id;
        public String name;
        public boolean rtl;
        public int units;
        public List<List<Key>> rows = new ArrayList<>();

        Layout(String id, String name, boolean rtl, int units) {
            this.id = id;
            this.name = name;
            this.rtl = rtl;
            this.units = units;
        }

        Layout row(List<Key> row) {
            rows.add(row);
            return this;
        }
    }

    private static Key sp(float span, int style, int action, String label) {
        return new Key(label, span, style, action);
    }

    private static List<Key> letters(String s, float span) {
        List<Key> row = new ArrayList<>();
        for (char c : s.toCharArray()) row.add(new Key(String.valueOf(c), String.valueOf(c)));
        for (Key k : row) k.span = span;
        return row;
    }

    public static Layout english() {
        return english(true);
    }

    public static Layout english(boolean numbers) {
        Layout l = new Layout("en", "English", false, 200);
        if (numbers) l.row(letters("1234567890", 20));
        l.row(letters("qwertyuiop", 20));
        List<Key> r3 = new ArrayList<>();
        r3.add(sp(10, T_NORMAL, A_NONE, ""));
        r3.addAll(letters("asdfghjkl", 20));
        r3.add(sp(10, T_NORMAL, A_NONE, ""));
        l.row(r3);
        List<Key> r4 = new ArrayList<>();
        r4.add(sp(30, T_SPECIAL, A_SHIFT, ""));
        r4.addAll(letters("zxcvbnm", 20));
        r4.add(sp(30, T_SPECIAL, A_BACKSPACE, ""));
        l.row(r4);
        List<Key> r5 = new ArrayList<>();
        r5.add(sp(30, T_SPECIAL, A_SYM, "?123"));
        r5.add(sp(20, T_SPECIAL, A_SYM2, "@?"));
        r5.add(new Key(",", ","));
        r5.add(sp(80, T_SPACE, A_NONE, ""));
        r5.add(new Key(".", "."));
        r5.add(sp(30, T_ACCENT, A_ENTER, ""));
        l.row(r5);
        return l;
    }

    public static Layout arabic() {
        return arabic(true);
    }

    public static Layout arabic(boolean numbers) {
        Layout l = new Layout("ar", "\u0627\u0644\u0639\u0631\u0628\u064A\u0629", true, 220);
        List<Key> r1 = letters("\u0661\u0662\u0663\u0664\u0665\u0666\u0667\u0668\u0669\u0660", 20);
        r1.add(new Key("@", 20, T_NORMAL, A_AT));
        if (numbers) l.row(r1);

        l.row(letters("\u0636\u0635\u062B\u0642\u0641\u063A\u0639\u0647\u062E\u062D\u062C", 20));
        l.row(letters("\u0634\u0633\u064A\u0628\u0644\u0627\u062A\u0646\u0645\u0643\u0637", 20));

        List<Key> r4 = new ArrayList<>();
        r4.addAll(letters("\u0630\u0626\u0621\u0624\u0631\u0649\u0629\u0648\u0632\u0638\u062F", 17.818f));
        r4.add(sp(24, T_SPECIAL, A_BACKSPACE, ""));
        l.row(r4);

        List<Key> r5 = new ArrayList<>();
        r5.add(sp(24, T_SPECIAL, A_SYM2, "@?"));
        r5.add(sp(26, T_SPECIAL, A_SYM, "123"));
        r5.add(new Key("\u060C", "\u060C"));
        r5.add(sp(90, T_SPACE, A_NONE, ""));
        r5.add(new Key(".", "."));
        r5.add(sp(40, T_ACCENT, A_ENTER, ""));
        l.row(r5);
        return l;
    }

    public static Layout harakat() {
        Layout l = new Layout("har", "\u062A\u0634\u0643\u064A\u0644", true, 220);
        l.row(letters("\u064E\u064F\u0650\u0651\u0652\u064B\u064C\u064D\u0653\u0670\u0640", 20));
        List<Key> r2 = new ArrayList<>();
        r2.add(sp(28, T_SPECIAL, A_ALPHA, "ABC"));
        r2.add(new Key("\u060C", "\u060C"));
        r2.add(sp(102, T_SPACE, A_NONE, ""));
        r2.add(sp(30, T_SPECIAL, A_BACKSPACE, ""));
        r2.add(sp(40, T_ACCENT, A_ENTER, ""));
        l.row(r2);
        return l;
    }

    public static Layout symbols() {
        Layout l = new Layout("sym", "?123", false, 220);
        List<Key> r1 = new ArrayList<>(letters("1234567890", 20));
        r1.add(sp(20, T_SPECIAL, A_BACKSPACE, ""));
        l.row(r1);

        List<Key> r2 = new ArrayList<>();
        r2.add(new Key("@", 20, T_NORMAL, A_AT));
        r2.addAll(letters("#$%&*-+()=", 20));
        l.row(r2);

        l.row(letters(".\u060C?!'\":;_\\|", 20));
        l.row(letters("~^`\u00B0\u00A7\u00A9\u00AE\u2122\u20AC\u00A3\u00A5", 20));

        List<Key> r5 = new ArrayList<>();
        r5.add(sp(26, T_SPECIAL, A_ALPHA, "ABC"));
        r5.add(sp(26, T_SPECIAL, A_SYM2, "=\\<"));
        r5.add(sp(20, T_SPECIAL, A_HAR, "\u0651"));
        r5.add(sp(100, T_SPACE, A_NONE, ""));
        r5.add(new Key(".", "."));
        r5.add(sp(28, T_ACCENT, A_ENTER, ""));
        l.row(r5);
        return l;
    }

    public static Layout symbols2() {
        Layout l = new Layout("sym2", "=\\<", false, 220);
        l.row(letters("\u00F7\u00D7\u2212\u00B1\u221A\u221E\u2248\u2260\u2264\u2265\u2211", 20));
        l.row(letters("\u00B9\u00B2\u00B3\u00BC\u00BD\u00BE\u2030\u00B5\u03C0\u2206\u03A9", 20));
        l.row(letters("\u2190\u2192\u2191\u2193\u21C4\u2605\u2606\u2665\u2666\u2663\u2660", 20));
        l.row(letters("\u00BF\u00A1\u00AB\u00BB\u00B7\u2026\u2039\u203A\u00B6\u00A4\u2116", 20));

        List<Key> r5 = new ArrayList<>();
        r5.add(sp(26, T_SPECIAL, A_ALPHA, "ABC"));
        r5.add(sp(26, T_SPECIAL, A_SYM, "?123"));
        r5.add(new Key("\u060C", "\u060C"));
        r5.add(sp(100, T_SPACE, A_NONE, ""));
        r5.add(new Key(".", "."));
        r5.add(sp(28, T_ACCENT, A_ENTER, ""));
        l.row(r5);
        return l;
    }

    public static final Map<String, String[]> ALT = new HashMap<String, String[]>();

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
        ALT.put("\u0627", new String[]{"\u0623", "\u0625", "\u0622"});
        ALT.put("\u064A", new String[]{"\u0626", "\u0649"});
        ALT.put("\u0648", new String[]{"\u0624"});
        ALT.put("\u0647", new String[]{"\u0629"});
        ALT.put("\u0644", new String[]{"\u0644\u0627"});
        ALT.put(".", new String[]{"\u2026"});
        ALT.put(",", new String[]{"\u060C"});
        ALT.put("?", new String[]{"\u061F"});
        ALT.put("!", new String[]{"\u00A1"});
    }

    public static String[] alts(String label) {
        if (label == null) return null;
        return ALT.get(label);
    }
}
