package com.example.demo.service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
public class SendEmailServiceImpl {

    private static final Logger LOG = LoggerFactory.getLogger(SendEmailServiceImpl.class);

    private final JavaMailSender javaMailSender;
    private final String sender;

    public SendEmailServiceImpl(JavaMailSender javaMailSender,
                                @Value("${spring.mail.username}") String sender) {
        this.javaMailSender = javaMailSender;
        this.sender = sender;
    }

    @Async
    public void sendHtmlEmailToUsers(String subject, String body, String to) {
        try {
            MimeMessage message = javaMailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "utf-8");
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(body, true);
            helper.setFrom(sender);
            // WHY: Classpath resource survives running from a packaged JAR; FileSystemResource
            // would blow up with "file not found" once the app is packaged.
            ClassPathResource img = new ClassPathResource("static/Grievance System Email Header.png");
            if (img.exists()) {
                helper.addInline("headerImage", img);
            }
            javaMailSender.send(message);
        } catch (MessagingException e) {
            // WHY: HTML email is a best-effort cosmetic path — surface the error in logs but
            // don't propagate (it would 500 the user's request). The DB row records intent.
            LOG.error("Failed to send HTML email to {}: {}", to, e.getMessage(), e);
        }
    }

    @Async
    public void sendEmailToUsers(String subject, String body, String to) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setTo(to);
            message.setSubject(subject);
            message.setText(body);
            message.setFrom(sender);
            javaMailSender.send(message);
        } catch (Exception e) {
            LOG.error("Failed to send plain email to {}: {}", to, e.getMessage(), e);
        }
    }
}
