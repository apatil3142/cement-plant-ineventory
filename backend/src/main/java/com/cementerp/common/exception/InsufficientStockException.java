package com.cementerp.common.exception;

import org.springframework.http.HttpStatus;

public class InsufficientStockException extends ApiException {

    public InsufficientStockException(String itemName, Object available, Object requested) {
        super(
                HttpStatus.CONFLICT,
                "INSUFFICIENT_STOCK",
                "Insufficient stock for '%s': available=%s, requested=%s".formatted(itemName, available, requested));
    }
}
