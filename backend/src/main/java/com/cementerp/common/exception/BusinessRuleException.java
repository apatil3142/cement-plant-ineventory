package com.cementerp.common.exception;

import org.springframework.http.HttpStatus;

public class BusinessRuleException extends ApiException {

    public BusinessRuleException(String errorCode, String message) {
        super(HttpStatus.UNPROCESSABLE_ENTITY, errorCode, message);
    }

    public BusinessRuleException(HttpStatus status, String errorCode, String message) {
        super(status, errorCode, message);
    }
}
