package com.pathfinder.backend.exception;

/** A feature whose configuration is missing on this server. */
public class ServiceNotConfiguredException extends RuntimeException {
    public ServiceNotConfiguredException(String message) {
        super(message);
    }
}
