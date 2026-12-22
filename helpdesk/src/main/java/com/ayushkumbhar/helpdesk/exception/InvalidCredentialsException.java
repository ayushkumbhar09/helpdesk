package com.ayushkumbhar.helpdesk.exception;

/** One message for every login failure, so the API does not reveal which emails exist. */
public class InvalidCredentialsException extends RuntimeException {

    public InvalidCredentialsException() {
        super("Email or password is incorrect");
    }
}
