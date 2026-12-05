package dev.carlosramosm.mybank.transfer.unit.service;

import dev.carlosramosm.mybank.transfer.dm.model.Account;
import dev.carlosramosm.mybank.transfer.dm.model.Transaction;
import dev.carlosramosm.mybank.transfer.dm.repository.AccountRepository;
import dev.carlosramosm.mybank.transfer.dm.repository.TransactionRepository;
import dev.carlosramosm.mybank.transfer.dto.TransferRequest;
import dev.carlosramosm.mybank.transfer.exception.TransferException;
import dev.carlosramosm.mybank.transfer.integration.exchange.api.ExchangeClient;
import dev.carlosramosm.mybank.transfer.integration.exchange.dto.ExchangeRateResponse;
import dev.carlosramosm.mybank.transfer.mapper.TransactionMapper;
import dev.carlosramosm.mybank.transfer.service.TransferService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("TransferServiceTest")
class TransferServiceTest {

    private static final String ORIGIN = "12345678";
    private static final String DESTINATION = "87654321";
    private static final BigDecimal TOLERANCE = new BigDecimal("0.0001");

    @Mock
    private TransactionRepository repository;

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private TransactionMapper mapper;

    @Mock
    private ExchangeClient exchangeClient;

    private TransferService transferService;

    @BeforeEach
    void setUp() {
        transferService = new TransferService(repository, accountRepository, mapper, exchangeClient);
    }

    @Test
    @DisplayName("fondsTransfer amount > 100 applies 0.5% tax and updates balances")
    void fondsTransfer_amountAbove100_appliesHighTax() {
        var origin = account(1, ORIGIN, "1000.00");
        var destination = account(2, DESTINATION, "500.00");
        var request = request("200");
        stubAccounts(origin, destination);
        when(mapper.toEntity(request))
            .thenReturn(new Transaction());
        stubExchangeRate("1.43");
        var response = transferService.fondsTransfer(request);
        assertThat(response).isPresent();
        assertThat(response.get().getStatus()).isEqualTo("OK");
        assertThat(response.get().getTaxCollected()).isEqualByComparingTo("1.00");
        assertThat(response.get().getCad()).isEqualByComparingTo("1.43");
        assertThat(origin.getAmount()).isCloseTo(new BigDecimal("799.00"), within(TOLERANCE));
        assertThat(destination.getAmount()).isCloseTo(new BigDecimal("700.00"), within(TOLERANCE));
    }

    @Test
    @DisplayName("fondsTransfer amount <= 100 applies 0.2% tax")
    void fondsTransfer_amountUpTo100_appliesLowTax() {
        var origin = account(1, ORIGIN, "1000.00");
        var destination = account(2, DESTINATION, "500.00");
        var request = request("50");
        stubAccounts(origin, destination);
        when(mapper.toEntity(request))
            .thenReturn(new Transaction());
        stubExchangeRate("1.43");
        var response = transferService.fondsTransfer(request);
        assertThat(response).isPresent();
        assertThat(response.get().getTaxCollected()).isEqualByComparingTo("0.10");
        assertThat(origin.getAmount()).isCloseTo(new BigDecimal("949.90"), within(TOLERANCE));
        assertThat(destination.getAmount()).isCloseTo(new BigDecimal("550.00"), within(TOLERANCE));
    }

    @Test
    @DisplayName("fondsTransfer amount exactly 100 applies 0.2% tax")
    void fondsTransfer_amountExactly100_appliesLowTax() {
        var origin = account(1, ORIGIN, "1000.00");
        var destination = account(2, DESTINATION, "500.00");
        var request = request("100");
        stubAccounts(origin, destination);
        when(mapper.toEntity(request))
            .thenReturn(new Transaction());
        stubExchangeRate("1.43");
        var response = transferService.fondsTransfer(request);
        assertThat(response).isPresent();
        assertThat(response.get().getTaxCollected()).isEqualByComparingTo("0.20");
        assertThat(origin.getAmount()).isCloseTo(new BigDecimal("899.80"), within(TOLERANCE));
    }

