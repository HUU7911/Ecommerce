package com.huumod.ecommerce.controller;

import com.huumod.contract.ApiResponse;
import com.huumod.ecommerce.configuration.CookieConfig;
import com.huumod.ecommerce.dto.request.AuthenticationRequest;
import com.huumod.ecommerce.dto.request.IntrospectRequest;
import com.huumod.ecommerce.dto.request.JwtRequest;
import com.huumod.ecommerce.dto.response.AuthenticationResponse;
import com.huumod.ecommerce.dto.response.IntrospectResponse;
import com.huumod.ecommerce.service.AuthenticationService;
import lombok.experimental.NonFinal;
import org.springframework.beans.factory.annotation.Value;
import com.nimbusds.jose.JOSEException;
import jakarta.servlet.http.HttpServletResponse;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.web.bind.annotation.*;

import java.text.ParseException;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class AuthenticationController {

    AuthenticationService authenticationService;
    CookieConfig cookieConfig;

    @NonFinal
    @Value("${jwt.refreshable-duration}")
    long refreshableDuration;

    @PostMapping("/login")
    ApiResponse<AuthenticationResponse> authenticate(
            @RequestBody AuthenticationRequest request,
            HttpServletResponse response
    ) {
        var result = authenticationService.authenticate(request);
        response.addHeader("Set-Cookie",
                cookieConfig.createAccessTokenCookie(result.getToken(), refreshableDuration).toString());
        return ApiResponse.<AuthenticationResponse>builder()
                .results(AuthenticationResponse.builder()
                        .authenticated(true)
                        .build())
                .build();
    }

    @PostMapping("/introspect")
    ApiResponse<IntrospectResponse> introspect(@RequestBody IntrospectRequest request)
            throws ParseException {
        return ApiResponse.<IntrospectResponse>builder()
                .results(authenticationService.introspect(request))
                .build();
    }

    @PostMapping("/logout")
    ApiResponse<Void> logout(
            @CookieValue(name = "ACCESS_TOKEN", required = false) String token,
            HttpServletResponse response
    ) {
        if (token != null && !token.isBlank()) {
            authenticationService.logout(JwtRequest.builder().token(token).build());
        }
        response.addHeader("Set-Cookie", cookieConfig.clearAccessTokenCookie().toString());
        return ApiResponse.<Void>builder()
                .message("Successfully logged out")
                .build();
    }

    @PostMapping("/refresh")
    ApiResponse<AuthenticationResponse> refreshToken(
            @CookieValue(name = "ACCESS_TOKEN", required = false) String token,
            HttpServletResponse response
    ) throws ParseException, JOSEException {
        var result = authenticationService.refreshToken(
                JwtRequest.builder()
                        .token(token)
                        .build()
        );
        response.addHeader("Set-Cookie", cookieConfig.createAccessTokenCookie(result.getToken(), refreshableDuration).toString());
        return ApiResponse.<AuthenticationResponse>builder()
                .results(AuthenticationResponse.builder()
                        .authenticated(true)
                        .build())
                .build();
    }

    @PostMapping("/outbound/identity")
    ApiResponse<AuthenticationResponse> outboundIdentity(
            @RequestParam("code") String code,
            HttpServletResponse response
    ) {
        var result = authenticationService.outboundAuthenticate(code);
        response.addHeader("Set-Cookie",
                cookieConfig.createAccessTokenCookie(result.getToken(), refreshableDuration).toString());
        return ApiResponse.<AuthenticationResponse>builder()
                .results(AuthenticationResponse.builder()
                        .authenticated(true)
                        .build())
                .build();
    }
}