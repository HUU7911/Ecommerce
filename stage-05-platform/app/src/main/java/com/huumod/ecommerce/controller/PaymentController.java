package com.huumod.ecommerce.controller;

import com.huumod.contract.ApiResponse;
import com.huumod.payment.dto.response.PaymentResponse;
import com.huumod.payment.service.PaymentService;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/payments")
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class PaymentController {

    PaymentService paymentService;

    @PostMapping("/orders/{orderId}/vietqr")
    public ApiResponse<PaymentResponse> createVietQrPayment(
            @PathVariable String orderId
    ) {
        return ApiResponse.<PaymentResponse>builder()
                .message("VietQR payment created successfully")
                .results(paymentService.createVietQrPayment(orderId))
                .build();
    }

    @GetMapping("/{paymentCode}")
    public ApiResponse<PaymentResponse> getPayment(
            @PathVariable String paymentCode
    ) {
        return ApiResponse.<PaymentResponse>builder()
                .message("Payment retrieved successfully")
                .results(paymentService.getPayment(paymentCode))
                .build();
    }

    @PostMapping("/{paymentCode}/cancel")
    public ApiResponse<PaymentResponse> cancelPayment(
            @PathVariable String paymentCode
    ) {
        return ApiResponse.<PaymentResponse>builder()
                .message("Payment cancelled successfully")
                .results(paymentService.cancelPayment(paymentCode))
                .build();
    }
}
