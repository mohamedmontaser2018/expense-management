package com.expensemgmt.exception;

import org.springframework.http.HttpStatus;

/** Thrown when a guarded state transition fails because the resource was already
 * processed by a concurrent request, or a business rule blocks the transition. */
public class ConflictException extends ApiException {
    public ConflictException(String message) {
        super(HttpStatus.CONFLICT, message);
    }
}
