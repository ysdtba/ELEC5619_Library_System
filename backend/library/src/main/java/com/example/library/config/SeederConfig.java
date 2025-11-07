package com.example.library.config;

import com.example.library.model.User;
import com.example.library.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;

import java.util.Arrays;

@Configuration
public class SeederConfig {

    @Value("${app.seed.librarians.emails:}")
    private String librarianEmailsCsv;

    @Value("${app.seed.librarians.password:changeme123}")
    private String librarianDefaultPassword;

    @Bean
    CommandLineRunner seedLibrarians(UserRepository users, PasswordEncoder encoder) {
        return args -> seed(users, encoder);
    }

    @Transactional
    void seed(UserRepository users, PasswordEncoder encoder) {
        if (librarianEmailsCsv == null || librarianEmailsCsv.isBlank()) return;

        Arrays.stream(librarianEmailsCsv.split(","))
                .map(String::trim)
                .filter(e -> !e.isBlank())
                .forEach(email -> {
                    users.findByEmail(email).ifPresentOrElse(
                            u -> { /* already exists — leave as-is */ },
                            () -> {
                                // username = part before @ (fallback unique handling if needed)
                                String username = email.contains("@") ? email.substring(0, email.indexOf('@')) : email;

                                User u = User.builder()
                                        .username(username)
                                        .email(email)
                                        .passwordHash(encoder.encode(librarianDefaultPassword))
                                        .role(User.Role.Librarian)
                                        .status(User.Status.active)
                                        .build();
                                users.save(u);
                            }
                    );
                });
    }
}