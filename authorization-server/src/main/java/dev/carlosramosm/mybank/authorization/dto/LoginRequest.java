package dev.carlosramosm.mybank.authorization.dto;

import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
    @NotBlank(message = "User is required")
    String username,
    @NotBlank(message = "Password is required")
    String password
) {
}
