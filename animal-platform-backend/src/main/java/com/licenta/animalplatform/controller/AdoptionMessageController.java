package com.licenta.animalplatform.controller;

import com.licenta.animalplatform.model.AdoptionMessage;
import com.licenta.animalplatform.service.AdoptionMessageService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * gestioneaza prin REST mesajele asociate unei cereri de adoptie
 */
@RestController
@RequestMapping("/api/adoption-messages")
public class AdoptionMessageController {

    @Autowired
    private AdoptionMessageService messageService;

    /**
     * valideaza si salveaza mesajul trimis intr-o conversatie de adoptie
     *
     * @param message datele mesajului trimis intre solicitant si administrator
     * @return mesajul salvat, cu identificatorul generat si data trimiterii
     */
    @PostMapping
    public ResponseEntity<AdoptionMessage> sendMessage(@RequestBody AdoptionMessage message) {
        AdoptionMessage sent = messageService.sendMessage(message);
        return ResponseEntity.status(HttpStatus.CREATED).body(sent);
    }

    /**
     * intoarce mesajele schimbate pentru cererea de adoptie indicata
     *
     * @param adoptionId identificatorul cererii de adoptie pentru care se cauta conversatia
     * @return lista mesajelor asociate cererii de adoptie
     */
    @GetMapping("/adoption/{adoptionId}")
    public ResponseEntity<List<AdoptionMessage>> getMessagesByAdoption(@PathVariable Long adoptionId) {
        List<AdoptionMessage> messages = messageService.getMessagesByAdoption(adoptionId);
        return ResponseEntity.ok(messages);
    }

    /**
     * intoarce mesajele trimise de utilizatorul indicat
     *
     * @param senderId identificatorul utilizatorului care a trimis mesajele
     * @return lista mesajelor trimise de acel utilizator
     */
    @GetMapping("/sender/{senderId}")
    public ResponseEntity<List<AdoptionMessage>> getMessagesBySender(@PathVariable Integer senderId) {
        List<AdoptionMessage> messages = messageService.getMessagesBySender(senderId);
        return ResponseEntity.ok(messages);
    }

    /**
     * marcheaza mesajul indicat ca fiind citit
     *
     * @param messageId identificatorul mesajului care trebuie marcat ca citit
     * @return raspuns simplu de confirmare daca actualizarea a reusit
     */
    @PatchMapping("/{messageId}/read")
    public ResponseEntity<Void> markAsRead(@PathVariable Long messageId) {
        messageService.markAsRead(messageId);
        return ResponseEntity.ok().build();
    }

    /**
     * marcheaza drept citite toate mesajele din conversatia indicata
     *
     * @param adoptionId identificatorul cererii de adoptie pentru care se marcheaza conversatia ca citita
     * @return raspuns simplu de confirmare dupa actualizarea mesajelor
     */
    @PatchMapping("/adoption/{adoptionId}/read-all")
    public ResponseEntity<Void> markAllAsRead(@PathVariable Long adoptionId) {
        messageService.markAllAsRead(adoptionId);
        return ResponseEntity.ok().build();
    }
}
