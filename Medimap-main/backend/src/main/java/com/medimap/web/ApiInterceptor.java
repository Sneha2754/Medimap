package com.medimap.web;

import com.medimap.model.User;
import com.medimap.security.JwtService;
import com.medimap.store.DataStore;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** Rate-limits POST /api/auth/* (30 / min / IP) and enforces @Auth (token + role). */
public class ApiInterceptor implements HandlerInterceptor {
    public static final String USER_ATTR = "medimap.user";

    private static final long WINDOW_MS = 60_000, CLEANUP_MS = 10 * 60_000;
    private static final int MAX_HITS = 30;

    private final JwtService jwt;
    private final DataStore store;
    private final Map<String, Deque<Long>> hits = new HashMap<>();
    private long lastCleanup = System.currentTimeMillis();

    public ApiInterceptor(JwtService jwt, DataStore store) {
        this.jwt = jwt;
        this.store = store;
    }

    @Override
    public boolean preHandle(HttpServletRequest req, HttpServletResponse res, Object handler) {
        if (!(handler instanceof HandlerMethod hm)) return true;

        String path = req.getRequestURI();
        if ("POST".equals(req.getMethod()) && path.startsWith("/api/auth/") && rateLimited(clientIp(req))) {
            throw new HttpError(429, "Too many attempts – try again in a minute");
        }

        Auth auth = hm.getMethodAnnotation(Auth.class);
        if (auth == null) return true;

        String header = Optional.ofNullable(req.getHeader("Authorization")).orElse("");
        String token = header.startsWith("Bearer ") ? header.substring(7) : header;
        User user = token.isEmpty() ? null : jwt.verify(token)
                .flatMap(id -> store.db().users.stream().filter(u -> u.id == id).findFirst())
                .orElse(null);
        if (user == null || !user.active) throw new HttpError(401, "Please log in again");
        if (auth.roles().length > 0 && !Arrays.asList(auth.roles()).contains(user.role)) {
            throw new HttpError(403, "You do not have access to this resource");
        }
        req.setAttribute(USER_ATTR, user);
        return true;
    }

    private static String clientIp(HttpServletRequest req) {
        String fwd = req.getHeader("X-Forwarded-For");
        return fwd != null && !fwd.isBlank() ? fwd : req.getRemoteAddr();
    }

    // called while the request lock is held (ApiFilter), so plain collections are safe
    private boolean rateLimited(String ip) {
        long now = System.currentTimeMillis();
        if (now - lastCleanup > CLEANUP_MS) { hits.clear(); lastCleanup = now; }
        Deque<Long> q = hits.computeIfAbsent(ip, k -> new ArrayDeque<>());
        while (!q.isEmpty() && now - q.peekFirst() >= WINDOW_MS) q.pollFirst();
        q.addLast(now);
        return q.size() > MAX_HITS;
    }
}
