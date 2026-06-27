package com.licenta.animalplatform.service;

import com.licenta.animalplatform.model.AdoptionMessage;
import com.licenta.animalplatform.repository.AdoptionMessageRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * verifica operatiile serviciului care gestioneaza mesajele unei adoptii
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("AdoptionMessageService Unit Tests")
class AdoptionMessageServiceTest {

    @Mock
    private AdoptionMessageRepository messageRepository;

    @InjectMocks
    private AdoptionMessageService adoptionMessageService;

    private AdoptionMessage msg1;
    private AdoptionMessage msg2;

    /**
     * pregateste obiectele simulate si datele curate folosite inaintea fiecarui test
     */
    @BeforeEach
    void setUp() {
        msg1 = new AdoptionMessage();
        msg1.setId(1L);
        msg1.setAdoptionId(10L);
        msg1.setSenderId(100);
        msg1.setMessage("Buna ziua, sunt interesat de adoptie.");
        msg1.setIsRead(false);
        msg1.setSentAt(LocalDateTime.now().minusHours(2));

        msg2 = new AdoptionMessage();
        msg2.setId(2L);
        msg2.setAdoptionId(10L);
        msg2.setSenderId(200);
        msg2.setMessage("Va multumim pentru interes!");
        msg2.setIsRead(false);
        msg2.setSentAt(LocalDateTime.now().minusHours(1));
    }


    /**
     * verifica metoda {@code sendMessage} atunci cand mesajul este salvat
     */
    @Test
    @DisplayName("sendMessage - salveaza mesajul")
    void sendMessage_SavesMessage() {
        when(messageRepository.save(msg1)).thenReturn(msg1);

        AdoptionMessage result = adoptionMessageService.sendMessage(msg1);

        assertThat(result).isNotNull();
        assertThat(result.getMessage()).isEqualTo("Buna ziua, sunt interesat de adoptie.");
        verify(messageRepository, times(1)).save(msg1);
    }


    /**
     * verifica metoda {@code getMessagesByAdoption} atunci cand mesajele sunt intoarse in ordinea corecta
     */
    @Test
    @DisplayName("getMessagesByAdoption - returneaza mesajele in ordine cronologica")
    void getMessagesByAdoption_ReturnsOrderedMessages() {
        when(messageRepository.findByAdoptionIdOrderBySentAtAsc(10L))
                .thenReturn(Arrays.asList(msg1, msg2));

        List<AdoptionMessage> result = adoptionMessageService.getMessagesByAdoption(10L);

        assertThat(result).hasSize(2);
        assertThat(result.get(0).getSentAt()).isBefore(result.get(1).getSentAt());
    }

    /**
     * verifica metoda {@code getMessagesByAdoption} atunci cand nu exista mesaje si rezultatul ramane gol
     */
    @Test
    @DisplayName("getMessagesByAdoption - adoptie fara mesaje returneaza lista goala")
    void getMessagesByAdoption_NoMessages_ReturnsEmpty() {
        when(messageRepository.findByAdoptionIdOrderBySentAtAsc(999L)).thenReturn(List.of());

        List<AdoptionMessage> result = adoptionMessageService.getMessagesByAdoption(999L);

        assertThat(result).isEmpty();
    }


    /**
     * verifica metoda {@code getMessagesBySender} atunci cand mesajele potrivite sunt intoarse
     */
    @Test
    @DisplayName("getMessagesBySender - filtreaza dupa senderId")
    void getMessagesBySender_ReturnsMessages() {
        when(messageRepository.findBySenderIdOrderBySentAtDesc(100))
                .thenReturn(List.of(msg1));

        List<AdoptionMessage> result = adoptionMessageService.getMessagesBySender(100);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getSenderId()).isEqualTo(100);
    }


    /**
     * verifica metoda {@code getMessageById} atunci cand mesajul exista
     */
    @Test
    @DisplayName("getMessageById - gaseste mesajul")
    void getMessageById_Found() {
        when(messageRepository.findById(1L)).thenReturn(Optional.of(msg1));

        Optional<AdoptionMessage> result = adoptionMessageService.getMessageById(1L);

        assertThat(result).isPresent();
        assertThat(result.get().getId()).isEqualTo(1L);
    }

    /**
     * verifica metoda {@code getMessageById} atunci cand mesajul nu exista
     */
    @Test
    @DisplayName("getMessageById - ID inexistent returneaza empty")
    void getMessageById_NotFound() {
        when(messageRepository.findById(999L)).thenReturn(Optional.empty());

        Optional<AdoptionMessage> result = adoptionMessageService.getMessageById(999L);

        assertThat(result).isEmpty();
    }


    /**
     * verifica metoda {@code markAsRead} atunci cand mesajul exista si este marcat drept citit
     */
    @Test
    @DisplayName("markAsRead - marcheaza mesajul ca citit")
    void markAsRead_ExistingMessage_MarksRead() {
        when(messageRepository.findById(1L)).thenReturn(Optional.of(msg1));
        when(messageRepository.save(any(AdoptionMessage.class))).thenAnswer(inv -> inv.getArgument(0));

        adoptionMessageService.markAsRead(1L);

        assertThat(msg1.getIsRead()).isTrue();
        verify(messageRepository).save(msg1);
    }

    /**
     * verifica metoda {@code markAsRead} atunci cand mesajul nu exista, fara a produce o exceptie inutila
     */
    @Test
    @DisplayName("markAsRead - ID inexistent nu arunca exceptie")
    void markAsRead_NonExistingMessage_DoesNotThrow() {
        when(messageRepository.findById(999L)).thenReturn(Optional.empty());

        adoptionMessageService.markAsRead(999L);

        verify(messageRepository, never()).save(any());
    }


    /**
     * verifica metoda {@code markAllAsRead} atunci cand toate mesajele sunt marcate drept citite
     */
    @Test
    @DisplayName("markAllAsRead - marcheaza toate mesajele adoptiei ca citite")
    void markAllAsRead_MarksAllMessagesRead() {
        msg1.setIsRead(false);
        msg2.setIsRead(false);
        when(messageRepository.findByAdoptionIdOrderBySentAtAsc(10L))
                .thenReturn(Arrays.asList(msg1, msg2));

        adoptionMessageService.markAllAsRead(10L);

        verify(messageRepository, times(2)).save(any(AdoptionMessage.class));
    }

    /**
     * verifica metoda {@code markAllAsRead} atunci cand toate mesajele au deja starea de citire
     */
    @Test
    @DisplayName("markAllAsRead - dupa apel toate mesajele sunt citite")
    void markAllAsRead_AllMessagesAreRead() {
        msg1.setIsRead(false);
        msg2.setIsRead(false);
        when(messageRepository.findByAdoptionIdOrderBySentAtAsc(10L))
                .thenReturn(Arrays.asList(msg1, msg2));
        when(messageRepository.save(any(AdoptionMessage.class))).thenAnswer(inv -> {
            AdoptionMessage m = inv.getArgument(0);
            m.setIsRead(true);
            return m;
        });

        adoptionMessageService.markAllAsRead(10L);

        assertThat(msg1.getIsRead()).isTrue();
        assertThat(msg2.getIsRead()).isTrue();
    }
}
