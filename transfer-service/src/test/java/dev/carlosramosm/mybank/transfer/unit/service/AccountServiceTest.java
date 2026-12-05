package dev.carlosramosm.mybank.transfer.unit.service;

import dev.carlosramosm.mybank.transfer.dm.model.Account;
import dev.carlosramosm.mybank.transfer.dm.repository.AccountRepository;
import dev.carlosramosm.mybank.transfer.dto.AccountBalanceRequest;
import dev.carlosramosm.mybank.transfer.dto.AccountBalanceResponse;
import dev.carlosramosm.mybank.transfer.exception.TransferException;
import dev.carlosramosm.mybank.transfer.mapper.AccountMapper;
import dev.carlosramosm.mybank.transfer.service.AccountService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("AccountServiceTest")
class AccountServiceTest {

    @Mock
    private AccountRepository repository;

    @Mock
    private AccountMapper mapper;

    private AccountService accountService;

    @BeforeEach
    void setUp() {
        accountService = new AccountService(repository, mapper);
    }

    @Test
    @DisplayName("fetchAccountBalance happy path return balance with status OK")
    void fetchAccountBalance_happyPath_returnBalance() {
        var account = new Account();
        account.setNumber("12345678");
        account.setAmount(new BigDecimal("1500.50"));
        var mapped = new AccountBalanceResponse();
        mapped.setAccountBalance(new BigDecimal("1500.50"));
        when(repository.findByNumber("12345678"))
            .thenReturn(Optional.of(account));
        when(mapper.toDto(account))
            .thenReturn(mapped);
        var response = accountService.fetchAccountBalance(new AccountBalanceRequest("12345678"));
        assertThat(response).isPresent();
        assertThat(response.get().getStatus()).isEqualTo("OK");
        assertThat(response.get().getAccountBalance()).isEqualByComparingTo("1500.50");
    }

    @Test
    @DisplayName("fetchAccountBalance account not found throws TransferException")
    void fetchAccountBalance_accountNotFound_throwsTransferException() {
        when(repository.findByNumber("00000000"))
            .thenReturn(Optional.empty());
        assertThatThrownBy(() -> accountService.fetchAccountBalance(new AccountBalanceRequest("00000000")))
            .isInstanceOf(TransferException.class)
            .hasMessage("account not found");
        verify(mapper, never()).toDto(any());
    }
}