    @Test
    @DisplayName("fondsTransfer balance covering amount but not tax throws TransferException")
    void fondsTransfer_balanceDoesNotCoverTax_throwsTransferException() {
        var origin = account(1, ORIGIN, "200.00");
        stubAccounts(origin, account(2, DESTINATION, "500.00"));
        assertThatThrownBy(() -> transferService.fondsTransfer(request("200")))
            .isInstanceOf(TransferException.class)
            .hasMessage("insufficient-funds");
        assertThat(origin.getAmount()).isEqualByComparingTo("200.00");
        verify(repository, never()).save(any());
    }

    @Test
    @DisplayName("fondsTransfer balance covering amount plus tax leaves zero balance")
    void fondsTransfer_balanceCoversAmountPlusTax_leavesZeroBalance() {
        var origin = account(1, ORIGIN, "201.00");
        var request = request("200");
        stubAccounts(origin, account(2, DESTINATION, "0.00"));
        when(mapper.toEntity(request))
            .thenReturn(new Transaction());
        stubExchangeRate("1.43");
        var response = transferService.fondsTransfer(request);
        assertThat(response).isPresent();
        assertThat(origin.getAmount()).isCloseTo(BigDecimal.ZERO, within(TOLERANCE));
    }

    @Test
    @DisplayName("fondsTransfer persists transaction with tax, accounts and creation date")
    void fondsTransfer_persistsTransaction() {
        var origin = account(1, ORIGIN, "1000.00");
        var destination = account(2, DESTINATION, "500.00");
        var request = request("200");
        stubAccounts(origin, destination);
        when(mapper.toEntity(request))
            .thenReturn(new Transaction());
        stubExchangeRate("1.43");
        transferService.fondsTransfer(request);
        var captor = ArgumentCaptor.forClass(Transaction.class);
        verify(repository).save(captor.capture());
        var saved = captor.getValue();
        assertThat(saved.getTaxCollected()).isCloseTo(BigDecimal.ONE, within(TOLERANCE));
        assertThat(saved.getAccount()).isSameAs(origin);
        assertThat(saved.getBeneficiary()).isSameAs(destination);
        assertThat(saved.getCreatedAt()).isEqualTo(LocalDate.now());
    }

    @Test
    @DisplayName("fondsTransfer requests USD to CAD exchange rate")
    void fondsTransfer_requestsUsdToCadRate() {
        var request = request("200");
        stubAccounts(account(1, ORIGIN, "1000.00"), account(2, DESTINATION, "500.00"));
        when(mapper.toEntity(request))
            .thenReturn(new Transaction());
        stubExchangeRate("1.43");
        transferService.fondsTransfer(request);
        verify(exchangeClient).getExchangeRate("USD", "CAD");
    }

    @Test
    @DisplayName("fondsTransfer empty exchange rate response sets CAD to zero")
    void fondsTransfer_emptyExchangeRate_setsCadToZero() {
        var request = request("200");
        stubAccounts(account(1, ORIGIN, "1000.00"), account(2, DESTINATION, "500.00"));
        when(mapper.toEntity(request))
            .thenReturn(new Transaction());
        when(exchangeClient.getExchangeRate("USD", "CAD"))
            .thenReturn(Collections.emptyList());
        var response = transferService.fondsTransfer(request);
        assertThat(response).isPresent();
        assertThat(response.get().getCad()).isZero();
    }

    @Test
    @DisplayName("fondsTransfer rounds tax to two decimals")
    void fondsTransfer_roundsTaxToTwoDecimals() {
        var origin = account(1, ORIGIN, "1000.00");
        var request = request("55.55");
        stubAccounts(origin, account(2, DESTINATION, "500.00"));
        when(mapper.toEntity(request))
            .thenReturn(new Transaction());
        stubExchangeRate("1.43");
        var response = transferService.fondsTransfer(request);
        assertThat(response).isPresent();
        assertThat(response.get().getTaxCollected()).isEqualByComparingTo("0.11");
        assertThat(origin.getAmount()).isEqualByComparingTo("944.34");
    }

    @Test
    @DisplayName("fondsTransfer same origin and destination throws TransferException")
    void fondsTransfer_sameAccount_throwsTransferException() {
        var request = new TransferRequest(new BigDecimal("10"), "USD", ORIGIN, ORIGIN, "Self transfer");
        assertThatThrownBy(() -> transferService.fondsTransfer(request))
            .isInstanceOf(TransferException.class)
            .hasMessage("origin and destination accounts must be different");
        verifyNoInteractions(accountRepository, repository, mapper, exchangeClient);
    }

