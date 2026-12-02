package dev.carlosramosm.mybank.authorization.unit.service.security;

import dev.carlosramosm.mybank.authorization.service.security.BCryptPasswordHasher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("BCryptPasswordHasherTest")
public class BCryptPasswordHasherTest {

    @Mock
    private PasswordEncoder passwordEncoder;

    private BCryptPasswordHasher passwordHasher;

    @BeforeEach
    void setUp() {
        passwordHasher = new BCryptPasswordHasher(passwordEncoder);
    }

    @Test
    @DisplayName("matches valid password return true")
    void matches_validPassword_returnTrue() {
        when(passwordEncoder.matches("Admin123$", "$2b$10$hashed"))
            .thenReturn(true);
        var result = passwordHasher.matches("Admin123$", "$2b$10$hashed");
        assertThat(result).isTrue();
        verify(passwordEncoder).matches("Admin123$", "$2b$10$hashed");
    }

    @Test
    @DisplayName("matches invalid password return false")
    void matches_invalidPassword_returnFalse() {
        when(passwordEncoder.matches("wrongPwd", "$2b$10$hashed"))
            .thenReturn(false);
        var result = passwordHasher.matches("wrongPwd", "$2b$10$hashed");
        assertThat(result).isFalse();
        verify(passwordEncoder).matches("wrongPwd", "$2b$10$hashed");
    }
}
