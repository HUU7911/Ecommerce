package com.huumod.payment.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;

public record VietQrCallbackTokenResponse(
        @JsonProperty("access_token") String accessToken,
        @JsonProperty("token_type") String tokenType,
        @JsonProperty("expires_in") long expiresIn
) {
}
