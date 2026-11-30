package com.medimap.util;

public record Loc(double lat, double lng) {
    public static final Loc DEFAULT = new Loc(23.2599, 77.4126); // Bhopal

    /** Mirrors parseLoc(): both values must be finite numbers, otherwise Bhopal is used. */
    public static Loc parse(String lat, String lng) {
        double a = Js.parseFloat(lat), b = Js.parseFloat(lng);
        return Double.isFinite(a) && Double.isFinite(b) ? new Loc(a, b) : DEFAULT;
    }
}
