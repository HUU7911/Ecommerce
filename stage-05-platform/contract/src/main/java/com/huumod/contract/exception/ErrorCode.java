package com.huumod.contract.exception;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum ErrorCode {

    UNCATEGORIZED_EXCEPTION(9999, "uncategorized exception", 500),

    UNAUTHENTICATED(1001, "unauthenticated", 401),
    UNAUTHORIZED(1002, "unauthorized", 403),

    USER_EXISTS(1003, "user already exists", 409),
    USER_NOT_FOUND(1004, "user not found", 404),
    INVALID_KEY(1005, "invalid key", 400),

    PROFILE_EXISTED(1006, "profile existed", 409),
    PROFILE_NOT_FOUND(1007, "profile not found", 404),

    EMAIL_NOT_SEND(1008, "email not send", 400),
    FILE_NOT_FOUND(1009, "file not found", 404),

    ACCESSORY_EXISTED(1010, "accessory existed", 409),
    ACCESSORY_NOT_FOUND(1011, "accessory not found", 404),

    PHONE_EXISTED(1012, "phone existed", 409),
    PHONE_NOT_FOUND(1013, "phone not found", 404),

    INVENTORY_EXSITED(1014, "inventory existed", 409),
    INVENTORY_NOT_FOUND(1015, "inventory not found", 404),
    INVENTORY_MAX_SIZE(1016, "inventory max size", 400),
    PRODUCT_OUT_STOCK(1017, "product out stock", 400),

    BUCKET_EXISTED(1018, "bucket has been existed", 409),
    INVALID_QUANTITY(1019, "invalid quantity", 400),
    INVALID_INVENTORY_STATUS(1020, "invalid inventory status", 400),

    INVENTORY_RESERVED(1021, "inventory has active reservations", 409),
    RESERVATION_NOT_FOUND(1022, "reservation not found", 404),
    RESERVATION_INVALID_STATUS(1023, "invalid reservation status", 409),
    RESERVATION_EXPIRED(1024, "reservation expired", 409),
    RESERVATION_ALREADY_PROCESSED(1025, "reservation already processed", 409),
    INVENTORY_CONCURRENT_MODIFICATION(1026, "inventory concurrent modification", 409),

    CART_NOT_FOUND(1027, "cart not found", 404),
    CART_ITEM_NOT_FOUND(1028, "cart item not found", 404),

    ORDER_NOT_FOUND(1029, "order not found", 404),
    ORDER_INVALID_STATUS(1030, "invalid order status transition", 409),
    ORDER_ALREADY_CANCELLED(1031, "order already cancelled", 409),
    ORDER_EMPTY_CART(1032, "no selected cart items", 400),
    ORDER_ACCESS_DENIED(1033, "you cannot access this order", 403),
    ORDER_IDEMPOTENCY_CONFLICT(1034, "idempotency key conflict", 409),
    ORDER_INVALID_PAYMENT_METHOD(1035, "invalid order payment method", 400),
    ORDER_INVALID_AMOUNT(1036, "invalid order amount", 400),
    ORDER_RESERVATION_NOT_FOUND(1037, "order reservation not found", 404);

    private final int code;
    private final String message;
    private final int httpStatus;

}
