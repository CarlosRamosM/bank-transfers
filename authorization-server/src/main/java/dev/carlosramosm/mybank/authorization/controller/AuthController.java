package dev.carlosramosm.mybank.authorization.controller;

import dev.carlosramosm.mybank.authorization.dto.LoginRequest;
import dev.carlosramosm.mybank.authorization.dto.LoginResponse;
import dev.carlosramosm.mybank.authorization.service.AuthenticationService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private final AuthenticationService service;

    public AuthController(final AuthenticationService service) {
        this.service = service;
    }

    @PostMapping("/login")
    public LoginResponse login(@RequestBody @Valid LoginRequest request) {
        return service.authenticate(request.username(), request.password());
    }
}
