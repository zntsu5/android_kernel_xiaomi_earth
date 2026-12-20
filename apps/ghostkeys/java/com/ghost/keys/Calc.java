package com.ghost.keys;

import java.util.Locale;

public class Calc {

    private final String s;
    private int i;

    private Calc(String s) {
        this.s = s;
    }

    public static String eval(String expr) {
        if (expr == null || expr.trim().isEmpty()) return "";
        try {
            String clean = expr.replace('\u00D7', '*').replace('\u00F7', '/').replace('\u2212', '-');
            Calc c = new Calc(clean);
            double v = c.expr();
            if (c.i < c.s.length()) return "";
            if (Double.isNaN(v) || Double.isInfinite(v)) return "";
            return trim(v);
        } catch (Throwable t) {
            return "";
        }
    }

    private static String trim(double v) {
        if (Math.abs(v - Math.rint(v)) < 1e-9) return String.valueOf((long) Math.rint(v));
        String r = String.format(Locale.US, "%.6f", v);
        while (r.endsWith("0")) r = r.substring(0, r.length() - 1);
        if (r.endsWith(".")) r = r.substring(0, r.length() - 1);
        return r;
    }

    private double expr() {
        double v = term();
        while (i < s.length()) {
            char c = s.charAt(i);
            if (c == '+') {
                i++;
                v += term();
            } else if (c == '-') {
                i++;
                v -= term();
            } else {
                break;
            }
        }
        return v;
    }

    private double term() {
        double v = factor();
        while (i < s.length()) {
            char c = s.charAt(i);
            if (c == '*') {
                i++;
                v *= factor();
            } else if (c == '/') {
                i++;
                v /= factor();
            } else {
                break;
            }
        }
        return v;
    }

    private double factor() {
        if (i < s.length() && s.charAt(i) == '(') {
            i++;
            double v = expr();
            if (i < s.length() && s.charAt(i) == ')') i++;
            return v;
        }
        if (i < s.length() && s.charAt(i) == '-') {
            i++;
            return -factor();
        }
        int start = i;
        while (i < s.length() && (Character.isDigit(s.charAt(i)) || s.charAt(i) == '.')) i++;
        if (start == i) throw new IllegalArgumentException("number expected");
        return Double.parseDouble(s.substring(start, i));
    }
}
