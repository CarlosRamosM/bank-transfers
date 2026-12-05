package dev.carlosramosm.mybank.transfer.service;

import dev.carlosramosm.mybank.transfer.dm.model.Account;
import dev.carlosramosm.mybank.transfer.dm.repository.AccountRepository;
import dev.carlosramosm.mybank.transfer.dm.repository.TransactionRepository;
import dev.carlosramosm.mybank.transfer.dto.TransferRequest;
import dev.carlosramosm.mybank.transfer.dto.TransferResponse;
import dev.carlosramosm.mybank.transfer.exception.TransferException;
import dev.carlosramosm.mybank.transfer.integration.exchange.api.ExchangeClient;
import dev.carlosramosm.mybank.transfer.mapper.TransactionMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Optional;

@Slf4j
@Service
public class TransferService {

    private static final BigDecimal HIGH_TAX_THRESHOLD = new BigDecimal("100");

    private static final BigDecimal HIGH_TAX_RATE = new BigDecimal("0.005");

    private static final BigDecimal LOW_TAX_RATE = new BigDecimal("0.002");

    private static final int DAILY_TRANSFER_LIMIT = 3;

    private final TransactionRepository repository;

    private final AccountRepository accountRepository;

    private final TransactionMapper mapper;

    private final ExchangeClient exchangeClient;

    public TransferService(final TransactionRepository repository, final AccountRepository accountRepository, final TransactionMapper mapper, final ExchangeClient exchangeClient) {
        this.repository = repository;
        this.accountRepository = accountRepository;
        this.mapper = mapper;
        this.exchangeClient = exchangeClient;
    }

    /**
     * Transfer funds between two accounts.
     *
     * @param request Funds transfer information.
     * @return Funds transfer response.
     */
    @Transactional
    public Optional<TransferResponse> fondsTransfer(final TransferRequest request) {
        log.debug("Initiating fund transfer.");
        if (request.originAccount().equals(request.destinationAccount())) {
            throw new TransferException("origin and destination accounts must be different");
        }
        var amount = request.amount();
        var taxCollected = calculateTaxCollected(amount);
        var accounts = lockAccounts(request.originAccount(), request.destinationAccount());
        var originAccount = accounts.origin();
        var destinationAccount = accounts.destination();
        validateTransferLimit(request.originAccount());
        validateFonds(originAccount, amount.add(taxCollected));
        originAccount.setAmount(originAccount.getAmount().subtract(amount).subtract(taxCollected));
        destinationAccount.setAmount(destinationAccount.getAmount().add(amount));
        var transaction = mapper.toEntity(request);
        transaction.setTaxCollected(taxCollected);
        transaction.setAccount(originAccount);
        transaction.setBeneficiary(destinationAccount);
        transaction.setCreatedAt(LocalDate.now());
        repository.save(transaction);
        var response = new TransferResponse();
        response.setStatus("OK");
        response.setTaxCollected(taxCollected);
        response.setCad(getExchangeRate("USD", "CAD"));
        return Optional.of(response);
    }

    private BigDecimal calculateTaxCollected(final BigDecimal amount) {
        log.debug("Calculating transfer taxes.");
        var rate = amount.compareTo(HIGH_TAX_THRESHOLD) > 0 ? HIGH_TAX_RATE : LOW_TAX_RATE;
        return amount.multiply(rate).setScale(2, RoundingMode.HALF_UP);
    }

    private TransferAccounts lockAccounts(final String originNumber, final String destinationNumber) {
        log.debug("Locking transfer accounts.");
        if (originNumber.compareTo(destinationNumber) < 0) {
            var origin = lockAccount(originNumber);
            return new TransferAccounts(origin, lockAccount(destinationNumber));
        }
        var destination = lockAccount(destinationNumber);
        return new TransferAccounts(lockAccount(originNumber), destination);
    }

    private Account lockAccount(final String accountNumber) {
        return accountRepository.findForUpdateByNumber(accountNumber)
            .orElseThrow(() -> new TransferException("account not found"));
    }

    private void validateFonds(final Account account, final BigDecimal totalDebit) {
        log.debug("Validating source account funds.");
        if (account.getAmount().compareTo(totalDebit) < 0) {
            throw new TransferException("insufficient-funds");
        }
    }

    private void validateTransferLimit(final String account) {
        log.debug("Validating daily transfer limit.");
        var transactions = repository.findAllByAccountNumberAndCreatedAt(account, LocalDate.now());
        if (transactions != null && transactions.size() >= DAILY_TRANSFER_LIMIT) {
            throw new TransferException("limit_exceeded");
        }
    }

    private BigDecimal getExchangeRate(final String base, final String quote) {
        var exchangeRateResponse = exchangeClient.getExchangeRate(base, quote);
        if (exchangeRateResponse.isEmpty()) {
            return BigDecimal.ZERO;
        }
        return exchangeRateResponse.get(0).rate();
    }

    private record TransferAccounts(Account origin, Account destination) {
    }
}
