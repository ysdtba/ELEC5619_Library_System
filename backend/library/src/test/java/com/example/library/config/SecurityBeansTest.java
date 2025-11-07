package com.example.library.config;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.*;

class SecurityBeansTest {

    @Test
    void testPasswordEncoderBean() {
        SecurityBeans config = new SecurityBeans();
        PasswordEncoder encoder = config.passwordEncoder();

        assertNotNull(encoder, "PasswordEncoder bean should not be null");
        assertTrue(encoder instanceof BCryptPasswordEncoder, "PasswordEncoder should be BCryptPasswordEncoder");

        String rawPassword = "mySecret123";
        String encoded = encoder.encode(rawPassword);

        assertNotNull(encoded);
        assertNotEquals(rawPassword, encoded, "Encoded password should not equal raw password");

        assertTrue(encoder.matches(rawPassword, encoded), "PasswordEncoder should validate encoded password correctly");
        assertFalse(encoder.matches("wrongPassword", encoded), "Wrong password should not match");
    }
}
