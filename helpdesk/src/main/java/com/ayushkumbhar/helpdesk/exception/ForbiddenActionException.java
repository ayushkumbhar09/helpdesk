package com.ayushkumbhar.helpdesk.exception;

/** The user is signed in and can see the resource, but may not do this to it. */
public class ForbiddenActionException extends RuntimeException {

    public ForbiddenActionException(String message) {
        super(message);
    }
}
