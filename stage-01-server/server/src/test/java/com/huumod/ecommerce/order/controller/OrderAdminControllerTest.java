package com.huumod.ecommerce.order.controller;

import com.huumod.ecommerce.contract.PageResponse;
import com.huumod.ecommerce.contract.configuration.CustomJwtDecode;
import com.huumod.ecommerce.contract.configuration.SecurityConfig;
import com.huumod.ecommerce.contract.constant.OrderStatus;
import com.huumod.ecommerce.order.dto.request.UpdateOrderStatusRequest;
import com.huumod.ecommerce.order.dto.response.OrderResponse;
import com.huumod.ecommerce.order.dto.response.OrderSummaryResponse;
import com.huumod.ecommerce.order.service.OrderAdminService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest
@Import({
        SecurityConfig.class,
        OrderAdminController.class
})
class OrderAdminControllerTest {

    /**
     * Cấu hình gốc riêng cho slice test (tránh nạp ServerApplication).
     * @EnableMethodSecurity cần thiết để @PreAuthorize trên controller có hiệu lực;
     * nếu SecurityConfig đã bật rồi thì dòng này vô hại.
     */
    @Configuration
    @EnableMethodSecurity
    static class TestApplication {
    }

    private static final String BASE_URL = "/orders/admin";
    private static final String ORDER_ID = "order-123";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private OrderAdminService orderAdminService;

    // Bean mà SecurityConfig cần
    @MockitoBean
    private CustomJwtDecode customJwtDecode;

    private static String statusBody() {
        return """
                {"status": "%s"}
                """.formatted(OrderStatus.values()[0].name());
    }

    // ---------- GET /orders/admin ----------

    @Test
    @WithMockUser(roles = "ADMIN")
    void getAllOrders_AsAdmin_ShouldReturnOkWithDefaultPaging() throws Exception {
        when(orderAdminService.getAllOrders(1, 10, null))
                .thenReturn(PageResponse.<OrderSummaryResponse>builder().build());

        mockMvc.perform(get(BASE_URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Orders retrieved successfully"));

        verify(orderAdminService).getAllOrders(1, 10, null);
    }

    @Test
    @WithMockUser(roles = "STAFF")
    void getAllOrders_AsStaff_ShouldReturnOk() throws Exception {
        when(orderAdminService.getAllOrders(1, 10, null))
                .thenReturn(PageResponse.<OrderSummaryResponse>builder().build());

        mockMvc.perform(get(BASE_URL))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void getAllOrders_WithPagingAndStatus_ShouldPassParamsToService() throws Exception {
        OrderStatus orderStatus = OrderStatus.values()[0];
        when(orderAdminService.getAllOrders(2, 5, orderStatus))
                .thenReturn(PageResponse.<OrderSummaryResponse>builder().build());

        mockMvc.perform(get(BASE_URL)
                        .param("page", "2")
                        .param("size", "5")
                        .param("status", orderStatus.name()))
                .andExpect(status().isOk());

        verify(orderAdminService).getAllOrders(2, 5, orderStatus);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void getAllOrders_WithInvalidStatus_ShouldReturnBadRequest() throws Exception {
        mockMvc.perform(get(BASE_URL).param("status", "NOT_A_STATUS"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(orderAdminService);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void getAllOrders_WithNonNumericPage_ShouldReturnBadRequest() throws Exception {
        mockMvc.perform(get(BASE_URL).param("page", "abc"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(orderAdminService);
    }

    @Test
    @WithMockUser(roles = "USER")
    void getAllOrders_AsUser_ShouldReturnForbidden() throws Exception {
        mockMvc.perform(get(BASE_URL))
                .andExpect(status().isForbidden());

        verifyNoInteractions(orderAdminService);
    }

    @Test
    void getAllOrders_WithoutAuthentication_ShouldReturnUnauthorized() throws Exception {
        mockMvc.perform(get(BASE_URL))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(orderAdminService);
    }

    // ---------- GET /orders/admin/{orderId} ----------

    @Test
    @WithMockUser(roles = "ADMIN")
    void getOrder_AsAdmin_ShouldReturnOk() throws Exception {
        when(orderAdminService.getOrder(ORDER_ID))
                .thenReturn(OrderResponse.builder().build());

        mockMvc.perform(get(BASE_URL + "/{orderId}", ORDER_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Order retrieved successfully"));

        verify(orderAdminService).getOrder(ORDER_ID);
    }

    @Test
    @WithMockUser(roles = "STAFF")
    void getOrder_AsStaff_ShouldReturnOk() throws Exception {
        when(orderAdminService.getOrder(ORDER_ID))
                .thenReturn(OrderResponse.builder().build());

        mockMvc.perform(get(BASE_URL + "/{orderId}", ORDER_ID))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "USER")
    void getOrder_AsUser_ShouldReturnForbidden() throws Exception {
        mockMvc.perform(get(BASE_URL + "/{orderId}", ORDER_ID))
                .andExpect(status().isForbidden());

        verifyNoInteractions(orderAdminService);
    }

    @Test
    void getOrder_WithoutAuthentication_ShouldReturnUnauthorized() throws Exception {
        mockMvc.perform(get(BASE_URL + "/{orderId}", ORDER_ID))
                .andExpect(status().isUnauthorized());
    }

    // ---------- PATCH /orders/admin/{orderId}/status ----------

    @Test
    @WithMockUser(roles = "ADMIN")
    void updateStatus_AsAdmin_WithValidBody_ShouldReturnOk() throws Exception {
        when(orderAdminService.updateStatus(eq(ORDER_ID), any(UpdateOrderStatusRequest.class)))
                .thenReturn(OrderResponse.builder().build());

        mockMvc.perform(patch(BASE_URL + "/{orderId}/status", ORDER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(statusBody()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Order status updated successfully"));

        verify(orderAdminService).updateStatus(eq(ORDER_ID), any(UpdateOrderStatusRequest.class));
    }

    @Test
    @WithMockUser(roles = "STAFF")
    void updateStatus_AsStaff_ShouldReturnOk() throws Exception {
        when(orderAdminService.updateStatus(eq(ORDER_ID), any(UpdateOrderStatusRequest.class)))
                .thenReturn(OrderResponse.builder().build());

        mockMvc.perform(patch(BASE_URL + "/{orderId}/status", ORDER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(statusBody()))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void updateStatus_WithEmptyBody_ShouldReturnBadRequest() throws Exception {
        mockMvc.perform(patch(BASE_URL + "/{orderId}/status", ORDER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());

        verify(orderAdminService, never()).updateStatus(any(), any());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void updateStatus_WithMalformedJson_ShouldReturnBadRequest() throws Exception {
        mockMvc.perform(patch(BASE_URL + "/{orderId}/status", ORDER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{invalid"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(orderAdminService);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void updateStatus_WithInvalidStatusValue_ShouldReturnBadRequest() throws Exception {
        mockMvc.perform(patch(BASE_URL + "/{orderId}/status", ORDER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\": \"NOT_A_STATUS\"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(orderAdminService);
    }

    @Test
    @WithMockUser(roles = "USER")
    void updateStatus_AsUser_ShouldReturnForbidden() throws Exception {
        mockMvc.perform(patch(BASE_URL + "/{orderId}/status", ORDER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(statusBody()))
                .andExpect(status().isForbidden());

        verifyNoInteractions(orderAdminService);
    }

    @Test
    void updateStatus_WithoutAuthentication_ShouldReturnUnauthorized() throws Exception {
        mockMvc.perform(patch(BASE_URL + "/{orderId}/status", ORDER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(statusBody()))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(orderAdminService);
    }
}