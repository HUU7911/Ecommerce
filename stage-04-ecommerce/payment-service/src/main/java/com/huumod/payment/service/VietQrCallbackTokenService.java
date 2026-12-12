package com.huumod.payment.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.huumod.payment.configuration.VietQrProperties;
import com.huumod.payment.dto.response.VietQrCallbackTokenResponse;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.experimental.NonFinal;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class VietQrCallbackTokenService {

    @NonFinal
    static final long TOKEN_TTL_SECONDS = 300;

    @NonFinal
    static final String JWT_HEADER = Base64.getUrlEncoder().withoutPadding()
            .encodeToString("{\"alg\":\"HS256\",\"typ\":\"JWT\"}"
                    .getBytes(StandardCharsets.UTF_8));

    VietQrProperties properties;
    ObjectMapper objectMapper;

    public VietQrCallbackTokenResponse issue(String authorization) {
        verifyBasicCredentials(authorization);
        if (!StringUtils.hasText(properties.getCallbackSecret())
                || properties.getCallbackSecret().getBytes(StandardCharsets.UTF_8).length < 32)
            throw new IllegalStateException("VietQR callback signing secret must contain at least 32 bytes");

        long now = Instant.now().getEpochSecond();
        try {
            String payload = Base64.getUrlEncoder().withoutPadding().encodeToString(
                    objectMapper.writeValueAsBytes(Map.of(
                            "sub", "vietqr-callback",
                            "iat", now,
                            "exp", now + TOKEN_TTL_SECONDS
                    ))
            );
            String unsignedToken = JWT_HEADER + "." + payload;
            String signature = sign(unsignedToken);
            return new VietQrCallbackTokenResponse(
                    unsignedToken + "." + signature,
                    "Bearer",
                    TOKEN_TTL_SECONDS
            );
        } catch (Exception exception) {
            throw new IllegalStateException("Unable to issue VietQR callback token", exception);
        }
    }

    public void verifyBearer(String authorization) {
        if (!StringUtils.hasText(authorization) || !authorization.startsWith("Bearer "))
            throw new SecurityException("Missing VietQR bearer token");

        if (!StringUtils.hasText(properties.getCallbackSecret())
                || properties.getCallbackSecret().getBytes(StandardCharsets.UTF_8).length < 32)
            throw new SecurityException("VietQR callback signing secret is not configured");

        String token = authorization.substring(7).trim();
        String[] parts = token.split("\\.");
        if (parts.length != 3 || !JWT_HEADER.equals(parts[0]))
            throw new SecurityException("Invalid VietQR bearer token");

        String unsignedToken = parts[0] + "." + parts[1];
        String expectedSignature = sign(unsignedToken);
        if (!MessageDigest.isEqual(
                expectedSignature.getBytes(StandardCharsets.UTF_8),
                parts[2].getBytes(StandardCharsets.UTF_8)
        )) throw new SecurityException("Invalid VietQR bearer token");

        try {
            JsonNode payload = objectMapper.readTree(
                    Base64.getUrlDecoder().decode(parts[1])
            );
            if (!"vietqr-callback".equals(payload.path("sub").asText())
                    || payload.path("exp").asLong(0) <= Instant.now().getEpochSecond())
                throw new SecurityException("Expired VietQR bearer token");
        } catch (SecurityException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new SecurityException("Invalid VietQR bearer token");
        }
    }

    private String sign(String value) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(
                    properties.getCallbackSecret().getBytes(StandardCharsets.UTF_8),
                    "HmacSHA256"
            ));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(
                    mac.doFinal(value.getBytes(StandardCharsets.UTF_8))
            );
        } catch (Exception exception) {
            throw new IllegalStateException("Unable to sign VietQR callback token", exception);
        }
    }

    private void verifyBasicCredentials(String authorization) {
        if (!StringUtils.hasText(properties.getCallbackUsername())
                || !StringUtils.hasText(properties.getCallbackPassword()))
            throw new IllegalStateException("VietQR callback credentials are not configured");

        if (!StringUtils.hasText(authorization) || !authorization.startsWith("Basic "))
            throw new SecurityException("Missing VietQR Basic authentication");

        String decoded;
        try {
            decoded = new String(
                    Base64.getDecoder().decode(authorization.substring(6).trim()),
                    StandardCharsets.UTF_8
            );
        } catch (IllegalArgumentException exception) {
            throw new SecurityException("Invalid VietQR Basic authentication");
        }

        String expected = properties.getCallbackUsername() + ":" + properties.getCallbackPassword();
        if (!MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                decoded.getBytes(StandardCharsets.UTF_8)
        )) throw new SecurityException("Invalid VietQR callback credentials");
    }
}
