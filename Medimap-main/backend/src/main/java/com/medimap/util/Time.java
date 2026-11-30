package com.medimap.util;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

/** ISO-8601 timestamps formatted exactly like JavaScript's Date#toISOString (always 3 fractional digits). */
public final class Time {
    private Time() { }

    private static final DateTimeFormatter ISO = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'").withZone(ZoneOffset.UTC);

    public static String nowIso() { return ISO.format(Instant.now()); }

    public static String iso(long epochMillis) { return ISO.format(Instant.ofEpochMilli(epochMillis)); }

    public static Instant parse(String iso) { return Instant.parse(iso); }
}
