package com.banking.customer.repository;

import com.banking.common.model.Customer;
import com.banking.common.enums.CustomerStatus;
import com.banking.common.enums.KycStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface CustomerRepository extends JpaRepository<Customer, UUID> {
    Optional<Customer> findByEmail(String email);

    @Query("SELECT c FROM Customer c WHERE " +
            "(:status IS NULL OR c.status = :status) AND " +
            "(:kycStatus IS NULL OR c.kycStatus = :kycStatus)")
    Page<Customer> searchCustomers(@Param("status") CustomerStatus status,
                                   @Param("kycStatus") KycStatus kycStatus,
                                   Pageable pageable);
}