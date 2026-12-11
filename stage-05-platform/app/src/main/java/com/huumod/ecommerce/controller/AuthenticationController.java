package com.huumod.ecommerce.controller;

import com.huumod.contract.ApiResponse;
import com.huumod.ecommerce.dto.request.AuthenticationRequest;
import com.huumod.ecommerce.dto.request.IntrospectRequest;
import com.huumod.ecommerce.dto.request.JwtRequest;
import com.huumod.ecommerce.dto.response.AuthenticationResponse;
import com.huumod.ecommerce.dto.response.IntrospectResponse;
import com.huumod.ecommerce.service.AuthenticationService;
import com.nimbusds.jose.JOSEException;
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

    @PostMapping("/login")
    ApiResponse<AuthenticationResponse> login(@RequestBody AuthenticationRequest request) {
        return ApiResponse.<AuthenticationResponse>builder()
                .results(authenticationService.authenticate(request))
                .build();
    }

    @PostMapping("/introspect")
    ApiResponse<IntrospectResponse> introspect(@RequestBody IntrospectRequest request)
            throws ParseException {
        return ApiResponse.<IntrospectResponse>builder()
                .results(authenticationService.introspect(request))
                .build();
    }

    @PostMapping("/outbound/identity")
    ApiResponse<AuthenticationResponse> outboundIdentityClient(@RequestParam("code") String code){
        return ApiResponse.<AuthenticationResponse>builder()
                .results(authenticationService.outboundAuthenticate(code))
                .build();
    }

    @PostMapping("/refreshToken")
    ApiResponse<AuthenticationResponse> refreshToken(@RequestBody JwtRequest request)
            throws ParseException, JOSEException {
        return ApiResponse.<AuthenticationResponse>builder()
                .results(authenticationService.refreshToken(request))
                .build();
    }

    @PostMapping("/logout")
    ApiResponse<Void> logout(@RequestBody JwtRequest request) {
        authenticationService.logout(request);
        return ApiResponse.<Void>builder()
                .message("logout successfully")
                .build();
    }
}
