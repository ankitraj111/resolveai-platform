package com.resolveai.ai;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface AiFeedbackRepository extends JpaRepository<AiFeedback, UUID> {
}
