package com.ayushkumbhar.helpdesk.exception;

/** The AI service is not set up, or it did not give a usable answer. */
public class AiUnavailableException extends RuntimeException {

    public AiUnavailableException(String message) {
        super(message);
    }
}
