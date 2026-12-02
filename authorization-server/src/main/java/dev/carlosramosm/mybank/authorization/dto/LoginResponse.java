package dev.carlosramosm.mybank.authorization.dto;

public record LoginResponse(
    String token,
    String tokenType,
    long expiresIn
) {
}
