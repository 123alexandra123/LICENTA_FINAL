package com.licenta.animalplatform.service;

import com.licenta.animalplatform.dto.ContactRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * validează mesajele de contact și le trimite către adresa configurată a platformei
 */
@Service
public class ContactService {
    private static final Logger log = LoggerFactory.getLogger(ContactService.class);

    private final JavaMailSender mailSender;
    private final String fromEmail;
    private final String toEmail;

    /**
     * construiește o instanță de ContactService și inițializează datele de care aceasta are nevoie
     */
    public ContactService(
            JavaMailSender mailSender,
            @Value("${spring.mail.username}") String fromEmail,
            @Value("${app.contact.to-email}") String toEmail
    ) {
        this.mailSender = mailSender;
        this.fromEmail = fromEmail;
        this.toEmail = toEmail;
    }

    /**
     * validează și expediază mesajul completat în pagina de contact
     */
    public void sendContactMessage(ContactRequest request) {
        sendSupportMail(request);
        sendConfirmationMailBestEffort(request);
    }

    /**
     * trimite echipei platformei mesajul primit din formularul de contact
     */
    private void sendSupportMail(ContactRequest request) {
        SimpleMailMessage supportMail = new SimpleMailMessage();
        supportMail.setFrom(fromEmail);
        supportMail.setTo(toEmail);
        supportMail.setReplyTo(request.getEmail());
        supportMail.setSubject("[AnimalCare Contact Form] " + request.getSubject());
        supportMail.setText(buildBody(request));

        try {
            mailSender.send(supportMail);
        } catch (MailException ex) {
            log.error("Contact form support email failed: {}", ex.getMessage());
            throw new ContactDeliveryException("Failed to deliver contact message", ex);
        }
    }

    /**
     * încearcă să trimită expeditorului o confirmare fără a anula mesajul principal dacă această etapă eșuează
     */
    private void sendConfirmationMailBestEffort(ContactRequest request) {
        SimpleMailMessage confirmationMail = new SimpleMailMessage();
        confirmationMail.setFrom(fromEmail);
        confirmationMail.setTo(request.getEmail());
        confirmationMail.setSubject("[AnimalCare Contact Form] We received your message");
        confirmationMail.setText(buildConfirmationBody(request));

        try {
            mailSender.send(confirmationMail);
        } catch (MailException ex) {
            log.warn("Contact form confirmation email could not be sent: {}", ex.getMessage());
        }
    }

    /**
     * compune conținutul e-mailului trimis către echipa de suport
     */
    private String buildBody(ContactRequest request) {
        return "New contact form message from AnimalCare website\n\n"
                + "Name: " + request.getName() + "\n"
                + "Email: " + request.getEmail() + "\n"
                + "Subject: " + request.getSubject() + "\n\n"
                + "Message:\n"
                + request.getMessage();
    }

    /**
     * compune mesajul de confirmare primit de utilizator
     */
    private String buildConfirmationBody(ContactRequest request) {
        return "Hello " + request.getName() + ",\n\n"
                + "Thank you for contacting AnimalCare. We received your message and our team will reply soon.\n\n"
                + "Your message details:\n"
                + "Subject: " + request.getSubject() + "\n"
                + "Message: " + request.getMessage() + "\n\n"
                + "Best regards,\n"
                + "AnimalCare Team";
    }
}
