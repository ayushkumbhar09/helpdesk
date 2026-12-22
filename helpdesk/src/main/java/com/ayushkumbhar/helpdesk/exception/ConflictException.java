package com.ayushkumbhar.helpdesk.exception;

/** The request is valid but clashes with the current data or a business rule. */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
