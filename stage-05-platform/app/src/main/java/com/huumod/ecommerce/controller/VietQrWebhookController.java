package com.huumod.ecommerce.controller;

import com.huumod.payment.dto.response.VietQrCallbackResponse;
import com.huumod.payment.dto.response.VietQrCallbackTokenResponse;
import com.huumod.payment.dto.response.VietQrTransactionWebhook;
import com.huumod.payment.service.VietQrCallbackTokenService;
import com.huumod.payment.service.VietQrWebhookService;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/webhooks/vietqr")
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class VietQrWebhookController {

    VietQrCallbackTokenService callbackTokenService;
    VietQrWebhookService webhookService;

    @PostMapping("/api/token_generate")
    public ResponseEntity<?> issueCallbackToken(
            @RequestHeader(value = "Authorization", required = false) String authorization
    ) {
        try {
            VietQrCallbackTokenResponse token = callbackTokenService.issue(authorization);
            return ResponseEntity.ok(token);
        } catch (SecurityException exception) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(
                    new VietQrCallbackResponse(true, "INVALID_CREDENTIALS",
                            "Invalid callback credentials", null)
            );
        } catch (IllegalStateException exception) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(
                    new VietQrCallbackResponse(true, "CALLBACK_NOT_CONFIGURED",
                            "VietQR callback is not configured", null)
            );
        }
    }

    @PostMapping("/bank/api/transaction-sync")
    public ResponseEntity<VietQrCallbackResponse> receiveTransaction(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestBody VietQrTransactionWebhook notification
    ) {
        try {
            String referenceId = webhookService.process(authorization, notification);
            return ResponseEntity.ok(new VietQrCallbackResponse(
                    false,
                    null,
                    "Transaction processed successfully",
                    new VietQrCallbackResponse.TransactionObject(referenceId)
            ));
        } catch (SecurityException exception) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(
                    new VietQrCallbackResponse(true, "INVALID_TOKEN",
                            "Invalid or expired callback token", null)
            );
        } catch (Exception exception) {
            return ResponseEntity.badRequest().body(
                    new VietQrCallbackResponse(true, "TRANSACTION_FAILED",
                            "Transaction could not be processed", null)
            );
        }
    }
}
