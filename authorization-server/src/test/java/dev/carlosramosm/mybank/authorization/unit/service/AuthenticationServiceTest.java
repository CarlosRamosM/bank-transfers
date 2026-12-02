package dev.carlosramosm.mybank.authorization.unit.service;

import dev.carlosramosm.mybank.authorization.config.JwtTokenProvider;
import dev.carlosramosm.mybank.authorization.config.SecurityProperties;
import dev.carlosramosm.mybank.authorization.dm.model.CredentialEntity;
import dev.carlosramosm.mybank.authorization.dm.repository.CredentialRepository;
import dev.carlosramosm.mybank.authorization.exception.AuthFailedException;
import dev.carlosramosm.mybank.authorization.service.AuthenticationService;
import dev.carlosramosm.mybank.authorization.service.security.BCryptPasswordHasher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Duration;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("AuthenticationServiceTest")
public class AuthenticationServiceTest {

    @Mock
    private CredentialRepository repository;

    @Mock
    private BCryptPasswordHasher passwordHasher;

    @Mock
    private JwtTokenProvider tokenProvider;

    private AuthenticationService authenticationService;

    @BeforeEach
    void setUp() {
        var properties = new SecurityProperties();
        properties.setExpiration(Duration.ofHours(1));
        authenticationService = new AuthenticationService(repository, passwordHasher, tokenProvider, properties);
    }

    @Test
    @DisplayName("authenticate happy path return login response")
    void authenticate_happyPath_returnLoginResponse() {
        var credential = new CredentialEntity();
        credential.setUsername("admin");
        credential.setPassword("$2b$10$hashed");
        when(repository.findByUsername("admin"))
            .thenReturn(Optional.of(credential));
        when(passwordHasher.matches("Admin123$", "$2b$10$hashed"))
            .thenReturn(true);
        when(tokenProvider.issueToken("admin"))
            .thenReturn("jwt.token.value");
        var response = authenticationService.authenticate("admin", "Admin123$");
        assertThat(response.token()).isEqualTo("jwt.token.value");
        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.expiresIn()).isEqualTo(3600L);
    }

    @Test
    @DisplayName("authenticate user not found throws AuthFailedException")
    void authenticate_user_not_found_throwsAuthFailedException() {
        when(repository.findByUsername("unknown"))
            .thenReturn(Optional.empty());
        assertThatThrownBy(() -> authenticationService.authenticate("unknown", "password"))
            .isInstanceOf(AuthFailedException.class)
            .hasMessage("User not found");
    }

    @Test
    @DisplayName("authenticate wrong password throws AuthFailedException")
    void authenticate_wrong_password_throwsAuthFailedException() {
        var credential = new CredentialEntity();
        credential.setUsername("admin");
        credential.setPassword("$2b$10$hashed");
        when(repository.findByUsername("admin"))
            .thenReturn(Optional.of(credential));
        when(passwordHasher.matches("wrongPwd", "$2b$10$hashed"))
            .thenReturn(false);
        assertThatThrownBy(() -> authenticationService.authenticate("admin", "wrongPwd"))
            .isInstanceOf(AuthFailedException.class)
            .hasMessage("User or password are invalid");
    }
}
