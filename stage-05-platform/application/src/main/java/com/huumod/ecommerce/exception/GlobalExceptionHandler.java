package com.huumod.ecommerce.exception;

import com.huumod.contract.ApiResponse;
import com.huumod.contract.exception.AppException;
import com.huumod.contract.exception.ErrorCode;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.Objects;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(AppException.class)
    public ResponseEntity<ApiResponse<?>> handleAppException(AppException exception) {
        ErrorCode errorCode = exception.getErrorCode();

        log.warn("Application error: code={}, message={}", errorCode.getCode(), errorCode.getMessage());

        return buildResponse(
                HttpStatusCode.valueOf(errorCode.getHttpStatus().value()),
                errorCode.getCode(),
                errorCode.getMessage());
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ApiResponse<?>> handleAuthenticationException(AuthenticationException exception) {
        ErrorCode errorCode = ErrorCode.UNAUTHENTICATED;

        return buildResponse(
                HttpStatusCode.valueOf(errorCode.getHttpStatus().value()),
                errorCode.getCode(),
                errorCode.getMessage());
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiResponse<?>> handleAccessDeniedException(AccessDeniedException exception) {
        ErrorCode errorCode = ErrorCode.UNAUTHORIZED;

        return buildResponse(
                HttpStatusCode.valueOf(errorCode.getHttpStatus().value()),
                errorCode.getCode(),
                errorCode.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<?>> handleValidationException(MethodArgumentNotValidException exception) {
        FieldError fieldError = exception.getBindingResult().getFieldError();

        if (fieldError == null) {
            ErrorCode errorCode = ErrorCode.INVALID_KEY;
            return buildResponse(HttpStatus.BAD_REQUEST, errorCode.getCode(), errorCode.getMessage());
        }

        String errorKey = fieldError.getDefaultMessage();
        ErrorCode errorCode = resolveErrorCode(errorKey);

        String message = errorCode.getMessage();

        try {
            ConstraintViolation<?> violation = exception.getBindingResult()
                    .getAllErrors()
                    .getFirst()
                    .unwrap(ConstraintViolation.class);

            Object min = violation.getConstraintDescriptor().getAttributes().get("min");

            if (min != null) {
                message = message.replace("{min}", min.toString());
            }

            Object max = violation.getConstraintDescriptor().getAttributes().get("max");

            if (max != null) {
                message = message.replace("{max}", max.toString());
            }
        } catch (Exception ignored) {
            log.debug("Cannot resolve validation attributes for field {}", fieldError.getField());
        }

        log.warn("Validation error: field={}, message={}", fieldError.getField(), message);

        return buildResponse(HttpStatus.BAD_REQUEST, errorCode.getCode(), message);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiResponse<?>> handleConstraintViolationException(
            ConstraintViolationException exception) {

        String message = exception.getConstraintViolations()
                .stream()
                .map(ConstraintViolation::getMessage)
                .findFirst()
                .orElse(ErrorCode.INVALID_KEY.getMessage());

        return buildResponse(HttpStatus.BAD_REQUEST, ErrorCode.INVALID_KEY.getCode(), message);
    }

    @ExceptionHandler({
            MissingServletRequestPartException.class,
            MissingServletRequestParameterException.class,
            HttpMessageNotReadableException.class,
            MethodArgumentTypeMismatchException.class
    })
    public ResponseEntity<ApiResponse<?>> handleBadRequestException(Exception exception) {
        log.warn("Bad request: {}", exception.getMessage());

        ErrorCode errorCode = ErrorCode.INVALID_KEY;

        return buildResponse(HttpStatus.BAD_REQUEST, errorCode.getCode(), errorCode.getMessage());
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ApiResponse<?>> handleMaxUploadSizeExceededException(
            MaxUploadSizeExceededException exception) {

        return buildResponse(
                HttpStatus.PAYLOAD_TOO_LARGE,
                HttpStatus.PAYLOAD_TOO_LARGE.value(),
                "Uploaded file exceeds the maximum allowed size"
        );
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<?>> handleUnexpectedException(Exception exception) {
        log.error("Unexpected server error", exception);

        ErrorCode errorCode = ErrorCode.UNCATEGORIZED_EXCEPTION;

        return buildResponse(
                HttpStatus.INTERNAL_SERVER_ERROR,
                errorCode.getCode(),
                errorCode.getMessage()
        );
    }

    private ErrorCode resolveErrorCode(String errorKey) {
        if (Objects.isNull(errorKey)) {
            return ErrorCode.INVALID_KEY;
        }

        try {
            return ErrorCode.valueOf(errorKey);
        } catch (IllegalArgumentException exception) {
            return ErrorCode.INVALID_KEY;
        }
    }

    private ResponseEntity<ApiResponse<?>> buildResponse(
            HttpStatusCode status,
            int code,
            String message) {

        ApiResponse<?> response = ApiResponse.builder()
                .code(code)
                .message(message)
                .build();

        return ResponseEntity.status(status).body(response);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ApiResponse<?>> handleNotFound(NoResourceFoundException exception) {
        return buildResponse(
                HttpStatus.NOT_FOUND,
                HttpStatus.NOT_FOUND.value(),
                "Resource not found"
        );
    }
}
