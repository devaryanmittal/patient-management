package com.pm.billing_service.scheduler;

import com.pm.billing_service.enums.OutboxStatus;
import com.pm.billing_service.model.OutboxEvent;
import com.pm.billing_service.repository.OutboxRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Component
public class OutboxPublisher {

    private static final Logger log =
            LoggerFactory.getLogger(OutboxPublisher.class);

    private static final int MAX_ATTEMPTS = 5;

    private final OutboxRepository outboxRepository;

    private final KafkaTemplate<Object, Object> kafkaTemplate;

    public OutboxPublisher(
            OutboxRepository outboxRepository,
            KafkaTemplate<Object, Object> kafkaTemplate) {

        this.outboxRepository = outboxRepository;
        this.kafkaTemplate = kafkaTemplate;
    }

    @Scheduled(fixedDelay = 5000)
    public void publishPendingEvents() {

        List<OutboxEvent> events = outboxRepository
                .findTop50ByStatusOrderByCreatedAtAsc(
                        OutboxStatus.PENDING
                );

        for (OutboxEvent event : events) {

            try {

                kafkaTemplate.send(
                        event.getTopic(),
                        event.getAggregateId().toString(),
                        event.getPayload().getBytes(
                                StandardCharsets.UTF_8
                        )
                ).get(10, TimeUnit.SECONDS);

                event.setStatus(OutboxStatus.PUBLISHED);
                event.setPublishedAt(Instant.now());

            } catch (InterruptedException ex) {

                Thread.currentThread().interrupt();
                return;

            } catch (ExecutionException | TimeoutException
                     | RuntimeException ex) {

                handlePublishFailure(event, ex);
            }

            outboxRepository.save(event);

            if (event.getStatus() == OutboxStatus.PUBLISHED) {

                log.info(
                        "Event published successfully: {}",
                        event.getId()
                );
            }
        }
    }

    private void handlePublishFailure(
            OutboxEvent event,
            Exception exception) {

        event.setRetryCount(event.getRetryCount() + 1);

        log.warn(
                "Failed to publish event: {}, attempt: {}",
                event.getId(),
                event.getRetryCount(),
                exception
        );

        if (event.getRetryCount() >= MAX_ATTEMPTS) {

            event.setStatus(OutboxStatus.FAILED);

            log.error(
                    "Maximum attempts exhausted for event: {}",
                    event.getId()
            );
        }
    }
}