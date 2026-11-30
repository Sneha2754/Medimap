package com.medimap.config;

import com.medimap.store.DataStore;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.locks.ReentrantLock;

/**
 * For every /api request: adds the same security headers the Node server sent, rejects bodies over 1 MB,
 * and serialises request handling (the Node server was single-threaded, the JSON store relies on that).
 */
@Component
public class ApiFilter extends OncePerRequestFilter {
    private final DataStore store;

    public ApiFilter(DataStore store) { this.store = store; }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith("/api/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        res.setHeader("Cache-Control", "no-store");
        res.setHeader("X-Content-Type-Options", "nosniff");

        if (req.getContentLengthLong() > 1_000_000L) {
            res.setStatus(413);
            res.setContentType("application/json;charset=UTF-8");
            res.getOutputStream().write("{\"error\":\"Payload too large\"}".getBytes(StandardCharsets.UTF_8));
            return;
        }

        ReentrantLock lock = store.lock();
        lock.lock();
        try {
            chain.doFilter(req, res);
        } finally {
            lock.unlock();
        }
    }
}
