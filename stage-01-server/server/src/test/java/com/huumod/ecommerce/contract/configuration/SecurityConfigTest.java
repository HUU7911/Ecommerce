package com.huumod.ecommerce.contract.configuration;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest
@Import({
        SecurityConfig.class,
        SecurityConfigTest.TestController.class
})
class SecurityConfigTest {

    /**
     * Cấu hình gốc riêng cho test.
     * Có class này thì Spring không tìm ServerApplication nữa,
     * nên @EnableFeignClients (Brevo), JPA, ... sẽ không được nạp.
     */
    @Configuration
    static class TestApplication {
    }

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CustomJwtDecode customJwtDecode;

    private Jwt createJwt(String token, String scope) {
        Instant now = Instant.now();
        return Jwt.withTokenValue(token)
                .header("alg", "HS256")
                .subject("user-123")
                .issuedAt(now)
                .expiresAt(now.plusSeconds(3600))
                .claim("scope", scope)
                .build();
    }

    private void mockJwt(String token, String scope) {
        when(customJwtDecode.decode(token)).thenReturn(createJwt(token, scope));
    }

    // ---------- Public endpoints ----------

    @Test
    void postAuthEndpoint_WithoutToken_ShouldAllowAccess() throws Exception {
        mockMvc.perform(post("/auth/test"))
                .andExpect(status().isOk())
                .andExpect(content().string("auth"));
    }

    @Test
    void postCreateUser_WithoutToken_ShouldAllowAccess() throws Exception {
        mockMvc.perform(post("/users/create"))
                .andExpect(status().isOk())
                .andExpect(content().string("create-user"));
    }

    @Test
    void getSearchProduct_WithoutToken_ShouldAllowAccess() throws Exception {
        mockMvc.perform(get("/search/product"))
                .andExpect(status().isOk())
                .andExpect(content().string("search"));
    }

    // ---------- Protected endpoints ----------

    @Test
    void getAuthEndpoint_WithoutToken_ShouldReturnUnauthorized() throws Exception {
        mockMvc.perform(get("/auth/test"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void getProtectedEndpoint_WithoutToken_ShouldReturnUnauthorized() throws Exception {
        mockMvc.perform(get("/__test/protected"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void getProtectedEndpoint_WithValidUserToken_ShouldAllowAccess() throws Exception {
        mockJwt("user-token", "ROLE_USER");

        mockMvc.perform(get("/__test/protected")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer user-token"))
                .andExpect(status().isOk())
                .andExpect(content().string("protected"));
    }

    @Test
    void getProtectedEndpoint_WithInvalidToken_ShouldReturnUnauthorized() throws Exception {
        when(customJwtDecode.decode("bad-token"))
                .thenThrow(new BadJwtException("Invalid token"));

        mockMvc.perform(get("/__test/protected")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer bad-token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void postProtectedEndpoint_WithoutCsrfToken_ShouldAllowAccessWithValidJwt() throws Exception {
        mockJwt("user-token", "ROLE_USER");

        mockMvc.perform(post("/__test/protected")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer user-token"))
                .andExpect(status().isOk())
                .andExpect(content().string("protected"));
    }

    // ---------- Role-based access ----------

    @Test
    void getInventory_WithUserRole_ShouldReturnForbidden() throws Exception {
        mockJwt("user-token", "ROLE_USER");

        mockMvc.perform(get("/inventories/phones/test")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer user-token"))
                .andExpect(status().isForbidden());
    }

    @Test
    void getInventory_WithAdminRole_ShouldAllowAccess() throws Exception {
        mockJwt("admin-token", "ROLE_ADMIN");

        mockMvc.perform(get("/inventories/phones/test")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer admin-token"))
                .andExpect(status().isOk())
                .andExpect(content().string("inventory"));
    }

    @Test
    void getInventory_WithStaffRole_ShouldAllowAccess() throws Exception {
        mockJwt("staff-token", "ROLE_STAFF");

        mockMvc.perform(get("/inventories/phones/test")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer staff-token"))
                .andExpect(status().isOk())
                .andExpect(content().string("inventory"));
    }

    // ---------- CORS ----------

    @Test
    void cors_WithAllowedOrigin_ShouldAllowRequest() throws Exception {
        mockMvc.perform(options("/__test/protected")
                        .header(HttpHeaders.ORIGIN, "http://localhost:5173")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"))
                .andExpect(status().isOk())
                .andExpect(header().string(
                        HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN,
                        "http://localhost:5173"
                ));
    }

    // ---------- Dummy controller ----------

    @RestController
    static class TestController {

        @PostMapping("/auth/test")
        public String auth() {
            return "auth";
        }

        @GetMapping("/auth/test")
        public String authGet() {
            return "auth-get";
        }

        @PostMapping("/users/create")
        public String createUser() {
            return "create-user";
        }

        @GetMapping("/search/product")
        public String search() {
            return "search";
        }

        @GetMapping("/__test/protected")
        public String protectedGet() {
            return "protected";
        }

        @PostMapping("/__test/protected")
        public String protectedPost() {
            return "protected";
        }

        @GetMapping("/inventories/phones/test")
        public String inventory() {
            return "inventory";
        }
    }
}