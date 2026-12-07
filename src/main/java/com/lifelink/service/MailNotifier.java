package com.lifelink.service;

import com.lifelink.config.AppProperties;
import com.lifelink.model.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

/**
 * Best-effort transactional email sender. When mail is disabled (local dev),
 * the message is logged instead so flows remain testable without SMTP.
 */
@Component
public class MailNotifier {

    private static final Logger log = LoggerFactory.getLogger(MailNotifier.class);

    private final JavaMailSender mailSender;
    private final AppProperties properties;

    public MailNotifier(JavaMailSender mailSender, AppProperties properties) {
        this.mailSender = mailSender;
        this.properties = properties;
    }

    public void send(String to, String subject, String body) {
        if (!properties.notifications().mailEnabled()) {
            log.info("Mail disabled. Would send to {}: [{}] {}", to, subject, body);
            return;
        }
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(properties.notifications().fromAddress());
            message.setTo(to);
            message.setSubject(subject);
            message.setText(body);
            mailSender.send(message);
        } catch (MailException ex) {
            log.warn("Failed to send mail to {}: {}", to, ex.getMessage());
        }
    }

    public void sendMatchProposal(User donor, String hospitalEmail, String bloodType, Double distanceKm) {
        send(donor.getEmail(), "LifeLink: you have a new blood donation match",
                """
                A hospital near you needs blood (%s).
                Distance: %s km. Log in to LifeLink to accept or decline.
                """
                        .formatted(bloodType,
                                distanceKm == null ? "?" : String.format("%.1f", distanceKm)));
    }
}
