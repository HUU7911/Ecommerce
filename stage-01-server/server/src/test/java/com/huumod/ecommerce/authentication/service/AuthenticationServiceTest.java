package com.huumod.ecommerce.authentication.service;

import com.huumod.ecommerce.authentication.dto.request.AuthenticationRequest;
import com.huumod.ecommerce.authentication.dto.request.IntrospectRequest;
import com.huumod.ecommerce.authentication.dto.request.JwtRequest;
import com.huumod.ecommerce.authentication.dto.response.AuthenticationResponse;
import com.huumod.ecommerce.authentication.dto.response.IntrospectResponse;
import com.huumod.ecommerce.contract.exception.AppException;
import com.huumod.ecommerce.contract.exception.ErrorCode;
import com.huumod.ecommerce.identity.entity.InvalidateToken;
import com.huumod.ecommerce.identity.entity.User;
import com.huumod.ecommerce.identity.repository.InvalidateTokenRepository;
import com.huumod.ecommerce.identity.repository.UserRepository;
import com.nimbusds.jose.*;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthenticationServiceTest {

    private static final String SIGNER_KEY =
            "01234567890123456789012345678901";

    private static final int VALID_DURATION = 3600;
    private static final int REFRESHABLE_DURATION = 7200;

    @Mock
    UserRepository userRepository;

    @Mock
    PasswordEncoder passwordEncoder;

    @Mock
    InvalidateTokenRepository invalidateTokenRepository;

    @InjectMocks
    AuthenticationService authenticationService;

    User user;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(
                authenticationService, "jwtSignerKey", SIGNER_KEY
        );
        ReflectionTestUtils.setField(
                authenticationService, "jwtValidDuration", VALID_DURATION
        );
        ReflectionTestUtils.setField(
                authenticationService, "jwtRefreshableDuration",
                REFRESHABLE_DURATION
        );

        user = User.builder()
                .id("user-001")
                .username("huumod")
                .email("huu@example.com")
                .password("encoded-password")
                .build();
    }

    // ==================== AUTHENTICATE ====================

    @Test
    void authenticate_WithUsername_ShouldReturnToken() throws Exception {
        AuthenticationRequest request = AuthenticationRequest.builder()
                .name("huumod")
                .password("password123")
                .build();

        when(userRepository.findByUsername("huumod"))
                .thenReturn(Optional.of(user));
        when(passwordEncoder.matches("password123", "encoded-password"))
                .thenReturn(true);

        AuthenticationResponse response =
                authenticationService.authenticate(request);

        assertThat(response.isAuthenticated()).isTrue();
        assertThat(response.getToken()).isNotBlank();

        SignedJWT jwt = SignedJWT.parse(response.getToken());

        assertThat(jwt.getJWTClaimsSet().getSubject())
                .isEqualTo("user-001");

        verify(userRepository).findByUsername("huumod");
        verify(passwordEncoder).matches("password123", "encoded-password");
    }

    @Test
    void authenticate_WithEmail_ShouldReturnToken() throws Exception {
        AuthenticationRequest request = AuthenticationRequest.builder()
                .name("huu@example.com")
                .password("password123")
                .build();

        when(userRepository.findByEmail("huu@example.com"))
                .thenReturn(Optional.of(user));
        when(passwordEncoder.matches("password123", "encoded-password"))
                .thenReturn(true);

        AuthenticationResponse response =
                authenticationService.authenticate(request);

        assertThat(response.isAuthenticated()).isTrue();
        assertThat(response.getToken()).isNotBlank();

        verify(userRepository).findByEmail("huu@example.com");
        verify(userRepository, never()).findByUsername(any());
    }

    @Test
    void authenticate_WithIncorrectPassword_ShouldThrowException() {
        AuthenticationRequest request = AuthenticationRequest.builder()
                .name("huumod")
                .password("wrong-password")
                .build();

        when(userRepository.findByUsername("huumod"))
                .thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong-password", "encoded-password"))
                .thenReturn(false);

        assertThatThrownBy(() ->
                authenticationService.authenticate(request)
        ).isInstanceOf(AppException.class)
                .hasFieldOrPropertyWithValue(
                        "errorCode", ErrorCode.UNAUTHENTICATED
                );

        verify(passwordEncoder).matches(
                "wrong-password", "encoded-password"
        );
    }

    // ==================== GENERATE TOKEN ====================

    @Test
    void generateToken_ShouldGenerateValidJwt() throws Exception {
        String token = authenticationService.generateToken(user);

        SignedJWT jwt = SignedJWT.parse(token);
        JWTClaimsSet claims = jwt.getJWTClaimsSet();

        assertThat(jwt.verify(
                new com.nimbusds.jose.crypto.MACVerifier(SIGNER_KEY.getBytes())
        )).isTrue();

        assertThat(claims.getSubject()).isEqualTo("user-001");
        assertThat(claims.getIssuer()).isEqualTo("huumod.com");
        assertThat(claims.getJWTID()).isNotBlank();
        assertThat(claims.getStringClaim("scope")).isEmpty();

        assertThat(claims.getExpirationTime())
                .isAfter(claims.getIssueTime());

        assertThat(claims.getExpirationTime().getTime())
                .isCloseTo(
                        Instant.now()
                                .plusSeconds(VALID_DURATION)
                                .toEpochMilli(),
                        within(5000L)
                );
    }

    @Test
    void generateToken_ShouldGenerateDifferentJwtIds() throws Exception {
        String token1 = authenticationService.generateToken(user);
        String token2 = authenticationService.generateToken(user);

        String jti1 = SignedJWT.parse(token1)
                .getJWTClaimsSet().getJWTID();

        String jti2 = SignedJWT.parse(token2)
                .getJWTClaimsSet().getJWTID();

        assertThat(jti1).isNotEqualTo(jti2);
    }

    // ==================== VERIFY TOKEN ====================

    @Test
    void verifyToken_WithValidToken_ShouldReturnSignedJWT() throws Exception {
        String token = authenticationService.generateToken(user);

        SignedJWT result = authenticationService.verifyToken(token, false);

        assertThat(result).isNotNull();
        assertThat(result.getJWTClaimsSet().getSubject())
                .isEqualTo("user-001");

        verify(invalidateTokenRepository)
                .existsById(result.getJWTClaimsSet().getJWTID());
    }

    @Test
    void verifyToken_WithInvalidSignature_ShouldThrowException() throws Exception {
        String token = authenticationService.generateToken(user);

        String[] parts = token.split("\\.");
        parts[2] = (parts[2].charAt(0) == 'A' ? "B" : "A")
                + parts[2].substring(1);

        String invalidToken = String.join(".", parts);

        assertThatThrownBy(() ->
                authenticationService.verifyToken(invalidToken, false)
        ).isInstanceOf(AppException.class)
                .hasFieldOrPropertyWithValue(
                        "errorCode", ErrorCode.UNAUTHENTICATED
                );
    }

    @Test
    void verifyToken_WithExpiredToken_ShouldThrowException() throws Exception {
        String token = createToken(
                Instant.now().minus(3, ChronoUnit.HOURS),
                Instant.now().minus(2, ChronoUnit.HOURS)
        );

        assertThatThrownBy(() ->
                authenticationService.verifyToken(token, false)
        ).isInstanceOf(AppException.class);
    }

    @Test
    void verifyToken_WithInvalidatedToken_ShouldThrowException()
            throws Exception {
        String token = authenticationService.generateToken(user);

        String jti = SignedJWT.parse(token)
                .getJWTClaimsSet().getJWTID();

        when(invalidateTokenRepository.existsById(jti))
                .thenReturn(true);

        assertThatThrownBy(() ->
                authenticationService.verifyToken(token, false)
        ).isInstanceOf(AppException.class)
                .hasFieldOrPropertyWithValue(
                        "errorCode", ErrorCode.UNAUTHENTICATED
                );
    }

    @Test
    void verifyToken_WithRefreshMode_ShouldAcceptExpiredAccessToken()
            throws Exception {
        String token = createToken(
                Instant.now().minus(90, ChronoUnit.MINUTES),
                Instant.now().minus(30, ChronoUnit.MINUTES)
        );

        SignedJWT result = authenticationService.verifyToken(token, true);

        assertThat(result.getJWTClaimsSet().getSubject())
                .isEqualTo("user-001");
    }

    @Test
    void verifyToken_WithExpiredRefreshWindow_ShouldThrowException()
            throws Exception {
        String token = createToken(
                Instant.now().minus(3, ChronoUnit.HOURS),
                Instant.now().minus(2, ChronoUnit.HOURS)
        );

        assertThatThrownBy(() ->
                authenticationService.verifyToken(token, true)
        ).isInstanceOf(AppException.class);
    }

    // ==================== REFRESH TOKEN ====================

    @Test
    void refreshToken_WithValidToken_ShouldReturnNewToken()
            throws Exception {
        String oldToken = authenticationService.generateToken(user);

        when(userRepository.findById("user-001"))
                .thenReturn(Optional.of(user));

        JwtRequest request = JwtRequest.builder()
                .token(oldToken)
                .build();

        AuthenticationResponse response =
                authenticationService.refreshToken(request);

        assertThat(response.isAuthenticated()).isTrue();
        assertThat(response.getToken()).isNotBlank();
        assertThat(response.getToken()).isNotEqualTo(oldToken);

        String oldJti = SignedJWT.parse(oldToken)
                .getJWTClaimsSet().getJWTID();

        String newJti = SignedJWT.parse(response.getToken())
                .getJWTClaimsSet().getJWTID();

        assertThat(newJti).isNotEqualTo(oldJti);

        verify(invalidateTokenRepository).save(
                argThat(token -> token.getId().equals(oldJti))
        );

        verify(userRepository).findById("user-001");
    }

    @Test
    void refreshToken_WithNonexistentUser_ShouldThrowException()
            throws Exception {
        String oldToken = authenticationService.generateToken(user);

        when(userRepository.findById("user-001"))
                .thenReturn(Optional.empty());

        JwtRequest request = JwtRequest.builder()
                .token(oldToken)
                .build();

        assertThatThrownBy(() ->
                authenticationService.refreshToken(request)
        ).isInstanceOf(AppException.class)
                .hasFieldOrPropertyWithValue(
                        "errorCode", ErrorCode.USER_NOT_FOUND
                );
    }

    // ==================== LOGOUT ====================

    @Test
    void logout_WithValidToken_ShouldInvalidateToken() throws Exception {
        String token = authenticationService.generateToken(user);

        authenticationService.logout(
                JwtRequest.builder().token(token).build()
        );

        String jti = SignedJWT.parse(token)
                .getJWTClaimsSet().getJWTID();

        ArgumentCaptor<InvalidateToken> captor =
                ArgumentCaptor.forClass(InvalidateToken.class);

        verify(invalidateTokenRepository).save(captor.capture());

        assertThat(captor.getValue().getId()).isEqualTo(jti);
        assertThat(captor.getValue().getExpiryTime()).isNotNull();
    }

    @Test
    void logout_WithInvalidToken_ShouldThrowUnauthenticated() {
        JwtRequest request = JwtRequest.builder()
                .token("invalid-token")
                .build();

        assertThatThrownBy(() ->
                authenticationService.logout(request)
        ).isInstanceOf(AppException.class)
                .hasFieldOrPropertyWithValue(
                        "errorCode", ErrorCode.UNAUTHENTICATED
                );

        verify(invalidateTokenRepository, never()).save(any());
    }

    // ==================== INTROSPECT ====================

    @Test
    void introspect_WithValidToken_ShouldReturnValidTrue() throws Exception {
        String token = authenticationService.generateToken(user);

        IntrospectRequest request = IntrospectRequest.builder()
                .token(token)
                .build();

        IntrospectResponse response =
                authenticationService.introspect(request);

        assertThat(response.isValid()).isTrue();
    }

    @Test
    void introspect_WithInvalidSignature_ShouldReturnValidFalse()
            throws Exception {
        String token = authenticationService.generateToken(user);

        String[] parts = token.split("\\.");
        parts[2] = (parts[2].charAt(0) == 'A' ? "B" : "A")
                + parts[2].substring(1);

        IntrospectRequest request = IntrospectRequest.builder()
                .token(String.join(".", parts))
                .build();

        IntrospectResponse response =
                authenticationService.introspect(request);

        assertThat(response.isValid()).isFalse();
    }

    @Test
    void introspect_WithInvalidatedToken_ShouldReturnValidFalse()
            throws Exception {
        String token = authenticationService.generateToken(user);

        String jti = SignedJWT.parse(token)
                .getJWTClaimsSet().getJWTID();

        when(invalidateTokenRepository.existsById(jti))
                .thenReturn(true);

        IntrospectRequest request = IntrospectRequest.builder()
                .token(token)
                .build();

        IntrospectResponse response =
                authenticationService.introspect(request);

        assertThat(response.isValid()).isFalse();
    }

    // ==================== HELPER ====================

    private String createToken(Instant issuedAt, Instant expiresAt)
            throws JOSEException {
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .subject("user-001")
                .issuer("huumod.com")
                .issueTime(Date.from(issuedAt))
                .expirationTime(Date.from(expiresAt))
                .jwtID("test-jti-" + issuedAt.toEpochMilli())
                .build();

        JWSObject jwsObject = new JWSObject(
                new JWSHeader(JWSAlgorithm.HS256),
                new Payload(claims.toJSONObject())
        );

        jwsObject.sign(new MACSigner(SIGNER_KEY.getBytes()));

        return jwsObject.serialize();
    }
}
