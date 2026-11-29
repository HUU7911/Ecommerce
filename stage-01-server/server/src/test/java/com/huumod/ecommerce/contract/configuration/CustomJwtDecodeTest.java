package com.huumod.ecommerce.contract.configuration;

import com.huumod.ecommerce.authentication.dto.request.IntrospectRequest;
import com.huumod.ecommerce.authentication.dto.response.IntrospectResponse;
import com.huumod.ecommerce.authentication.service.AuthenticationService;
import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.test.util.ReflectionTestUtils;

import java.text.ParseException;
import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CustomJwtDecodeTest {

    private static final String SECRET_KEY = "01234567890123456789012345678901";
    private static final String INVALID_SECRET_KEY = "abcdefghijklmnopqrstuvwxyz123456";

    @Mock
    private AuthenticationService authenticationService;

    @InjectMocks
    private CustomJwtDecode customJwtDecode;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(customJwtDecode, "jwtSignerKey", SECRET_KEY);
    }

    @Test
    void decode_WithValidToken_ShouldReturnJwt() throws Exception {
        String token = generateToken(SECRET_KEY);

        when(authenticationService.introspect(any(IntrospectRequest.class)))
                .thenReturn(IntrospectResponse.builder().valid(true).build());

        Jwt result = customJwtDecode.decode(token);

        assertThat(result).isNotNull();
        assertThat(result.getSubject()).isEqualTo("user-123");
        assertThat(result.getIssuer().toString()).isEqualTo("https://huumod.com");
        verify(authenticationService).introspect(any(IntrospectRequest.class));
    }

    @Test
    void decode_WithInvalidToken_ShouldThrowJwtException() throws ParseException {
        String token = "invalid-token";

        when(authenticationService.introspect(any(IntrospectRequest.class)))
                .thenReturn(IntrospectResponse.builder().valid(false).build());

        assertThrows(JwtException.class, () -> customJwtDecode.decode(token));

        verify(authenticationService).introspect(any(IntrospectRequest.class));
    }

    @Test
    void decode_WhenIntrospectThrowsException_ShouldThrowJwtException() throws ParseException {
        String token = "some-token";

        when(authenticationService.introspect(any(IntrospectRequest.class)))
                .thenThrow(new IllegalStateException("Introspect failed"));

        JwtException exception = assertThrows(
                JwtException.class,
                () -> customJwtDecode.decode(token)
        );

        assertThat(exception.getMessage()).contains("Introspect failed");
        verify(authenticationService).introspect(any(IntrospectRequest.class));
    }

    @Test
    void decode_WithInvalidSignature_ShouldThrowJwtException() throws Exception {
        String token = generateToken(INVALID_SECRET_KEY);

        when(authenticationService.introspect(any(IntrospectRequest.class)))
                .thenReturn(IntrospectResponse.builder().valid(true).build());

        assertThrows(JwtException.class, () -> customJwtDecode.decode(token));

        verify(authenticationService).introspect(any(IntrospectRequest.class));
    }

    @Test
    void decode_WithMalformedToken_ShouldThrowJwtException() throws ParseException {
        String token = "not.a.valid.jwt";

        when(authenticationService.introspect(any(IntrospectRequest.class)))
                .thenReturn(IntrospectResponse.builder().valid(true).build());

        assertThrows(JwtException.class, () -> customJwtDecode.decode(token));

        verify(authenticationService).introspect(any(IntrospectRequest.class));
    }

    private String generateToken(String secretKey) throws JOSEException {
        Date now = new Date();
        Date expiration = new Date(now.getTime() + 60 * 60 * 1000);

        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .subject("user-123")
                .issuer("https://huumod.com")
                .issueTime(now)
                .expirationTime(expiration)
                .claim("scope", "ROLE_USER")
                .jwtID("test-jti")
                .build();

        SignedJWT signedJWT = new SignedJWT(
                new JWSHeader(JWSAlgorithm.HS256),
                claims
        );

        signedJWT.sign(new MACSigner(secretKey));

        return signedJWT.serialize();
    }
}
