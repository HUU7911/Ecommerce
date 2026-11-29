package com.huumod.ecommerce.contract.configuration;

import com.huumod.ecommerce.authentication.dto.request.IntrospectRequest;
import com.huumod.ecommerce.authentication.service.AuthenticationService;
import lombok.RequiredArgsConstructor;
import lombok.experimental.NonFinal;
import org.jspecify.annotations.NullMarked;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Component;

import javax.crypto.spec.SecretKeySpec;
import java.text.ParseException;
import java.util.Objects;

@Component
@RequiredArgsConstructor(onConstructor = @__(@Autowired))
public class CustomJwtDecode implements JwtDecoder {

    @NonFinal
    @Value("${jwt.signerKey}")
    String jwtSignerKey;

    private NimbusJwtDecoder nimbusJwtDecoder;
    private final AuthenticationService authenticationService;

    @NullMarked
    @Override
    public Jwt decode(String token) throws JwtException {
        boolean valid;
        try {
            valid = authenticationService
                    .introspect(IntrospectRequest.builder().token(token).build())
                    .isValid();
        } catch (ParseException e) {
            throw new BadJwtException("Malformed token", e);
        } catch (Exception e) {
            throw new JwtException(e.getMessage(), e);
        }

        if (!valid) {
            throw new BadJwtException("Invalid token");
        }

        if (Objects.isNull(nimbusJwtDecoder)) {
            SecretKeySpec secretKeySpec = new SecretKeySpec(jwtSignerKey.getBytes(), "HmacSHA256");
            nimbusJwtDecoder = NimbusJwtDecoder
                    .withSecretKey(secretKeySpec)
                    .macAlgorithm(MacAlgorithm.HS256)
                    .build();
        }

        return nimbusJwtDecoder.decode(token);
    }
}
