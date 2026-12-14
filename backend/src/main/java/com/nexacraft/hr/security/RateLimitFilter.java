package com.nexacraft.hr.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

@Component
public class RateLimitFilter extends OncePerRequestFilter {
    private final boolean enabled;
    private final int authRpm;
    private final int apiRpm;
    private final Map<String, WindowCounter> counters = new ConcurrentHashMap<>();

    public RateLimitFilter(
            @Value("${app.rate-limit.enabled:true}") boolean enabled,
            @Value("${app.rate-limit.auth-rpm:120}") int authRpm,
            @Value("${app.rate-limit.api-rpm:300}") int apiRpm
    ) {
        this.enabled = enabled;
        this.authRpm = authRpm;
        this.apiRpm = apiRpm;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        if (!enabled || !request.getRequestURI().startsWith("/api/")) {
            filterChain.doFilter(request, response);
            return;
        }
        String ip = request.getHeader("X-Forwarded-For");
        ip = (ip != null && !ip.isBlank()) ? ip.split(",")[0].trim() : request.getRemoteAddr();
        boolean isAuth = request.getRequestURI().startsWith("/api/auth/");
        int limit = isAuth ? authRpm : apiRpm;
        String key = ip + ":" + (isAuth ? "auth" : "api");

        long currentMinute = System.currentTimeMillis() / 60000L;
        WindowCounter counter = counters.compute(key, (k, existing) -> {
            if (existing == null || existing.minute != currentMinute) {
                return new WindowCounter(currentMinute);
            }
            return existing;
        });

        if (counter.count.incrementAndGet() > limit) {
            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            response.setContentType("application/json");
            response.getWriter().write("{\"success\":false,\"message\":\"Rate limit exceeded. Please try again shortly.\"}");
            return;
        }
        filterChain.doFilter(request, response);
    }

    private static class WindowCounter {
        final long minute;
        final AtomicInteger count = new AtomicInteger(0);
        WindowCounter(long minute) { this.minute = minute; }
    }
}
