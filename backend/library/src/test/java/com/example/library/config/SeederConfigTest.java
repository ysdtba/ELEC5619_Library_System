package com.example.library.config;

import com.example.library.model.User;
import com.example.library.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.lang.reflect.Field;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SeederConfigTest {

    private UserRepository userRepository;
    private PasswordEncoder passwordEncoder;
    private SeederConfig seeder;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        passwordEncoder = mock(PasswordEncoder.class);
        seeder = new SeederConfig();

        when(passwordEncoder.encode(anyString())).thenReturn("hashedPassword");
    }

    private void setPrivateField(Object target, String fieldName, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(target, value);
    }

    @Test
    void testSeedDoesNothingWhenEmailsBlank() throws Exception {
        setPrivateField(seeder, "librarianEmailsCsv", "   ");
        setPrivateField(seeder, "librarianDefaultPassword", "changeme123");

        seeder.seed(userRepository, passwordEncoder);

        verifyNoInteractions(userRepository);
    }

    @Test
    void testSeedCreatesNewLibrarian() throws Exception {
        setPrivateField(seeder, "librarianEmailsCsv", "alice@example.com");
        setPrivateField(seeder, "librarianDefaultPassword", "changeme123");

        when(userRepository.findByEmail("alice@example.com")).thenReturn(Optional.empty());

        seeder.seed(userRepository, passwordEncoder);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());

        User saved = captor.getValue();
        assertEquals("alice", saved.getUsername());
        assertEquals("alice@example.com", saved.getEmail());
        assertEquals("hashedPassword", saved.getPasswordHash());
        assertEquals(User.Role.Librarian, saved.getRole());
        assertEquals(User.Status.active, saved.getStatus());
    }

    @Test
    void testSeedSkipsIfUserAlreadyExists() throws Exception {
        setPrivateField(seeder, "librarianEmailsCsv", "bob@example.com");
        setPrivateField(seeder, "librarianDefaultPassword", "changeme123");

        User existing = new User();
        existing.setEmail("bob@example.com");

        when(userRepository.findByEmail("bob@example.com")).thenReturn(Optional.of(existing));

        seeder.seed(userRepository, passwordEncoder);

        verify(userRepository, never()).save(any());
    }

    @Test
    void testSeedHandlesMultipleEmails() throws Exception {
        setPrivateField(seeder, "librarianEmailsCsv", "carol@example.com, dave@example.com");
        setPrivateField(seeder, "librarianDefaultPassword", "changeme123");

        when(userRepository.findByEmail("carol@example.com")).thenReturn(Optional.empty());
        when(userRepository.findByEmail("dave@example.com")).thenReturn(Optional.empty());

        seeder.seed(userRepository, passwordEncoder);

        verify(userRepository, times(2)).save(any(User.class));
    }
}
