package com.medimap.util;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Small helpers that reproduce the JavaScript coercion rules the Node API relied on. */
public final class Js {
    private Js() { }

    private static final Pattern FLOAT_PREFIX = Pattern.compile("^\\s*([+-]?(?:\\d+\\.?\\d*|\\.\\d+)(?:[eE][+-]?\\d+)?)");

    /** JS Number(x). */
    public static double number(Object v) {
        if (v == null) return 0;
        if (v instanceof Number n) return n.doubleValue();
        if (v instanceof Boolean b) return b ? 1 : 0;
        String s = v.toString().trim();
        if (s.isEmpty()) return 0;
        try { return Double.parseDouble(s); } catch (NumberFormatException e) { return Double.NaN; }
    }

    /** JS parseFloat(x) (null / garbage -> NaN). */
    public static double parseFloat(String s) {
        if (s == null) return Double.NaN;
        Matcher m = FLOAT_PREFIX.matcher(s);
        return m.find() ? Double.parseDouble(m.group(1)) : Double.NaN;
    }

    /** JS Number.isInteger(x). */
    public static boolean isInteger(double d) {
        return !Double.isNaN(d) && !Double.isInfinite(d) && d == Math.rint(d);
    }

    /** JS String(x). */
    public static String string(Object v) {
        if (v == null) return "null";
        if (v instanceof Double d && d == Math.rint(d) && !Double.isInfinite(d) && Math.abs(d) < 1e15) return String.valueOf(d.longValue());
        return v.toString();
    }

    /** JS truthiness. */
    public static boolean truthy(Object v) {
        if (v == null) return false;
        if (v instanceof Boolean b) return b;
        if (v instanceof Number n) { double d = n.doubleValue(); return d != 0 && !Double.isNaN(d); }
        if (v instanceof CharSequence s) return s.length() > 0;
        return true;
    }

    /** JS String(x || ''). */
    public static String stringOrEmpty(Object v) {
        return truthy(v) ? string(v) : "";
    }
}
