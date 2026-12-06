package com.huumod.ecommerce.contract.configuration;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit tests for {@link RateLimiterFilter}.
 *
 * <p>Pure unit tests: no Spring context, only spring-test mock request/response objects.
 *
 * <p>Limits under test:
 * <ul>
 *   <li>strict bucket  (/auth/** and /users/create): capacity 5, refill 5 per minute</li>
 *   <li>general bucket (everything else): capacity 20, refill 10 per second</li>
 * </ul>
 */
class RateLimiterFilterTest {

    private static final String CONTEXT_PATH = "/ecommerce";
    private static final String IP_A = "10.0.0.1";
    private static final String IP_B = "10.0.0.2";

    private static final int STRICT_CAPACITY = 5;
    private static final int GENERAL_CAPACITY = 20;

    private RateLimiterFilter filter;

    @BeforeEach
    void setUp() {
        // New filter per test => fresh, empty bucket caches.
        filter = new RateLimiterFilter();
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private record Result(MockHttpServletResponse response, boolean passedThrough) {
        int status() {
            return response.getStatus();
        }

        boolean blocked() {
            return response.getStatus() == 429;
        }
    }

    private Result send(String servletPath, String ip) throws Exception {
        return send(servletPath, ip, null);
    }

    private Result send(String servletPath, String ip, String apiKey) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", CONTEXT_PATH + servletPath);
        request.setContextPath(CONTEXT_PATH);
        request.setServletPath(servletPath);
        request.setRemoteAddr(ip);
        if (apiKey != null) {
            request.addHeader("X-API-Key", apiKey);
        }

        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        // MockFilterChain records the request only if the filter called chain.doFilter(...)
        return new Result(response, chain.getRequest() != null);
    }

    /** Sends requests until one is blocked (max 100) and returns the blocked result. */
    private Result exhaust(String servletPath, String ip) throws Exception {
        for (int i = 0; i < 100; i++) {
            Result result = send(servletPath, ip);
            if (result.blocked()) {
                return result;
            }
        }
        throw new AssertionError("Bucket was never exhausted for " + servletPath);
    }

    // ------------------------------------------------------------------
    // Strict bucket: /auth/** and /users/create
    // ------------------------------------------------------------------

    @Test
    @DisplayName("/auth/login: allows exactly 5 requests, then returns 429")
    void authEndpoint_allowsBurstOfFiveThenBlocks() throws Exception {
        for (int i = 1; i <= STRICT_CAPACITY; i++) {
            Result result = send("/auth/login", IP_A);
            assertThat(result.blocked()).as("request #%d", i).isFalse();
            assertThat(result.passedThrough()).as("request #%d reaches the chain", i).isTrue();
        }

        Result sixth = send("/auth/login", IP_A);

        assertThat(sixth.status()).isEqualTo(429);
        assertThat(sixth.passedThrough()).isFalse();
    }

    @Test
    @DisplayName("/users/create uses the strict bucket")
    void usersCreate_usesStrictBucket() throws Exception {
        for (int i = 0; i < STRICT_CAPACITY; i++) {
            assertThat(send("/users/create", IP_A).blocked()).isFalse();
        }

        assertThat(send("/users/create", IP_A).blocked()).isTrue();
    }

    @Test
    @DisplayName("All /auth/** paths share one strict bucket per IP")
    void authPaths_shareTheSameStrictBucket() throws Exception {
        send("/auth/login", IP_A);
        send("/auth/refreshToken", IP_A);
        send("/auth/introspect", IP_A);
        send("/auth/logout", IP_A);
        send("/auth/login", IP_A);

        assertThat(send("/auth/refreshToken", IP_A).blocked()).isTrue();
    }

    @Test
    @DisplayName("A path that only starts with 'auth' (e.g. /authors) is NOT strict")
    void pathWithAuthPrefixButNoSlash_usesGeneralBucket() throws Exception {
        for (int i = 0; i < STRICT_CAPACITY + 3; i++) {
            assertThat(send("/authors", IP_A).blocked()).as("request #%d", i + 1).isFalse();
        }
    }

    // ------------------------------------------------------------------
    // General bucket
    // ------------------------------------------------------------------

    @Test
    @DisplayName("General endpoint: allows a burst of 20 requests")
    void generalEndpoint_allowsBurstOfTwenty() throws Exception {
        for (int i = 1; i <= GENERAL_CAPACITY; i++) {
            Result result = send("/search/product", IP_A);
            assertThat(result.blocked()).as("request #%d", i).isFalse();
            assertThat(result.passedThrough()).isTrue();
        }
    }

    @Test
    @DisplayName("General endpoint: blocks once the burst is used up")
    void generalEndpoint_blocksAfterBurst() throws Exception {
        int allowed = 0;
        int blocked = 0;

        // The general bucket refills at 10 tokens/s, so a tight loop may let at most
        // a token or two through on top of the 20-token burst.
        for (int i = 0; i < 40; i++) {
            if (send("/search/product", IP_A).blocked()) {
                blocked++;
            } else {
                allowed++;
            }
        }

        assertThat(allowed).isBetween(GENERAL_CAPACITY, GENERAL_CAPACITY + 2);
        assertThat(blocked).isGreaterThanOrEqualTo(40 - GENERAL_CAPACITY - 2);
    }

    @Test
    @DisplayName("Strict and general buckets are independent for the same IP")
    void strictAndGeneralBuckets_areIndependent() throws Exception {
        exhaust("/auth/login", IP_A);

        // Login is blocked, but the same IP can still use normal endpoints.
        assertThat(send("/auth/login", IP_A).blocked()).isTrue();
        assertThat(send("/search/product", IP_A).blocked()).isFalse();
    }

    // ------------------------------------------------------------------
    // Client identity
    // ------------------------------------------------------------------

    @Test
    @DisplayName("Different IPs have independent buckets")
    void differentIps_haveIndependentBuckets() throws Exception {
        exhaust("/auth/login", IP_A);

        assertThat(send("/auth/login", IP_A).blocked()).isTrue();
        assertThat(send("/auth/login", IP_B).blocked()).isFalse();
    }

    @Test
    @DisplayName("Changing the X-API-Key header does not give a fresh bucket")
    void spoofedApiKeyHeader_doesNotBypassLimit() throws Exception {
        for (int i = 0; i < STRICT_CAPACITY; i++) {
            assertThat(send("/auth/login", IP_A, "key-" + i).blocked()).isFalse();
        }

        // Attacker rotates the header value on every request: still limited by IP.
        for (int i = 0; i < 10; i++) {
            Result result = send("/auth/login", IP_A, "random-" + i);
            assertThat(result.blocked()).as("spoofed request #%d", i + 1).isTrue();
        }
    }

    @Test
    @DisplayName("The context path is ignored when matching strict paths")
    void contextPath_isIgnoredWhenMatchingPaths() throws Exception {
        // The helper sends requestURI=/ecommerce/auth/login with servletPath=/auth/login.
        // If the filter matched on the request URI, this would fall into the general bucket
        // and never block after 5 requests.
        for (int i = 0; i < STRICT_CAPACITY; i++) {
            send("/auth/login", IP_A);
        }

        assertThat(send("/auth/login", IP_A).blocked()).isTrue();
    }

    // ------------------------------------------------------------------
    // Response format
    // ------------------------------------------------------------------

    @Test
    @DisplayName("Allowed request exposes X-RateLimit-Remaining")
    void allowedRequest_setsRemainingHeader() throws Exception {
        Result first = send("/auth/login", IP_A);
        Result second = send("/auth/login", IP_A);

        assertThat(first.response().getHeader("X-RateLimit-Remaining")).isEqualTo("4");
        assertThat(second.response().getHeader("X-RateLimit-Remaining")).isEqualTo("3");
    }

    @Test
    @DisplayName("Blocked request returns 429 with Retry-After and a JSON body")
    void blockedRequest_hasRetryAfterAndJsonBody() throws Exception {
        Result blocked = exhaust("/auth/login", IP_A);
        MockHttpServletResponse response = blocked.response();

        assertThat(response.getStatus()).isEqualTo(429);
        assertThat(blocked.passedThrough()).isFalse();

        // Strict bucket refills 1 token every 12 seconds.
        String retryAfter = response.getHeader("Retry-After");
        assertThat(retryAfter).isNotNull();
        assertThat(Long.parseLong(retryAfter)).isBetween(1L, 12L);

        assertThat(response.getContentType()).startsWith("application/json");
        assertThat(response.getContentAsString())
                .isEqualTo("{\"code\":429,\"message\":\"Too many requests\"}");
    }

    @Test
    @DisplayName("Blocked request does not set X-RateLimit-Remaining")
    void blockedRequest_doesNotSetRemainingHeader() throws Exception {
        Result blocked = exhaust("/auth/login", IP_A);

        assertThat(blocked.response().getHeader("X-RateLimit-Remaining")).isNull();
    }

    // ------------------------------------------------------------------
    // Refill (time based)
    // ------------------------------------------------------------------

    @Test
    @DisplayName("General bucket refills over time and allows requests again")
    void generalBucket_refillsAfterWaiting() throws Exception {
        exhaust("/search/product", IP_A);
        assertThat(send("/search/product", IP_A).blocked()).isTrue();

        // Refill is 10 tokens/s, so ~250 ms yields about 2 tokens.
        Thread.sleep(300);

        assertThat(send("/search/product", IP_A).blocked()).isFalse();
    }

    // ------------------------------------------------------------------
    // Thread safety
    // ------------------------------------------------------------------

    @Test
    @DisplayName("Concurrent requests from one IP never exceed the burst capacity")
    void concurrentRequests_doNotExceedCapacity() throws Exception {
        int threads = 64;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger allowed = new AtomicInteger();
        List<Future<Void>> futures = new ArrayList<>();

        try {
            for (int i = 0; i < threads; i++) {
                Callable<Void> task = () -> {
                    ready.countDown();
                    start.await();
                    if (send("/search/product", IP_A).passedThrough()) {
                        allowed.incrementAndGet();
                    }
                    return null;
                };
                futures.add(pool.submit(task));
            }

            ready.await(5, TimeUnit.SECONDS);
            start.countDown();

            for (Future<Void> future : futures) {
                future.get(10, TimeUnit.SECONDS);
            }
        } finally {
            pool.shutdownNow();
        }

        // 20 burst tokens, plus at most a token or two refilled while the threads ran.
        assertThat(allowed.get()).isBetween(GENERAL_CAPACITY, GENERAL_CAPACITY + 2);
    }
}