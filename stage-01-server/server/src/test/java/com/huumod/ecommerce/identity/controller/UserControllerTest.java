package com.huumod.ecommerce.identity.controller;

import com.huumod.ecommerce.contract.PageResponse;
import com.huumod.ecommerce.contract.configuration.CustomJwtDecode;
import com.huumod.ecommerce.contract.configuration.SecurityConfig;
import com.huumod.ecommerce.identity.dto.request.UserCreationRequest;
import com.huumod.ecommerce.identity.dto.request.UserUpdateRequest;
import com.huumod.ecommerce.identity.dto.response.UserResponse;
import com.huumod.ecommerce.identity.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest
@Import({
        SecurityConfig.class,
        UserController.class
})
class UserControllerTest {

    /** Cấu hình gốc riêng cho slice test, tránh nạp ServerApplication (@EnableFeignClients...). */
    @Configuration
    static class TestApplication {
    }

    // Chỉnh các body này cho khớp validation thật của DTO
    private static final String VALID_CREATE_BODY = """
            {
              "username": "huumod",
              "password": "12345678",
              "email": "a@huumod.com",
              "firstName": "Huu",
              "lastName": "Mod",
              "birthDate": "2000-01-01"
            }
            """;

    private static final String VALID_UPDATE_BODY = """
            {
              "firstName": "Huu",
              "lastName": "Mod"
            }
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private CustomJwtDecode customJwtDecode;

    // ---------- POST /users/create (public) ----------

    @Test
    void createUser_WithoutToken_WithValidBody_ShouldReturnOk() throws Exception {
        when(userService.createUser(any(UserCreationRequest.class)))
                .thenReturn(UserResponse.builder().build());

        mockMvc.perform(post("/users/create")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_CREATE_BODY))
                .andExpect(status().isOk());

        verify(userService).createUser(any(UserCreationRequest.class));
    }

    @Test
    void createUser_WithEmptyBody_ShouldReturnBadRequest() throws Exception {
        mockMvc.perform(post("/users/create")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(userService);
    }

    @Test
    void createUser_WithMalformedJson_ShouldReturnBadRequest() throws Exception {
        mockMvc.perform(post("/users/create")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{invalid"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(userService);
    }

    @Test
    void createUser_WithoutBody_ShouldReturnBadRequest() throws Exception {
        mockMvc.perform(post("/users/create")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(userService);
    }

    // ---------- GET /users ----------

    @Test
    @WithMockUser(roles = "ADMIN")
    void getAllUsers_WithPagingParams_ShouldPassParamsToService() throws Exception {
        when(userService.getAllUsers(2, 5))
                .thenReturn(PageResponse.<UserResponse>builder().build());

        mockMvc.perform(get("/users")
                        .param("page", "2")
                        .param("size", "5"))
                .andExpect(status().isOk());

        verify(userService).getAllUsers(2, 5);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void getAllUsers_WithNonNumericPage_ShouldReturnBadRequest() throws Exception {
        mockMvc.perform(get("/users").param("page", "abc"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(userService);
    }

    @Test
    void getAllUsers_WithoutAuthentication_ShouldReturnUnauthorized() throws Exception {
        mockMvc.perform(get("/users"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(userService);
    }

    // ---------- GET /users/my-profile ----------

    @Test
    @WithMockUser
    void getMyProfile_WhenAuthenticated_ShouldReturnOk() throws Exception {
        when(userService.getMyInfor()).thenReturn(UserResponse.builder().build());

        mockMvc.perform(get("/users/my-profile"))
                .andExpect(status().isOk());

        verify(userService).getMyInfor();
    }

    @Test
    void getMyProfile_WithoutAuthentication_ShouldReturnUnauthorized() throws Exception {
        mockMvc.perform(get("/users/my-profile"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(userService);
    }

    // ---------- PUT /users/update ----------

    @Test
    @WithMockUser
    void updateUser_WithValidBody_ShouldReturnOk() throws Exception {
        when(userService.updateUser(any(UserUpdateRequest.class)))
                .thenReturn(UserResponse.builder().build());

        mockMvc.perform(put("/users/update")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_UPDATE_BODY))
                .andExpect(status().isOk());

        verify(userService).updateUser(any(UserUpdateRequest.class));
    }

    @Test
    @WithMockUser
    void updateUser_WithMalformedJson_ShouldReturnBadRequest() throws Exception {
        mockMvc.perform(put("/users/update")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{invalid"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(userService);
    }

    @Test
    void updateUser_WithoutAuthentication_ShouldReturnUnauthorized() throws Exception {
        mockMvc.perform(put("/users/update")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_UPDATE_BODY))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(userService);
    }

    // ---------- DELETE /users/delete/{id} ----------

    @Test
    @WithMockUser(roles = "ADMIN")
    void deleteUser_WhenAuthenticated_ShouldCallServiceAndReturnMessage() throws Exception {
        mockMvc.perform(delete("/users/delete/{id}", "user-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("User has been deleted"));

        verify(userService).deleteUserById("user-1");
    }

    @Test
    void deleteUser_WithoutAuthentication_ShouldReturnUnauthorized() throws Exception {
        mockMvc.perform(delete("/users/delete/{id}", "user-1"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(userService);
    }
}