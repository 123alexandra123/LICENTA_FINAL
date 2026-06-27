package com.licenta.animalplatform.service;

import com.licenta.animalplatform.model.AdoptionMessage;
import com.licenta.animalplatform.repository.AdoptionMessageRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

/**
 * contine operatiile de lucru cu mesajele din cadrul unei adoptii
 */
@Service
public class AdoptionMessageService {

    @Autowired
    private AdoptionMessageRepository messageRepository;

    /**
     * salveaza mesajul trimis in conversatia unei cereri de adoptie
     *
     * @param message mesajul care trebuie salvat
     * @return mesajul salvat in baza de date
     */
    public AdoptionMessage sendMessage(AdoptionMessage message) {
        return messageRepository.save(message);
    }

    /**
     * intoarce mesajele schimbate pentru cererea de adoptie indicata
     *
     * @param adoptionId identificatorul cererii de adoptie
     * @return lista mesajelor conversatiei, ordonata cronologic
     */
    public List<AdoptionMessage> getMessagesByAdoption(Long adoptionId) {
        return messageRepository.findByAdoptionIdOrderBySentAtAsc(adoptionId);
    }

    /**
     * intoarce mesajele trimise de utilizatorul indicat
     *
     * @param senderId identificatorul utilizatorului care a trimis mesajele
     * @return lista mesajelor trimise de utilizator, de la cele mai recente
     */
    public List<AdoptionMessage> getMessagesBySender(Integer senderId) {
        return messageRepository.findBySenderIdOrderBySentAtDesc(senderId);
    }

    /**
     * cauta un mesaj dupa identificator
     *
     * @param id identificatorul mesajului cautat
     * @return mesajul gasit, impachetat in Optional, sau Optional gol daca nu exista
     */
    public Optional<AdoptionMessage> getMessageById(Long id) {
        return messageRepository.findById(id);
    }

    /**
     * marcheaza mesajul indicat ca fiind citit
     *
     * @param messageId identificatorul mesajului care trebuie marcat ca citit
     */
    public void markAsRead(Long messageId) {
        Optional<AdoptionMessage> message = messageRepository.findById(messageId);
        message.ifPresent(msg -> {
            msg.setIsRead(true);
            messageRepository.save(msg);
        });
    }

    /**
     * marcheaza drept citite toate mesajele din conversatia indicata
     *
     * @param adoptionId identificatorul cererii de adoptie pentru care se marcheaza mesajele
     */
    public void markAllAsRead(Long adoptionId) {
        List<AdoptionMessage> messages = messageRepository.findByAdoptionIdOrderBySentAtAsc(adoptionId);
        messages.forEach(msg -> {
            msg.setIsRead(true);
            messageRepository.save(msg);
        });
    }
}
