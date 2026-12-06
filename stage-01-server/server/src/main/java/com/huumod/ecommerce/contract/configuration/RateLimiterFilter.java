package com.huumod.ecommerce.contract.configuration;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.ConsumptionProbe;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.jspecify.annotations.NullMarked;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Duration;

@Component
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class RateLimiterFilter extends OncePerRequestFilter {

    Cache<String, Bucket> general = cache();
    Cache<String, Bucket> strict = cache();

    private static Cache<String, Bucket> cache() {
        return Caffeine.newBuilder()
                .expireAfterAccess(Duration.ofMinutes(10))
                .maximumSize(100_000)
                .build();
    }

    private static Bucket generalBucket() {
        return Bucket.builder().addLimit(Bandwidth.builder()
                .capacity(20)
                .refillGreedy(10, Duration.ofSeconds(1))
                        .build())
                .build();
    }

    private static Bucket strictBucket() {
        return Bucket.builder().addLimit(Bandwidth.builder()
                .capacity(5)
                .refillGreedy(5, Duration.ofMinutes(1))
                        .build())
                .build();
    }

    @NullMarked
    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {

        String path = req.getServletPath();
        boolean sensitive = path.startsWith("/auth/") || path.equals("/users/create");

        String ip = req.getRemoteAddr();
        Bucket bucket = sensitive
                ? strict.get(ip, k -> strictBucket())
                : general.get(ip, k -> generalBucket());

        ConsumptionProbe probe = bucket.tryConsumeAndReturnRemaining(1);
        if (probe.isConsumed()) {
            res.setHeader("X-RateLimit-Remaining", String.valueOf(probe.getRemainingTokens()));
            chain.doFilter(req, res);
            return;
        }

        long wait = Math.max(1, (long) Math.ceil(probe.getNanosToWaitForRefill() / 1e9));
        res.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
        res.setHeader("Retry-After", String.valueOf(wait));
        res.setContentType("application/json;charset=UTF-8");
        res.getWriter().write("{\"code\":429,\"message\":\"Too many requests\"}");
    }
}
