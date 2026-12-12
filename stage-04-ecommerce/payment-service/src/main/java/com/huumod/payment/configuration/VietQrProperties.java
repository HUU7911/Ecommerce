package com.huumod.payment.configuration;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.FieldDefaults;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = "payment.vietqr")
@FieldDefaults(level = AccessLevel.PRIVATE)
public class VietQrProperties {
    boolean enabled;
    String baseUrl;
    String apiUsername;
    String apiPassword;
    String bankCode;
    String bankAccount;
    String accountName;
    String callbackUsername;
    String callbackPassword;
    String callbackSecret;
    long paymentExpirationMinutes = 15;
}
