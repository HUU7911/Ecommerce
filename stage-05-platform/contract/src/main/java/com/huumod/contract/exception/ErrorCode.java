package com.huumod.contract.exception;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;

@Getter
@AllArgsConstructor
public enum ErrorCode {

    UNCATEGORIZED_EXCEPTION(9999, "uncategorized exception", HttpStatus.INTERNAL_SERVER_ERROR),

    UNAUTHENTICATED(1001, "unauthenticated", HttpStatus.UNAUTHORIZED),
    UNAUTHORIZED(1002, "unauthorized", HttpStatus.UNAUTHORIZED),

    USER_EXISTS(1003, "user already exists", HttpStatus.CONFLICT),
    USER_NOT_FOUND(1004, "user not found", HttpStatus.NOT_FOUND),
    INVALID_KEY(1005, "invalid key", HttpStatus.BAD_REQUEST),

    PROFILE_EXISTED(1006, "profile existed", HttpStatus.CONFLICT),
    PROFILE_NOT_FOUND(1007, "profile not found", HttpStatus.NOT_FOUND),

    EMAIL_NOT_SEND(1008, "email not send", HttpStatus.BAD_REQUEST),
    FILE_NOT_FOUND(1009, "file not found", HttpStatus.NOT_FOUND),

    ACCESSORY_EXISTED(1010, "accessory existed", HttpStatus.CONFLICT),
    ACCESSORY_NOT_FOUND(1011, "accessory not found", HttpStatus.NOT_FOUND),

    PHONE_EXISTED(1012, "phone existed", HttpStatus.CONFLICT),
    PHONE_NOT_FOUND(1013, "phone not found", HttpStatus.NOT_FOUND),

    INVENTORY_EXSITED(1014, "inventory existed", HttpStatus.CONFLICT),
    INVENTORY_NOT_FOUND(1015, "inventory not found", HttpStatus.NOT_FOUND),
    INVENTORY_MAX_SIZE(1016, "inventory max size", HttpStatus.BAD_REQUEST),
    PRODUCT_OUT_STOCK(1017, "product out stock", HttpStatus.BAD_REQUEST),

    BUCKET_EXISTED(1018, "bucket has been existed", HttpStatus.CONFLICT),
    INVALID_QUANTITY(1019, "invalid quantity", HttpStatus.BAD_REQUEST),
    INVALID_INVENTORY_STATUS(1020, "invalid inventory status", HttpStatus.BAD_REQUEST),

    INVENTORY_RESERVED(1021, "inventory has active reservations", HttpStatus.CONFLICT),
    RESERVATION_NOT_FOUND(1022, "reservation not found", HttpStatus.NOT_FOUND),
    RESERVATION_INVALID_STATUS(1023, "invalid reservation status", HttpStatus.CONFLICT),
    RESERVATION_EXPIRED(1024, "reservation expired", HttpStatus.CONFLICT),
    RESERVATION_ALREADY_PROCESSED(1025, "reservation already processed", HttpStatus.CONFLICT),
    INVENTORY_CONCURRENT_MODIFICATION(1026, "inventory concurrent modification", HttpStatus.CONFLICT),

    CART_NOT_FOUND(1027, "cart not found", HttpStatus.NOT_FOUND),
    CART_ITEM_NOT_FOUND(1028, "cart item not found", HttpStatus.NOT_FOUND),

    ORDER_NOT_FOUND(1029, "order not found", HttpStatus.NOT_FOUND),
    ORDER_INVALID_STATUS(1030, "invalid order status transition", HttpStatus.CONFLICT),
    ORDER_ALREADY_CANCELLED(1031, "order already cancelled", HttpStatus.CONFLICT),
    ORDER_EMPTY_CART(1032, "no selected cart items", HttpStatus.BAD_REQUEST),
    ORDER_ACCESS_DENIED(1033, "you cannot access this order", HttpStatus.FORBIDDEN),
    ORDER_IDEMPOTENCY_CONFLICT(1034, "idempotency key conflict", HttpStatus.CONFLICT),
    ORDER_INVALID_PAYMENT_METHOD(1035, "invalid order payment method", HttpStatus.BAD_REQUEST),
    ORDER_INVALID_AMOUNT(1036, "invalid order amount", HttpStatus.BAD_REQUEST),
    ORDER_RESERVATION_NOT_FOUND(1037, "order reservation not found", HttpStatus.NOT_FOUND),

    PAYMENT_PROVIDER_UNAVAILABLE(1038, "payment unavailable", HttpStatus.SERVICE_UNAVAILABLE),
    PAYMENT_NOT_FOUND(1038, "payment not found", HttpStatus.NOT_FOUND),
    PAYMENT_INVALID_STATUS(1039, "invalid payment status", HttpStatus.CONFLICT),
    PAYMENT_INVALID_AMOUNT(1040, "invalid payment amount", HttpStatus.BAD_REQUEST),

    UNCATEGORIZED(1001, "Uncategorized", HttpStatus.BAD_REQUEST),
    USER_NOT_EXIST(1003, "User not exist", HttpStatus.BAD_REQUEST),
    USER_EXIST(1004, "User not exist", HttpStatus.BAD_REQUEST),
    ACCESS_DENIED(1007, "Access denied", HttpStatus.FORBIDDEN),
    USER_NOT_CREATED(1009, "User not created", HttpStatus.BAD_REQUEST),
    OTP_EXPIRED(10010, "OTP expired", HttpStatus.BAD_REQUEST),
    INVALID_OTP(10011, "Invalid OTP", HttpStatus.BAD_REQUEST),
    INVALID_RESET_TOKEN(10012, "Invalid reset token", HttpStatus.BAD_REQUEST),
    TOO_MANY_ATTEMPTS(429, "Too many attempts", HttpStatus.BAD_GATEWAY),
    ;
    ;

    private final int code;
    private final String message;
    private final HttpStatusCode httpStatus;

}