package com.huumod.ecommerce.service;

import com.huumod.ecommerce.dto.request.AuthenticationRequest;
import com.huumod.ecommerce.dto.request.ExchangeTokenRequest;
import com.huumod.ecommerce.dto.request.IntrospectRequest;
import com.huumod.ecommerce.dto.request.JwtRequest;
import com.huumod.ecommerce.dto.response.AuthenticationResponse;
import com.huumod.ecommerce.dto.response.IntrospectResponse;
import com.huumod.contract.exception.AppException;
import com.huumod.contract.exception.ErrorCode;
import com.huumod.ecommerce.repository.OutboundIdentityClient;
import com.huumod.ecommerce.repository.OutboundUserClient;
import com.huumod.identity.dto.request.UserCreationRequest;
import com.huumod.identity.entity.InvalidateToken;
import com.huumod.identity.entity.User;
import com.huumod.identity.repository.InvalidateTokenRepository;
import com.huumod.identity.repository.UserRepository;
import com.huumod.identity.service.UserService;
import com.nimbusds.jose.*;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jose.crypto.MACVerifier;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.experimental.NonFinal;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.text.ParseException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.Objects;
import java.util.StringJoiner;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class AuthenticationService {

    @NonFinal
    @Value("${jwt.signerKey}")
    String jwtSignerKey;

    @NonFinal
    @Value("${jwt.valid-duration}")
    int jwtValidDuration;

    @NonFinal
    @Value("${jwt.refreshable-duration}")
    int jwtRefreshableDuration;

    @NonFinal
    @Value("${outbound.client-id}")
    String CLIENT_ID;

    @NonFinal
    @Value("${outbound.client-secret}")
    String CLIENT_SECRET;

    @NonFinal
    @Value("${outbound.redirect-url}")
    String REDIRECT_URL;

    @NonFinal
    private static final String GRANT_TYPE = "authorization_code";

    UserRepository userRepository;
    PasswordEncoder passwordEncoder;
    InvalidateTokenRepository invalidateTokenRepository;
    OutboundIdentityClient outboundIdentityClient;
    OutboundUserClient outboundUserClient;
    UserService userService;

    public AuthenticationResponse authenticate(AuthenticationRequest request) throws AppException {
        var user = (request.getName().contains("@")
                ? userRepository.findByEmail(request.getName())
                : userRepository.findByUsername(request.getName()))
                .orElseThrow(() -> new AppException(ErrorCode.UNAUTHENTICATED));

        var authenticated = passwordEncoder.matches(request.getPassword(), user.getPassword());

        if  (!authenticated) {
            throw new AppException(ErrorCode.UNAUTHENTICATED);
        }

        var token = generateToken(user);

        return AuthenticationResponse.builder()
                .token(token)
                .authenticated(true)
                .build();
    }

    public AuthenticationResponse outboundAuthenticate(String code) {
        var response = outboundIdentityClient.token(ExchangeTokenRequest.builder()
                        .code(code)
                        .clientId(CLIENT_ID)
                        .clientSecret(CLIENT_SECRET)
                        .redirectUrl(REDIRECT_URL)
                        .grantType(GRANT_TYPE)
                .build());

        var userInfo = outboundUserClient.getUserInfo("json", response.getAccessToken());

        var user = userRepository.findByEmail(userInfo.getEmail()).orElse(null);

        if (Objects.isNull(user)) {
            userService.createUser(UserCreationRequest.builder()
                            .username(userInfo.getName())
                            .firstName(userInfo.getFamilyName())
                            .lastName(userInfo.getGivenName())
                            .email(userInfo.getEmail())
                    .build());
        }

        assert user != null;
        String token = generateToken(user);

        return AuthenticationResponse.builder()
                .token(token)
                .authenticated(true)
                .build();
    }

    public AuthenticationResponse refreshToken(JwtRequest request) throws ParseException, JOSEException {
        var sigJWT = verifyToken(request.getToken(), true);

        var jti = sigJWT.getJWTClaimsSet().getJWTID();
        var expiryTime = sigJWT.getJWTClaimsSet().getExpirationTime();

        InvalidateToken validate = InvalidateToken.builder()
                .id(jti)
                .expiryTime(expiryTime)
                .build();
        invalidateTokenRepository.save(validate);

        var username = sigJWT.getJWTClaimsSet().getSubject();

        var user = userRepository.findById(username).orElseThrow(
                () -> new AppException(ErrorCode.UNAUTHENTICATED)
        );

        var generatedToken = generateToken(user);

        return AuthenticationResponse.builder()
                .token(generatedToken)
                .authenticated(true)
                .build();
    }

    public void logout(JwtRequest request) {
        try {
            SignedJWT signedJWT = verifyToken(request.getToken(), true);

            String jti = signedJWT.getJWTClaimsSet().getJWTID();
            Date expiryTime = signedJWT.getJWTClaimsSet().getExpirationTime();

            InvalidateToken invalidateToken = InvalidateToken.builder()
                    .id(jti)
                    .expiryTime(expiryTime)
                    .build();

            invalidateTokenRepository.save(invalidateToken);
        } catch (AppException | ParseException e) {
            throw new AppException(ErrorCode.UNAUTHENTICATED);
        } catch (JOSEException e) {
            throw new RuntimeException(e);
        }
    }

    public IntrospectResponse introspect(IntrospectRequest request)
            throws ParseException {
        boolean valid;
        try {
            verifyToken(request.getToken(), true);
            valid = true;
        } catch (JOSEException | AppException e) {
            valid = false;
        }

        return IntrospectResponse.builder()
                .valid(valid)
                .build();
    }

    public String generateToken(User user) {
        JWSHeader jwsHeader = new JWSHeader(JWSAlgorithm.HS256);

        JWTClaimsSet jwtClaimsSet = new JWTClaimsSet.Builder()
                .subject(user.getId())
                .issuer("https://huumod.com")
                .issueTime(new Date())
                .expirationTime(new Date(Instant.now().plus(jwtValidDuration, ChronoUnit.SECONDS)
                        .toEpochMilli())
                )
                .claim("scope", buildScope(user))
                .jwtID(UUID.randomUUID().toString())
                .build();

        Payload payload = new Payload(jwtClaimsSet.toJSONObject());

        JWSObject jwsObject = new JWSObject(jwsHeader, payload);

        try {
            jwsObject.sign(new MACSigner(jwtSignerKey.getBytes()));
            return jwsObject.serialize();
        } catch (JOSEException e) {
            throw new RuntimeException(e);
        }
    }

    private SignedJWT verifyToken(String token, boolean forRefresh)
            throws JOSEException, ParseException {

        if (token == null || token.isBlank()) {
            throw new AppException(ErrorCode.UNAUTHENTICATED);
        }

        SignedJWT signedJWT = SignedJWT.parse(token);

        if (!signedJWT.verify(new MACVerifier(jwtSignerKey.getBytes()))) {
            throw new AppException(ErrorCode.UNAUTHENTICATED);
        }

        var claims = signedJWT.getJWTClaimsSet();
        String jti = claims.getJWTID();
        Date issueTime = claims.getIssueTime();
        Date expiryTime = claims.getExpirationTime();

        if (jti == null || issueTime == null || expiryTime == null) {
            throw new AppException(ErrorCode.UNAUTHENTICATED);
        }

        Instant deadline = forRefresh
                ? issueTime.toInstant().plus(jwtRefreshableDuration, ChronoUnit.SECONDS)
                : expiryTime.toInstant();

        if (!deadline.isAfter(Instant.now()) || invalidateTokenRepository.existsById(jti)) {
            throw new AppException(ErrorCode.UNAUTHENTICATED);
        }

        return signedJWT;
    }

    private String buildScope(User user) {
        StringJoiner stringJoiner = new StringJoiner(", ");

        if (!CollectionUtils.isEmpty(user.getRoles()))
            user.getRoles().forEach(role -> {
                stringJoiner.add("ROLE_" + role.getName());
                if (!CollectionUtils.isEmpty(role.getPermissions()))
                    role.getPermissions().forEach(permission ->
                            stringJoiner.add(permission.getName()));
            });

        return stringJoiner.toString();
    }
}
