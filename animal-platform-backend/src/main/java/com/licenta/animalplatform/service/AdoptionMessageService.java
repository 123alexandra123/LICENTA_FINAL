package com.licenta.animalplatform.service;

import com.licenta.animalplatform.model.AdoptionMessage;
import com.licenta.animalplatform.repository.AdoptionMessageRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

/**
 * conține operațiile de lucru cu mesajele din cadrul unei adopții
 */
@Service
public class AdoptionMessageService {

    @Autowired
    private AdoptionMessageRepository messageRepository;

    /**
     * validează și salvează mesajul, apoi îl transmite către destinatar
     */
    public AdoptionMessage sendMessage(AdoptionMessage message) {
        return messageRepository.save(message);
    }

    /**
     * întoarce mesajele schimbate pentru cererea de adopție indicată
     */
    public List<AdoptionMessage> getMessagesByAdoption(Long adoptionId) {
        return messageRepository.findByAdoptionIdOrderBySentAtAsc(adoptionId);
    }

    /**
     * întoarce mesajele trimise de utilizatorul indicat
     */
    public List<AdoptionMessage> getMessagesBySender(Integer senderId) {
        return messageRepository.findBySenderIdOrderBySentAtDesc(senderId);
    }

    /**
     * caută un mesaj după identificator
     */
    public Optional<AdoptionMessage> getMessageById(Long id) {
        return messageRepository.findById(id);
    }

    /**
     * marchează mesajul indicat ca fiind citit
     */
    public void markAsRead(Long messageId) {
        Optional<AdoptionMessage> message = messageRepository.findById(messageId);
        message.ifPresent(msg -> {
            msg.setIsRead(true);
            messageRepository.save(msg);
        });
    }

    /**
     * marchează drept citite toate mesajele din conversația indicată
     */
    public void markAllAsRead(Long adoptionId) {
        List<AdoptionMessage> messages = messageRepository.findByAdoptionIdOrderBySentAtAsc(adoptionId);
        messages.forEach(msg -> {
            msg.setIsRead(true);
            messageRepository.save(msg);
        });
    }
}
