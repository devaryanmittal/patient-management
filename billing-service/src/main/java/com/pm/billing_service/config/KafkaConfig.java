package com.pm.billing_service.config;

import com.pm.billing_service.kafka.KafkaEvent;

import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.serialization.ByteArraySerializer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.pm.billing_service.kafka.PatientStatusChangedEvent;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.serializer.DelegatingByTypeSerializer;
import org.springframework.kafka.support.serializer.JsonSerializer;

import org.springframework.util.backoff.FixedBackOff;

import java.util.Map;

@Configuration
public class KafkaConfig {

    private static final Logger log =
            LoggerFactory.getLogger(KafkaConfig.class);

    private static final String DLT_TOPIC =
            "patient.created.billing.DLT";

    private static final String STATUS_DLT_TOPIC =
            "patient.status.changed.billing.DLT";

    @Bean
    public NewTopic billingDeadLetterTopic() {

        return TopicBuilder.name(DLT_TOPIC)
                .partitions(1)
                .replicas(1)
                .build();
    }

    @Bean
    public DefaultErrorHandler kafkaErrorHandler(
            KafkaTemplate<Object, Object> kafkaTemplate) {

        DeadLetterPublishingRecoverer recoverer =
                new DeadLetterPublishingRecoverer(
                        kafkaTemplate,
                        (record, exception) -> {
                            log.error(
                                    "Sending failed event to DLT. Topic: {}, Offset: {}",
                                    record.topic(),
                                    record.offset(),
                                    exception
                            );

                            String destinationTopic = switch (record.topic()) {

                                case "patient.status.changed" -> STATUS_DLT_TOPIC;

                                default -> DLT_TOPIC;
                            };

                            return new TopicPartition(destinationTopic, -1);
                        }
                );

        recoverer.setFailIfSendResultIsError(true);

        FixedBackOff backOff = new FixedBackOff(2000L, 3L);

        DefaultErrorHandler errorHandler =
                new DefaultErrorHandler(recoverer, backOff);

        errorHandler.addNotRetryableExceptions(
                IllegalArgumentException.class
        );

        errorHandler.setRetryListeners(
                (record, exception, deliveryAttempt) ->
                        log.warn(
                                "Processing failed. Attempt: {}, Topic: {}, Offset: {}",
                                deliveryAttempt,
                                record.topic(),
                                record.offset()
                        )
        );

        return errorHandler;
    }

    public static class BillingValueSerializer
            extends DelegatingByTypeSerializer {

        public BillingValueSerializer() {

            super(Map.of(
                    byte[].class,
                    new ByteArraySerializer(),

                    KafkaEvent.class,
                    new JsonSerializer<KafkaEvent>(),

                    PatientStatusChangedEvent.class,
                    new JsonSerializer<PatientStatusChangedEvent>()
            ));
        }
    }

    @Bean
    public NewTopic patientStatusDeadLetterTopic() {

        return TopicBuilder.name(STATUS_DLT_TOPIC)
                .partitions(1)
                .replicas(1)
                .build();
    }
}