# Rate Limiting (Token Bucket)

This document describes how rate limiting is configured in the Ecommerce server and the results of manually testing it.

## 1. Overview

The API is protected by a **token bucket** rate limiter built with [Bucket4j](https://github.com/bucket4j/bucket4j) (`bucket4j_jdk17-core` 8.14.0).

How a token bucket works:

- Each client has a bucket that holds up to `capacity` tokens.
- Tokens are refilled at a steady rate, never exceeding the capacity.
- Every request consumes one token. If the bucket is empty, the request is rejected with `429 Too Many Requests`.
- This allows short bursts (up to `capacity`) while enforcing an average rate over time.

## 2. Configuration

Two buckets are used, per client IP:

| Bucket | Applies to | Capacity (burst) | Refill | Sustained rate |
|---|---|---|---|---|
| `strict` | `/auth/**` and `/users/create` | 5 | 5 tokens / minute | about 1 request every 12 s |
| `general` | all other endpoints | 20 | 10 tokens / second | 10 requests / s |

The strict bucket protects login and registration against brute-force and credential-stuffing attacks.

### Key design decisions

- **Client identity is the IP address** (`request.getRemoteAddr()`). A client-supplied header such as `X-API-Key` is *not* trusted, because it can be changed on every request to get a fresh bucket and bypass the limit.
- **Buckets are stored in a Caffeine cache** with `expireAfterAccess(10 min)` and `maximumSize(100_000)`, so idle clients are evicted and memory cannot grow without bound.
- **The filter runs before JWT decoding.** It is registered in the Spring Security chain with `addFilterBefore(..., BearerTokenAuthenticationFilter.class)`. Requests with invalid or missing tokens are therefore also rate limited, and the JWT decode cost is not paid for blocked requests.
- **CORS headers are preserved.** `CorsFilter` runs earlier in the chain, so 429 responses still carry CORS headers and the browser frontend can read them.
- **Path matching uses `getServletPath()`**, which excludes the `/ecommerce` context path.

### Files

| File | Purpose |
|---|---|
| `contract/configuration/RateLimiterFilter.java` | The filter and bucket definitions |
| `contract/configuration/SecurityConfig.java` | Registers the filter before `BearerTokenAuthenticationFilter` |
| `application.yaml` | `server.forward-headers-strategy` (see Deployment notes) |
| `pom.xml` | `bucket4j_jdk17-core` and `caffeine` dependencies |

### Filter logic (summary)

```java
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
} else {
    long wait = Math.max(1, (long) Math.ceil(probe.getNanosToWaitForRefill() / 1e9));
    res.setStatus(429);
    res.setHeader("Retry-After", String.valueOf(wait));
    res.setContentType("application/json;charset=UTF-8");
    res.getWriter().write("{\"code\":429,\"message\":\"Too many requests\"}");
}
```

## 3. Response behavior

**Allowed request**

- Normal response from the endpoint
- Header `X-RateLimit-Remaining: <tokens left>`

**Blocked request**

```
HTTP/1.1 429
Retry-After: 7
Content-Type: application/json;charset=UTF-8

{"code":429,"message":"Too many requests"}
```

`Retry-After` is the number of seconds until a token is available again.

## 4. Test results

All tests were run manually with `curl` against `http://localhost:8080/ecommerce`.

### 4.1 Burst limit on the login endpoint

```bash
for i in {1..8}; do
  curl -s -o /dev/null -w "%{http_code}\n" -X POST http://localhost:8080/ecommerce/auth/login \
    -H 'Content-Type: application/json' -d '{"name":"admin","password":"wrong"}'
done
```

Result:

```
401 401 401 401 401 429 429 429
```

The first 5 requests reached the application (wrong password gives `401`). From the 6th request the limiter returned `429`. This matches the strict bucket capacity of 5.

### 4.2 Blocked response headers

Result after emptying the bucket:

```
HTTP/1.1 429
Retry-After: 7
Content-Type: application/json;charset=UTF-8
Content-Length: 42

{"code":429,"message":"Too many requests"}
```

A second request 4 seconds later returned `Retry-After: 4`, so the countdown matches the refill rate (one token every 12 seconds).

### 4.3 Token refill

After waiting about 13 seconds, a request was allowed again and returned `401` with `X-RateLimit-Remaining` present, confirming tokens refill over time.

### 4.4 General endpoint

```bash
for i in {1..40}; do curl -s -o /dev/null -w "%{http_code} " \
  http://localhost:8080/ecommerce/search/product; done; echo
```

The first ~30 requests passed through the limiter (capacity 20 plus tokens refilled during the loop at 10/s), after which `429` responses began and were interleaved with occasional allowed requests as tokens refilled. The `500` status on this endpoint comes from the search service itself (not from the limiter) and is tracked separately.

### 4.5 Summary

| Check | Result |
|---|---|
| Burst limit on `/auth/**` (5) | Pass: 5 allowed, then 429 |
| Token refill over time | Pass |
| `Retry-After` header | Pass: present and counts down |
| JSON 429 body and content type | Pass |
| `X-RateLimit-Remaining` header | Pass |
| Wrong password and unknown user return the same response | Pass: both `401` / code `1001` |
| General endpoint limit (20 burst, 10/s) | Pass |

## 5. Related fixes made while testing

- **`AuthenticationService.authenticate()`** threw a `NullPointerException` (HTTP 500) when the user did not exist. It now uses `orElseThrow(() -> new AppException(ErrorCode.UNAUTHENTICATED))`, so unknown users and wrong passwords return the same `401`. This also prevents username enumeration.
- **Unknown URLs** returned a `500` (code `9999`) because the catch-all handler in `GlobalExceptionHandler` swallowed `NoResourceFoundException`. Add a dedicated handler so they return `404`:

```java
@ExceptionHandler(NoResourceFoundException.class)
public ResponseEntity<ApiResponse<?>> handleNotFound(NoResourceFoundException e) {
    return buildResponse(HttpStatus.NOT_FOUND, 404, "Resource not found");
}
```

## 6. Deployment notes and limitations

- **Reverse proxy / load balancer:** behind nginx, Docker networking or a cloud load balancer, `getRemoteAddr()` returns the proxy address and all users would share one bucket. Set the following only when the proxy is trusted, otherwise clients can spoof `X-Forwarded-For` and bypass the limit:

  ```yaml
  server:
    forward-headers-strategy: native
  ```

- **Multiple instances:** buckets live in each JVM's memory, so with N instances the effective limit is N times higher, and counters reset on restart. For a shared limit, move the buckets to Redis with `bucket4j-redis` and a `ProxyManager`. Redis is already available in `docker-compose.yaml`.
- **Shared IPs:** users behind the same NAT (office, campus) share one bucket. If this becomes a problem, add a per-username limit inside the authentication service.
- **Default credentials:** the seeded `admin` / `admin` account must be changed before any public deployment. Rate limiting slows guessing but does not replace a strong password.

## 7. How to re-run the tests

```bash
# 1. Exhaust the strict bucket, then inspect the 429 response
for i in {1..6}; do curl -s -o /dev/null -X POST http://localhost:8080/ecommerce/auth/login \
  -H 'Content-Type: application/json' -d '{"name":"admin","password":"wrong"}'; done; \
curl -i -X POST http://localhost:8080/ecommerce/auth/login \
  -H 'Content-Type: application/json' -d '{"name":"admin","password":"wrong"}' | head -n 15

# 2. Wait for a refill, then confirm requests are allowed again (expect 401)
sleep 13; curl -i -X POST http://localhost:8080/ecommerce/auth/login \
  -H 'Content-Type: application/json' -d '{"name":"nosuchuser","password":"x"}'
```

If a request returns `401` instead of `429` in step 1, tokens refilled during the loop. Run it again.