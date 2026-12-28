package com.huumod.ecommerce.configuration;

import java.util.Set;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.oauth2.server.resource.web.BearerTokenResolver;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.stereotype.Component;

@Component
public class CookieBearerTokenResolver implements BearerTokenResolver {

    private static final Set<String> SKIP_PATHS = Set.of(
            "/auth/login",
            "/auth/refresh",
            "/auth/logout",
            "/auth/introspect",
            "/auth/csrf",
            "/auth/outbound/identity",
            "/users/create"
    );

    @Override
    public String resolve(HttpServletRequest request) {
        if (SKIP_PATHS.contains(request.getServletPath())) return null;

        String header = request.getHeader("Authorization");

        if (header != null) {
            if (header.startsWith("Bearer ")) {
                return header.substring(7);
            }
            throw new OAuth2AuthenticationException(
                    new OAuth2Error("invalid_token")
            );
        }

        Cookie[] cookies = request.getCookies();

        if (cookies == null) return null;

        for (Cookie cookie : cookies) {
            if ("ACCESS_TOKEN".equals(cookie.getName())) {
                return cookie.getValue();
            }
        }

        return null;
    }
}