    @Test
    @DisplayName("fondsTransfer locks accounts in account number order")
    void fondsTransfer_locksAccountsInStableOrder() {
        var request = new TransferRequest(new BigDecimal("10"), "USD", DESTINATION, ORIGIN, "Reverse transfer");
        stubAccounts(account(1, ORIGIN, "1000.00"), account(2, DESTINATION, "500.00"));
        when(mapper.toEntity(request))
            .thenReturn(new Transaction());
        stubExchangeRate("1.43");
        transferService.fondsTransfer(request);
        InOrder order = inOrder(accountRepository, repository);
        order.verify(accountRepository).findForUpdateByNumber(ORIGIN);
        order.verify(accountRepository).findForUpdateByNumber(DESTINATION);
        order.verify(repository).findAllByAccountNumberAndCreatedAt(DESTINATION, LocalDate.now());
    }

    @Test
    @DisplayName("fondsTransfer daily limit reached throws TransferException")
    void fondsTransfer_dailyLimitReached_throwsTransferException() {
        stubAccounts(account(1, ORIGIN, "1000.00"), account(2, DESTINATION, "500.00"));
        when(repository.findAllByAccountNumberAndCreatedAt(ORIGIN, LocalDate.now()))
            .thenReturn(List.of(new Transaction(), new Transaction(), new Transaction()));
        assertThatThrownBy(() -> transferService.fondsTransfer(request("200")))
            .isInstanceOf(TransferException.class)
            .hasMessage("limit_exceeded");
        verifyNoInteractions(mapper, exchangeClient);
        verify(repository, never()).save(any());
    }

    @Test
    @DisplayName("fondsTransfer insufficient funds throws TransferException")
    void fondsTransfer_insufficientFunds_throwsTransferException() {
        stubAccounts(account(1, ORIGIN, "100.00"), account(2, DESTINATION, "500.00"));
        assertThatThrownBy(() -> transferService.fondsTransfer(request("200")))
            .isInstanceOf(TransferException.class)
            .hasMessage("insufficient-funds");
        verify(repository, never()).save(any());
        verifyNoInteractions(mapper, exchangeClient);
    }

    @Test
    @DisplayName("fondsTransfer origin account not found throws TransferException")
    void fondsTransfer_originNotFound_throwsTransferException() {
        when(accountRepository.findForUpdateByNumber(ORIGIN))
            .thenReturn(Optional.empty());
        assertThatThrownBy(() -> transferService.fondsTransfer(request("200")))
            .isInstanceOf(TransferException.class)
            .hasMessage("account not found");
        verify(repository, never()).save(any());
    }

    @Test
    @DisplayName("fondsTransfer destination account not found throws TransferException")
    void fondsTransfer_destinationNotFound_throwsTransferException() {
        when(accountRepository.findForUpdateByNumber(ORIGIN))
            .thenReturn(Optional.of(account(1, ORIGIN, "1000.00")));
        when(accountRepository.findForUpdateByNumber(DESTINATION))
            .thenReturn(Optional.empty());
        assertThatThrownBy(() -> transferService.fondsTransfer(request("200")))
            .isInstanceOf(TransferException.class)
            .hasMessage("account not found");
        verify(repository, never()).save(any());
        verify(exchangeClient, never()).getExchangeRate(anyString(), anyString());
    }

    private void stubAccounts(final Account origin, final Account destination) {
        when(accountRepository.findForUpdateByNumber(ORIGIN))
            .thenReturn(Optional.of(origin));
        when(accountRepository.findForUpdateByNumber(DESTINATION))
            .thenReturn(Optional.of(destination));
    }

    private void stubExchangeRate(final String rate) {
        when(exchangeClient.getExchangeRate("USD", "CAD"))
            .thenReturn(List.of(new ExchangeRateResponse("2026-12-04", "USD", "CAD", new BigDecimal(rate))));
    }

    private static TransferRequest request(final String amount) {
        return new TransferRequest(new BigDecimal(amount), "USD", ORIGIN, DESTINATION, "Test transfer");
    }

    private static Account account(final int id, final String number, final String amount) {
        var account = new Account();
        account.setId(id);
        account.setNumber(number);
        account.setAmount(new BigDecimal(amount));
        return account;
    }
}
