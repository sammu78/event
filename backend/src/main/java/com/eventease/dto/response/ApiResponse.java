package com.eventease.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;
import java.util.Map;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class ApiResponse<T> {

    private final boolean success;
    private final String message;
    private final T data;
    private final String errorCode;
    private final Map<String, String> validationErrors;
    private final Instant timestamp;

    private ApiResponse(boolean success, String message, T data, String errorCode,
                        Map<String, String> validationErrors) {
        this.success = success;
        this.message = message;
        this.data = data;
        this.errorCode = errorCode;
        this.validationErrors = validationErrors;
        this.timestamp = Instant.now();
    }

    public static <T> ApiResponse<T> ok(String message, T data) {
        return new ApiResponse<>(true, message, data, null, null);
    }

    public static <T> ApiResponse<T> ok(T data) {
        return new ApiResponse<>(true, "Success", data, null, null);
    }

    public static ApiResponse<Void> error(String message, String errorCode) {
        return new ApiResponse<>(false, message, null, errorCode, null);
    }

    public static ApiResponse<Void> validationError(String message, Map<String, String> validationErrors) {
        return new ApiResponse<>(false, message, null, "VALIDATION_ERROR", validationErrors);
    }

    public boolean isSuccess() {
        return success;
    }

    public String getMessage() {
        return message;
    }

    public T getData() {
        return data;
    }

    public String getErrorCode() {
        return errorCode;
    }

    public Map<String, String> getValidationErrors() {
        return validationErrors;
    }

    public Instant getTimestamp() {
        return timestamp;
    }
}
