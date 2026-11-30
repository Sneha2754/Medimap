package com.medimap.web;

import com.medimap.util.Js;

import java.util.Map;

/**
 * Lenient JSON request body with JavaScript-style coercion (the Node API never rejected odd types,
 * it just coerced them), so the frontend keeps working unchanged.
 */
public class JsonBody {
    private final Map<String, Object> map;

    public JsonBody(Map<String, Object> map) { this.map = map; }

    /** key present (JS: value !== undefined). */
    public boolean has(String key) { return map.containsKey(key); }

    public Object raw(String key) { return map.get(key); }

    /** JS: String(body[key] || '') */
    public String str(String key) { return Js.stringOrEmpty(map.get(key)); }

    /** JS: String(body[key] || fallback) */
    public String str(String key, String fallback) {
        String s = str(key);
        return s.isEmpty() ? fallback : s;
    }

    /** JS: String(body[key]) – only meaningful after has(key). */
    public String strExact(String key) { return Js.string(map.get(key)); }

    /** JS: Number(body[key]) (NaN when missing/not numeric). */
    public double num(String key) { return map.containsKey(key) ? Js.number(map.get(key)) : Double.NaN; }

    /** JS: !!body[key] */
    public boolean truthy(String key) { return Js.truthy(map.get(key)); }

    /** The value if it is a real JSON string, else null (JS strict equality against string literals). */
    public String strictString(String key) { return map.get(key) instanceof String s ? s : null; }
}
