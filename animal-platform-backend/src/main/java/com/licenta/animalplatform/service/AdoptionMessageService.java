package com.licenta.animalplatform.service;

import com.licenta.animalplatform.model.AdoptionMessage;
import com.licenta.animalplatform.repository.AdoptionMessageRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class AdoptionMessageService {

    @Autowired
    private AdoptionMessageRepository messageRepository;

    public AdoptionMessage sendMessage(AdoptionMessage message) {
        return messageRepository.save(message);
    }

    public List<AdoptionMessage> getMessagesByAdoption(Long adoptionId) {
        return messageRepository.findByAdoptionIdOrderBySentAtAsc(adoptionId);
    }

    public List<AdoptionMessage> getMessagesBySender(Integer senderId) {
        return messageRepository.findBySenderIdOrderBySentAtDesc(senderId);
    }

    public Optional<AdoptionMessage> getMessageById(Long id) {
        return messageRepository.findById(id);
    }

    public void markAsRead(Long messageId) {
        Optional<AdoptionMessage> message = messageRepository.findById(messageId);
        message.ifPresent(msg -> {
            msg.setIsRead(true);
            messageRepository.save(msg);
        });
    }

    public void markAllAsRead(Long adoptionId) {
        List<AdoptionMessage> messages = messageRepository.findByAdoptionIdOrderBySentAtAsc(adoptionId);
        messages.forEach(msg -> {
            msg.setIsRead(true);
            messageRepository.save(msg);
        });
    }
}
