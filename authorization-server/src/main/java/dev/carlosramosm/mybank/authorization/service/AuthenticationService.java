package dev.carlosramosm.mybank.authorization.service;

import dev.carlosramosm.mybank.authorization.config.JwtTokenProvider;
import dev.carlosramosm.mybank.authorization.config.SecurityProperties;
import dev.carlosramosm.mybank.authorization.dm.repository.CredentialRepository;
import dev.carlosramosm.mybank.authorization.dto.LoginResponse;
import dev.carlosramosm.mybank.authorization.exception.AuthFailedException;
import dev.carlosramosm.mybank.authorization.service.security.BCryptPasswordHasher;
import org.springframework.stereotype.Service;

@Service
public class AuthenticationService {

    private final CredentialRepository repository;

    private final BCryptPasswordHasher passwordHasher;

    private final JwtTokenProvider tokenProvider;

    private final SecurityProperties securityProperties;

    public AuthenticationService(final CredentialRepository repository, final BCryptPasswordHasher passwordHasher, final JwtTokenProvider tokenProvider, final SecurityProperties securityProperties) {
        this.repository = repository;
        this.passwordHasher = passwordHasher;
        this.tokenProvider = tokenProvider;
        this.securityProperties = securityProperties;
    }

    public LoginResponse authenticate(final String username, final String rawPassword) {
        var credential = repository.findByUsername(username)
            .orElseThrow(() -> new AuthFailedException("User not found"));

        if (!passwordHasher.matches(rawPassword, credential.getPassword())) {
            throw new AuthFailedException("User or password are invalid");
        }
        var token = tokenProvider.issueToken(credential.getUsername());
        return new LoginResponse(token, "Bearer", securityProperties.getExpiration().getSeconds());
    }
}
