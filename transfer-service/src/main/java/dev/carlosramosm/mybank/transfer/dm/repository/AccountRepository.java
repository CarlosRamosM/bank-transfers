package dev.carlosramosm.mybank.transfer.dm.repository;

import dev.carlosramosm.mybank.transfer.dm.model.Account;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.util.Optional;

public interface AccountRepository extends JpaRepository<Account, Integer> {

    /**
     * Search for account information by account number.
     *
     * @param number Account number.
     * @return Account information.
     */
    Optional<Account> findByNumber(final String number);

    /**
     * Search for account information by account number, acquiring a pessimistic write lock
     * that is held until the surrounding transaction ends.
     *
     * @param number Account number.
     * @return Locked account information.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Account> findForUpdateByNumber(final String number);
}
