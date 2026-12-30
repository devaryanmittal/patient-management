package com.pm.notification_service.config;

import com.pm.notification_service.kafka.AppointmentEvent;
import com.pm.notification_service.kafka.KafkaEvent;

import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.serialization.ByteArraySerializer;
import org.apache.kafka.common.serialization.StringSerializer;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.serializer.DelegatingByTypeSerializer;
import org.springframework.kafka.support.serializer.JsonSerializer;
import org.springframework.util.backoff.FixedBackOff;

import java.util.HashMap;
import java.util.Map;

@Configuration
public class KafkaConfig {

    private static final String PATIENT_DLT =
            "patient.created.notification.DLT";

    private static final String APPOINTMENT_DLT =
            "appointment-event.notification.DLT";

    @Value("${spring.kafka.bootstrap-servers}")
    private String bootstrapServers;

    @Bean
    public NewTopic patientDeadLetterTopic() {
        return TopicBuilder.name(PATIENT_DLT)
                .partitions(1)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic appointmentDeadLetterTopic() {
        return TopicBuilder.name(APPOINTMENT_DLT)
                .partitions(1)
                .replicas(1)
                .build();
    }

    @Bean
    public KafkaTemplate<String, Object> dltKafkaTemplate() {

        Map<String, Object> properties = new HashMap<>();

        properties.put(
                ProducerConfig.BOOTSTRAP_SERVERS_CONFIG,
                bootstrapServers
        );

        properties.put(
                ProducerConfig.ACKS_CONFIG,
                "all"
        );

        DelegatingByTypeSerializer valueSerializer =
                new DelegatingByTypeSerializer(
                        Map.of(
                                byte[].class,
                                new ByteArraySerializer(),

                                KafkaEvent.class,
                                new JsonSerializer<KafkaEvent>(),

                                AppointmentEvent.class,
                                new JsonSerializer<AppointmentEvent>()
                        )
                );

        DefaultKafkaProducerFactory<String, Object> producerFactory =
                new DefaultKafkaProducerFactory<>(
                        properties,
                        new StringSerializer(),
                        valueSerializer
                );

        return new KafkaTemplate<>(producerFactory);
    }

    @Bean
    public DefaultErrorHandler kafkaErrorHandler(
            KafkaTemplate<String, Object> dltKafkaTemplate) {

        DeadLetterPublishingRecoverer recoverer =
                new DeadLetterPublishingRecoverer(
                        dltKafkaTemplate,
                        (record, exception) -> {

                            String destinationTopic =
                                    switch (record.topic()) {

                                        case "patient.created" ->
                                                PATIENT_DLT;

                                        case "appointment-event" ->
                                                APPOINTMENT_DLT;

                                        default ->
                                                throw new IllegalArgumentException(
                                                        "Unsupported topic: "
                                                                + record.topic()
                                                );
                                    };

                            return new TopicPartition(
                                    destinationTopic, -1
                            );
                        }
                );

        recoverer.setFailIfSendResultIsError(true);

        FixedBackOff backOff = new FixedBackOff(2000L, 3L);

        DefaultErrorHandler errorHandler =
                new DefaultErrorHandler(recoverer, backOff);

        errorHandler.addNotRetryableExceptions(
                IllegalArgumentException.class
        );

        return errorHandler;
    }
}