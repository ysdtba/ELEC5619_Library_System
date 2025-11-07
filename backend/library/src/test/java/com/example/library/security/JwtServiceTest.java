package com.example.library.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private JwtService jwtService;

    private static final String SECRET =
            "dGhpc2lzbXlzdXBlcnNlY3JldGtleWZvcnRlc3RpbmcxMjM0NTY3ODkwMTIz";

    @BeforeEach
    void setUp() {
        jwtService = new JwtService(SECRET, 3600_000);
    }

    @Test
    void testGenerateAndValidateToken() {
        String email = "user@example.com";
        String token = jwtService.generateToken(email);

        assertNotNull(token);
        String subject = jwtService.validateAndGetSubject(token);
        assertEquals(email, subject);
    }

    @Test
    void testIsValidTrueForGoodToken() {
        String token = jwtService.generateToken("user@example.com");
        assertTrue(jwtService.isValid(token));
    }

    @Test
    void testIsValidFalseForCorruptedToken() {
        String token = jwtService.generateToken("user@example.com");

        String corrupted = token.substring(0, token.length() - 2) + "xx";
        assertFalse(jwtService.isValid(corrupted));
    }

    @Test
    void testExpiredTokenThrows() throws InterruptedException {
        JwtService shortLived = new JwtService(SECRET, 1);
        String token = shortLived.generateToken("expired@example.com");

        Thread.sleep(5);

        assertThrows(Exception.class, () -> shortLived.validateAndGetSubject(token));
        assertFalse(shortLived.isValid(token));
    }
}
