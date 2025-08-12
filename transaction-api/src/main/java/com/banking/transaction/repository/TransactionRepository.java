package com.banking.transaction.repository;

import com.banking.common.enums.Currency;
import com.banking.common.model.Transaction;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.time.ZonedDateTime;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface TransactionRepository extends JpaRepository<Transaction, UUID> {

    @Query("SELECT t FROM Transaction t WHERE " +
            "((t.fromAccountId = :accountId OR t.toAccountId = :accountId)) " +
            "AND (:startDate IS NULL OR t.transactionDate >= :startDate) " +
            "AND (:endDate IS NULL OR t.transactionDate <= :endDate) " +
            "ORDER BY t.transactionDate DESC")
    Page<Transaction> findTransactionsByAccountId(
            @Param("accountId") UUID accountId,
            @Param("startDate") ZonedDateTime startDate,
            @Param("endDate") ZonedDateTime endDate,
            Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT t FROM Transaction t WHERE t.id = :id")
    Optional<Transaction> findByIdForUpdate(@Param("id") UUID id);

    @Query("SELECT SUM(t.amount) FROM Transaction t " +
            "WHERE t.fromAccountId = :accountId " +
            "AND t.currency = :currency " +  // IMPORTANT: Filter by currency
            "AND t.transactionDate >= :startDate " +
            "AND t.status = 'SUCCESS'")
    BigDecimal sumAmountsForAccountToday(
            @Param("accountId") UUID accountId,
            @Param("currency") Currency currency,  // Filter by currency
            @Param("startDate") ZonedDateTime startDate);

    @Query("SELECT COUNT(t) FROM Transaction t " +
            "WHERE t.fromAccountId = :accountId " +
            "AND t.transactionDate >= :since")
    long countRecentTransfers(@Param("accountId") UUID accountId, @Param("since") ZonedDateTime since);
}