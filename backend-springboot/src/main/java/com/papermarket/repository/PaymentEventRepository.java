package com.papermarket.repository;

import com.papermarket.entity.PaymentEvent;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface PaymentEventRepository extends JpaRepository<PaymentEvent, UUID> {
    Optional<PaymentEvent> findByGatewayAndEventId(String gateway, String eventId);
}
