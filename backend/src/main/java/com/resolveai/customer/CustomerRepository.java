package com.resolveai.customer;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface CustomerRepository extends JpaRepository<Customer, UUID> {

    Optional<Customer> findByOrganizationIdAndEmailIgnoreCase(UUID organizationId, String email);
}
