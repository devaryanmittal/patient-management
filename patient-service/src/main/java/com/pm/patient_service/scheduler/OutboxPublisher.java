package com.pm.patient_service.scheduler;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.pm.patient_service.enums.OutboxStatus;
import com.pm.patient_service.model.OutboxEvent;
import com.pm.patient_service.repository.OutboxRepository;
import com.pm.patient_service.kafka.KafkaEvent;
import com.pm.patient_service.kafka.PatientStatusChangedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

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
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final ObjectMapper objectMapper;

    public OutboxPublisher(
            OutboxRepository outboxRepository,
            KafkaTemplate<String, Object> kafkaTemplate,
            ObjectMapper objectMapper) {

        this.outboxRepository = outboxRepository;
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
    }

    @Scheduled(fixedDelayString = "${outbox.poll-delay-ms:5000}")
    public void publishPendingEvents() {

        List<OutboxEvent> events = outboxRepository
                .findTop50ByStatusOrderByCreatedAtAsc(
                        OutboxStatus.PENDING
                );

        for (OutboxEvent event : events) {

            try {

                Object payload = deserializePayload(event);

                kafkaTemplate.send(
                        event.getTopic(),
                        event.getAggregateId().toString(),
                        payload
                ).get(10, TimeUnit.SECONDS);

                event.setStatus(OutboxStatus.PUBLISHED);
                event.setPublishedAt(Instant.now());

            } catch (InterruptedException ex) {

                Thread.currentThread().interrupt();
                return;

            } catch (JsonProcessingException ex) {

                event.setStatus(OutboxStatus.FAILED);

                log.error(
                        "Invalid outbox payload for event: {}",
                        event.getId()
                );

            } catch (ExecutionException | TimeoutException
                     | RuntimeException ex) {

                handlePublishFailure(event, ex);
            }

            outboxRepository.save(event);

            if (event.getStatus() == OutboxStatus.PUBLISHED) {

                log.info(
                        "Successfully published event: {}, topic: {}",
                        event.getId(),
                        event.getTopic()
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

    private Object deserializePayload(OutboxEvent event)
            throws JsonProcessingException {

        return switch (event.getEventType()) {

            case "PATIENT_CREATED", "PATIENT_UPDATED" ->
                    objectMapper.readValue(
                            event.getPayload(),
                            KafkaEvent.class
                    );

            case "PATIENT_STATUS_CHANGED" ->
                    objectMapper.readValue(
                            event.getPayload(),
                            PatientStatusChangedEvent.class
                    );

            default -> throw new IllegalArgumentException(
                    "Unsupported event type: " + event.getEventType()
            );
        };
    }
}