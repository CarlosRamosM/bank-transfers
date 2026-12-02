package dev.carlosramosm.mybank.authorization.dto.security;

public record Credential(
    String username,
    String password
) {
}
