package dev.carlosramosm.mybank.transfer.controller;

import dev.carlosramosm.mybank.transfer.dto.AccountBalanceRequest;
import dev.carlosramosm.mybank.transfer.dto.AccountBalanceResponse;
import dev.carlosramosm.mybank.transfer.service.AccountService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import static org.springframework.http.MediaType.APPLICATION_JSON_VALUE;

@RestController
@RequestMapping(path = "/api/v1/accounts",
    consumes = {APPLICATION_JSON_VALUE},
    produces = {APPLICATION_JSON_VALUE}
)
public class AccountController {

    private final AccountService service;

    public AccountController(final AccountService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<AccountBalanceResponse> fetchAccountBalance(@Valid @RequestBody final AccountBalanceRequest request) {
        return service.fetchAccountBalance(request)
            .map(ResponseEntity::ok)
            .orElseGet(() -> ResponseEntity.badRequest().build());
    }
}
