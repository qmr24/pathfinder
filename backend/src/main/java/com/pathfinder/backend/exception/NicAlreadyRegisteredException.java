package com.pathfinder.backend.exception;

public class NicAlreadyRegisteredException extends RuntimeException {

    public NicAlreadyRegisteredException(String message) {
        super(message);
    }
}
