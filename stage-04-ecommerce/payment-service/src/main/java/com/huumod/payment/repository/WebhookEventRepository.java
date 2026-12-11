package com.huumod.payment.repository;

import com.huumod.payment.entity.WebhookEvent;
import com.huumod.payment.enums.PaymentProvider;
import com.huumod.payment.enums.WebhookProcessingStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface WebhookEventRepository extends JpaRepository<WebhookEvent, UUID> {

    Optional<WebhookEvent> findByProviderAndEventId(PaymentProvider provider, String eventId);

    List<WebhookEvent> findByProcessingStatus(WebhookProcessingStatus status);
}