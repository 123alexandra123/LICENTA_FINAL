package com.licenta.animalplatform.service;

import com.licenta.animalplatform.dto.ContactRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

/**
 * verifica trimiterea mesajului principal si a confirmarii din formularul de contact
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("ContactService Unit Tests")
class ContactServiceTest {

    @Mock
    private JavaMailSender mailSender;

    private ContactService contactService;
    private ContactRequest request;

    /**
     * pregateste obiectele simulate si datele curate folosite inaintea fiecarui test
     */
    @BeforeEach
    void setUp() {
        contactService = new ContactService(
                mailSender,
                "info.animalcareprogram@gmail.com",
                "support@animalcare.local"
        );

        request = new ContactRequest();
        request.setName("Simona");
        request.setEmail("simona@example.com");
        request.setSubject("Need help");
        request.setMessage("I would like more information about adoption.");
    }

    /**
     * verifica metoda {@code sendContactMessage} atunci cand sunt trimise atat mesajul de suport, cat si confirmarea
     */
    @Test
    @DisplayName("sendContactMessage - trimite mesajul catre support si confirmarea catre utilizator")
    void sendContactMessage_SendsSupportAndConfirmationEmails() {
        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);

        contactService.sendContactMessage(request);

        verify(mailSender, times(2)).send(captor.capture());
        List<SimpleMailMessage> sentMessages = captor.getAllValues();

        SimpleMailMessage supportMail = sentMessages.get(0);
        assertThat(supportMail.getTo()).containsExactly("support@animalcare.local");
        assertThat(supportMail.getReplyTo()).isEqualTo("simona@example.com");
        assertThat(supportMail.getSubject()).contains("Need help");
        assertThat(supportMail.getText()).contains("Simona").contains("simona@example.com");

        SimpleMailMessage confirmationMail = sentMessages.get(1);
        assertThat(confirmationMail.getTo()).containsExactly("simona@example.com");
        assertThat(confirmationMail.getSubject()).contains("We received your message");
        assertThat(confirmationMail.getText()).contains("Hello Simona");
    }

    /**
     * verifica metoda {@code sendContactMessage} atunci cand confirmarea esueaza fara a pierde mesajul principal
     */
    @Test
    @DisplayName("sendContactMessage - nu esueaza daca pica doar emailul de confirmare")
    void sendContactMessage_ConfirmationFailure_DoesNotThrow() {
        doNothing()
                .doThrow(new MailSendException("confirmation failed"))
                .when(mailSender)
                .send(any(SimpleMailMessage.class));

        assertThatCode(() -> contactService.sendContactMessage(request))
                .doesNotThrowAnyException();

        verify(mailSender, times(2)).send(any(SimpleMailMessage.class));
    }

    /**
     * verifica metoda {@code sendContactMessage} atunci cand mesajul principal nu poate fi livrat
     */
    @Test
    @DisplayName("sendContactMessage - arunca exceptie daca pica emailul principal")
    void sendContactMessage_SupportFailure_ThrowsContactDeliveryException() {
        doThrow(new MailSendException("support failed"))
                .when(mailSender)
                .send(any(SimpleMailMessage.class));

        assertThatThrownBy(() -> contactService.sendContactMessage(request))
                .isInstanceOf(ContactDeliveryException.class)
                .hasMessage("Failed to deliver contact message");

        verify(mailSender, times(1)).send(any(SimpleMailMessage.class));
    }
}
