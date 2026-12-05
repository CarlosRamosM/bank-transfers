package dev.carlosramosm.mybank.transfer.controller;

import dev.carlosramosm.mybank.transfer.dto.TransferRequest;
import dev.carlosramosm.mybank.transfer.dto.TransferResponse;
import dev.carlosramosm.mybank.transfer.service.TransferService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/transfers")
public class TransferController {

    private final TransferService service;

    public TransferController(final TransferService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<TransferResponse> transfer(@Valid @RequestBody final TransferRequest request) {
        return service.fondsTransfer(request)
            .map(ResponseEntity::ok)
            .orElseGet(() -> ResponseEntity.badRequest().build());
    }
}
