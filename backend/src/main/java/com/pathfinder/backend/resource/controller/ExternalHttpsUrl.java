package com.pathfinder.backend.resource.controller;

import java.net.URI;
import java.net.URISyntaxException;

final class ExternalHttpsUrl {
    private ExternalHttpsUrl() {}

    static boolean isValid(String value) {
        if (value == null || value.isBlank() || !value.equals(value.trim())) return false;
        try {
            URI uri = new URI(value);
            return "https".equalsIgnoreCase(uri.getScheme())
                    && uri.getHost() != null
                    && !uri.getHost().isBlank()
                    && uri.getUserInfo() == null
                    && uri.getPort() <= 65535;
        } catch (URISyntaxException exception) {
            return false;
        }
    }
}
