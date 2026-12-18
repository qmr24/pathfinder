package com.pathfinder.backend.exception;

public class InvalidRegistrationStateException extends RuntimeException {

    public InvalidRegistrationStateException(String message) {
        super(message);
    }
}
