package com.pathfinder.backend.security;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ClientAddressTest {
    @Test
    void trustsTheReportedAddressOnlyWithTheSharedSecret() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("X-Client-IP", "203.0.113.9");
        assertNull(new ClientAddress("s3cret").of(request));
        request.addHeader("X-Proxy-Secret", "wrong");
        assertNull(new ClientAddress("s3cret").of(request));
        assertNull(new ClientAddress("").of(request));
        assertEquals("203.0.113.9", new ClientAddress("wrong").of(request));
    }
}
