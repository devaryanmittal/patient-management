package com.pm.notification_service.kafka;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Value;

@Service
public class KafkaConsumer {

    private final JavaMailSender mailSender;
    private final String fromEmail;

    public KafkaConsumer(JavaMailSender mailSender, @Value("${app.mail.from}") String fromEmail) {
        this.mailSender = mailSender;
        this.fromEmail = fromEmail;
    }

    @KafkaListener(
            topics = "patient.created",
            groupId = "notification-group",
            properties = {
                    "spring.json.value.default.type=com.pm.notification_service.kafka.KafkaEvent",
                    "spring.json.use.type.headers=false"
            }
    )
        public void handlePatientEvents(KafkaEvent event) {

            if (event == null
                    || event.getPatientId() == null
                    || event.getPatientId().isBlank()
                    || event.getName() == null
                    || event.getName().isBlank()
                    || event.getEmail() == null
                    || event.getEmail().isBlank()
                    || !"PATIENT_CREATED".equalsIgnoreCase(
                    event.getEventType())) {

                throw new IllegalArgumentException(
                        "Invalid patient created event"
                );
            }

            sendEmail(
                    event.getEmail(),
                    "Welcome to Our Healthcare Network!",
                    "Hello " + event.getName()
                            + ",\n\nYour profile has been registered "
                            + "in the system successfully."
            );
    }

    @KafkaListener(
            topics = "appointment-event",
            groupId = "notification-group",
            properties = {
                    "spring.json.value.default.type=com.pm.notification_service.kafka.AppointmentEvent",
                    "spring.json.use.type.headers=false"
            }
    )
    public void handleAppointmentEvents(AppointmentEvent event) {

        if (event == null
                || event.getAppointmentId() == null
                || event.getAppointmentId().isBlank()
                || event.getPatientEmail() == null
                || event.getPatientEmail().isBlank()
                || event.getAppointmentDate() == null
                || event.getAppointmentDate().isBlank()
                || !"APPOINTMENT_CREATED".equalsIgnoreCase(
                event.getEventType())) {

            throw new IllegalArgumentException(
                    "Invalid appointment created event"
            );
        }

        sendEmail(
                event.getPatientEmail(),
                "Appointment Scheduled Successfully",
                "Hello,\n\nYour medical appointment "
                        + "has been recorded for: "
                        + event.getAppointmentDate()
        );
    }

    private void sendEmail(String toEmail,
                           String subject,
                           String messageText) {

        SimpleMailMessage message = new SimpleMailMessage();

        message.setFrom(fromEmail);
        message.setTo(toEmail);
        message.setSubject(subject);
        message.setText(messageText);

        mailSender.send(message);

        System.out.println("Notification email sent successfully");
    }
}