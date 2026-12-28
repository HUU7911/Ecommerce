package com.huumod.ecommerce.repository;

import com.huumod.ecommerce.dto.request.ExchangeTokenRequest;
import com.huumod.ecommerce.dto.response.ExchangeTokenResponse;
import feign.QueryMap;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.http.MediaType;

@FeignClient(name = "outbound-identity", url = "${outbound.google-url}")
public interface OutboundIdentityClient {
    @PostMapping(value = "/token", produces = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
    ExchangeTokenResponse token(@QueryMap ExchangeTokenRequest request);
}
