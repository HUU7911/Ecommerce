package com.huumod.payment.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;

public record VietQrTransactionWebhook(
        @JsonProperty("notificationType") String notificationType,
        @JsonProperty("transactionid") String transactionId,
        @JsonProperty("referencenumber") String referenceNumber,
        @JsonProperty("transactiontime") Long transactionTime,
        @JsonProperty("amount") String amount,
        @JsonProperty("content") String content,
        @JsonProperty("bankaccount") String bankAccount,
        @JsonProperty("transType") String transType,
        @JsonProperty("orderId") String orderId,
        @JsonProperty("terminalCode") String terminalCode,
        @JsonProperty("serviceCode") String serviceCode,
        @JsonProperty("subTerminalCode") String subTerminalCode
) {}
