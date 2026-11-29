package com.huumod.ecommerce.authentication.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.huumod.ecommerce.authentication.dto.request.AuthenticationRequest;
import com.huumod.ecommerce.authentication.dto.request.IntrospectRequest;
import com.huumod.ecommerce.authentication.dto.request.JwtRequest;
import com.huumod.ecommerce.authentication.dto.response.AuthenticationResponse;
import com.huumod.ecommerce.authentication.dto.response.IntrospectResponse;
import com.huumod.ecommerce.authentication.service.AuthenticationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class AuthenticationControllerTest {

    @Mock
    AuthenticationService authenticationService;

    @InjectMocks
    AuthenticationController authenticationController;

    MockMvc mockMvc;

    ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        mockMvc = MockMvcBuilders
                .standaloneSetup(authenticationController)
                .build();
    }

    // ==================== LOGIN ====================

    @Test
    void login_WithValidRequest_ShouldReturnAuthenticationResponse()
            throws Exception {
        AuthenticationRequest request = AuthenticationRequest.builder()
                .name("huumod")
                .password("password123")
                .build();

        AuthenticationResponse response = AuthenticationResponse.builder()
                .token("access-token")
                .authenticated(true)
                .build();

        when(authenticationService.authenticate(any(AuthenticationRequest.class)))
                .thenReturn(response);

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.results.token").value("access-token"))
                .andExpect(jsonPath("$.results.authenticated").value(true));

        ArgumentCaptor<AuthenticationRequest> captor =
                ArgumentCaptor.forClass(AuthenticationRequest.class);

        verify(authenticationService).authenticate(captor.capture());

        assertThat(captor.getValue().getName()).isEqualTo("huumod");
        assertThat(captor.getValue().getPassword()).isEqualTo("password123");
    }

    @Test
    void login_WithEmail_ShouldPassEmailToService() throws Exception {
        AuthenticationRequest request = AuthenticationRequest.builder()
                .name("huu@example.com")
                .password("password123")
                .build();

        when(authenticationService.authenticate(any()))
                .thenReturn(AuthenticationResponse.builder()
                        .token("access-token")
                        .authenticated(true)
                        .build());

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.results.token").value("access-token"));

        verify(authenticationService).authenticate(
                argThat(r -> r.getName().equals("huu@example.com"))
        );
    }

    @Test
    void login_WithInvalidJson_ShouldReturnBadRequest() throws Exception {
        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{invalid-json}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(authenticationService);
    }

    // ==================== INTROSPECT ====================

    @Test
    void introspect_WithValidRequest_ShouldReturnValidTrue()
            throws Exception {
        IntrospectRequest request = IntrospectRequest.builder()
                .token("access-token")
                .build();

        IntrospectResponse response = IntrospectResponse.builder()
                .valid(true)
                .build();

        when(authenticationService.introspect(any(IntrospectRequest.class)))
                .thenReturn(response);

        mockMvc.perform(post("/auth/introspect")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.results.valid").value(true));

        verify(authenticationService).introspect(
                argThat(r -> r.getToken().equals("access-token"))
        );
    }

    @Test
    void introspect_WithInvalidToken_ShouldReturnValidFalse()
            throws Exception {
        IntrospectRequest request = IntrospectRequest.builder()
                .token("invalid-token")
                .build();

        when(authenticationService.introspect(any(IntrospectRequest.class)))
                .thenReturn(IntrospectResponse.builder()
                        .valid(false)
                        .build());

        mockMvc.perform(post("/auth/introspect")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.results.valid").value(false));

        verify(authenticationService).introspect(any(IntrospectRequest.class));
    }

    // ==================== REFRESH TOKEN ====================

    @Test
    void refreshToken_WithValidRequest_ShouldReturnNewToken()
            throws Exception {
        JwtRequest request = JwtRequest.builder()
                .token("old-access-token")
                .build();

        AuthenticationResponse response = AuthenticationResponse.builder()
                .token("new-access-token")
                .authenticated(true)
                .build();

        when(authenticationService.refreshToken(any(JwtRequest.class)))
                .thenReturn(response);

        mockMvc.perform(post("/auth/refreshToken")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.results.token").value("new-access-token"))
                .andExpect(jsonPath("$.results.authenticated").value(true));

        verify(authenticationService).refreshToken(
                argThat(r -> r.getToken().equals("old-access-token"))
        );
    }

    // ==================== LOGOUT ====================

    @Test
    void logout_WithValidRequest_ShouldReturnSuccessMessage()
            throws Exception {
        JwtRequest request = JwtRequest.builder()
                .token("access-token")
                .build();

        doNothing().when(authenticationService).logout(any(JwtRequest.class));

        mockMvc.perform(post("/auth/logout")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message")
                        .value("logout successfully"));

        verify(authenticationService).logout(
                argThat(r -> r.getToken().equals("access-token"))
        );
    }

    @Test
    void logout_WithInvalidJson_ShouldReturnBadRequest()
            throws Exception {
        mockMvc.perform(post("/auth/logout")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{invalid-json}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(authenticationService);
    }
}
