package dev.carlosramosm.mybank.transfer.dm.repository;

import dev.carlosramosm.mybank.transfer.dm.model.Transaction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface TransactionRepository extends JpaRepository<Transaction, Integer> {

    /**
     * Search for transfers made by a specific account on the same day.
     *
     * @param accountNumber Account number to search for transactions made.
     * @param today         Day on which transfers are sought.
     * @return Transfer list.
     */
    List<Transaction> findAllByAccountNumberAndCreatedAt(final String accountNumber, final LocalDate today);
}
