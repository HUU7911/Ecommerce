package com.huumod.payment.provider;

import com.huumod.payment.configuration.VietQrProperties;
import com.huumod.contract.exception.AppException;
import com.huumod.contract.exception.ErrorCode;
import com.huumod.payment.dto.request.VietQrGenerateRequest;
import com.huumod.payment.dto.response.VietQrGenerateResponse;
import com.huumod.payment.dto.response.VietQrTokenResponse;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;

import java.time.Instant;

@Component
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class VietQrClient {

    final RestClient.Builder restClientBuilder;
    final VietQrProperties properties;
    String accessToken;
    Instant tokenExpiresAt;

    public synchronized VietQrGenerateResponse generateQr(VietQrGenerateRequest request) {
        validateConfiguration();
        String token = getAccessToken();
        RestClient client = restClientBuilder.baseUrl(properties.getBaseUrl()).build();
        VietQrGenerateResponse response = client.post()
                .uri("/vqr/api/qr/generate-customer")
                .contentType(MediaType.APPLICATION_JSON)
                .headers(headers -> headers.setBearerAuth(token))
                .body(request)
                .retrieve()
                .body(VietQrGenerateResponse.class);

        if (response == null || !StringUtils.hasText(response.qrCode()))
            throw new IllegalStateException("VietQR did not return a valid QR code");

        return response;
    }

    private String getAccessToken() {
        if (StringUtils.hasText(accessToken)
                && tokenExpiresAt != null
                && Instant.now().isBefore(tokenExpiresAt.minusSeconds(20)))
            return accessToken;

        RestClient client = restClientBuilder.baseUrl(properties.getBaseUrl()).build();
        VietQrTokenResponse response = client.post()
                .uri("/vqr/api/token_generate")
                .contentType(MediaType.APPLICATION_JSON)
                .headers(headers -> headers.setBasicAuth(
                        properties.getApiUsername(),
                        properties.getApiPassword()
                ))
                .retrieve()
                .body(VietQrTokenResponse.class);

        if (response == null || !StringUtils.hasText(response.accessToken()))
            throw new IllegalStateException("Unable to obtain VietQR access token");

        accessToken = response.accessToken();
        tokenExpiresAt = Instant.now().plusSeconds(
                response.expiresIn() > 0 ? response.expiresIn() : 300
        );
        return accessToken;
    }

    private void validateConfiguration() {
        if (!properties.isEnabled())
            throw new AppException(ErrorCode.PAYMENT_PROVIDER_UNAVAILABLE);
        if (!StringUtils.hasText(properties.getBaseUrl())
                || !StringUtils.hasText(properties.getApiUsername())
                || !StringUtils.hasText(properties.getApiPassword())
                || !StringUtils.hasText(properties.getBankCode())
                || !StringUtils.hasText(properties.getBankAccount())
                || !StringUtils.hasText(properties.getAccountName()))
            throw new AppException(ErrorCode.PAYMENT_PROVIDER_UNAVAILABLE);
    }
}
