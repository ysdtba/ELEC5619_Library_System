/**
 * JWT built and validation check
*/
 package com.example.library.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.util.Date;

// spring bean
@Service
public class JwtService {

    //Symmetric Key: use key for token,check if token is changed
    private final SecretKey key;
    // token expiry time
    private final long expirationMs;

    public JwtService(
            // read the key
            @Value("${app.jwt.secret}") String base64Secret,
            // one hour expiry
            @Value("${app.jwt.expiration-ms:3600000}") long expirationMs
    ) {
        // base64-encoded 32+ bytes required (HS256)
        // string to char, then wrap to secrectkey
        this.key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(base64Secret));
        this.expirationMs = expirationMs;
    }

    // Create a JWT with the given subject (user email or id).
    public String generateToken(String subject) {
        Date now = new Date();
        // the constructor starts
        return Jwts.builder()
                .subject(subject)
                .issuedAt(now)
                .expiration(new Date(now.getTime() + expirationMs))
                .signWith(key, Jwts.SIG.HS256)
                .compact();
    }

    /** Validate token and return the subject; throws if invalid/expired. */
    // analyse the token and return some subject
    public String validateAndGetSubject(String token) {
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload()
                .getSubject();
    }

    // Convenience boolean check.
    public boolean isValid(String token) {
        try {
            validateAndGetSubject(token);
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}