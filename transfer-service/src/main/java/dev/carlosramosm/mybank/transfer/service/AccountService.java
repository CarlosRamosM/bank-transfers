package dev.carlosramosm.mybank.transfer.service;

import dev.carlosramosm.mybank.transfer.dm.repository.AccountRepository;
import dev.carlosramosm.mybank.transfer.dto.AccountBalanceRequest;
import dev.carlosramosm.mybank.transfer.dto.AccountBalanceResponse;
import dev.carlosramosm.mybank.transfer.exception.TransferException;
import dev.carlosramosm.mybank.transfer.mapper.AccountMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Slf4j
@Service
public class AccountService {

    private final AccountRepository repository;

    private final AccountMapper mapper;

    public AccountService(final AccountRepository repository, final AccountMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    /**
     * Consult an account balance.
     *
     * @param request Account for which the balance is being consulted.
     * @return Account balance.
     */
    public Optional<AccountBalanceResponse> fetchAccountBalance(final AccountBalanceRequest request) {
        log.debug("Search account and balance information");
        var account = repository.findByNumber(request.accountNumber())
            .orElseThrow(() -> new TransferException("account not found"));
        var response = mapper.toDto(account);
        response.setStatus("OK");
        return Optional.of(response);
    }
}
