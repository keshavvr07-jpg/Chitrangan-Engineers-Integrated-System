package com.fabrication.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** Slows down guessing and spam: at most N POSTs per 10 minutes per client address on login, register, contact and password forms. */
public class RateLimitFilter extends OncePerRequestFilter {
    private static final Set<String> LIMITED = Set.of("/api/auth/login", "/api/auth/register", "/api/public/contact", "/api/account/password");
    private static final long WINDOW_MS = 10L * 60 * 1000;

    private final int maxAttempts;
    private final Map<String, Deque<Long>> hits = new ConcurrentHashMap<>();

    public RateLimitFilter(int maxAttempts) { this.maxAttempts = maxAttempts; }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain) throws ServletException, IOException {
        if ("POST".equals(req.getMethod()) && LIMITED.contains(req.getRequestURI())) {
            String key = req.getRemoteAddr() + "|" + req.getRequestURI();
            long now = System.currentTimeMillis();
            Deque<Long> q = hits.computeIfAbsent(key, k -> new ArrayDeque<>());
            boolean blocked;
            synchronized (q) {
                while (!q.isEmpty() && now - q.peekFirst() > WINDOW_MS) q.pollFirst();
                blocked = q.size() >= maxAttempts;
                if (!blocked) q.addLast(now);
            }
            if (blocked) {
                res.setStatus(429);
                res.setContentType("application/json");
                res.setCharacterEncoding("UTF-8");
                res.getWriter().write("{\"message\":\"Too many attempts. Please wait 10 minutes and try again.\"}");
                return;
            }
        }
        chain.doFilter(req, res);
    }
}
