package com.licenta.animalplatform.controller;

import com.licenta.animalplatform.model.AdoptionMessage;
import com.licenta.animalplatform.service.AdoptionMessageService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * gestionează prin REST mesajele asociate unei cereri de adopție
 */
@RestController
@RequestMapping("/api/adoption-messages")
public class AdoptionMessageController {

    @Autowired
    private AdoptionMessageService messageService;

    /**
     * validează și salvează mesajul, apoi îl transmite către destinatar
     */
    @PostMapping
    public ResponseEntity<AdoptionMessage> sendMessage(@RequestBody AdoptionMessage message) {
        AdoptionMessage sent = messageService.sendMessage(message);
        return ResponseEntity.status(HttpStatus.CREATED).body(sent);
    }

    /**
     * întoarce mesajele schimbate pentru cererea de adopție indicată
     */
    @GetMapping("/adoption/{adoptionId}")
    public ResponseEntity<List<AdoptionMessage>> getMessagesByAdoption(@PathVariable Long adoptionId) {
        List<AdoptionMessage> messages = messageService.getMessagesByAdoption(adoptionId);
        return ResponseEntity.ok(messages);
    }

    /**
     * întoarce mesajele trimise de utilizatorul indicat
     */
    @GetMapping("/sender/{senderId}")
    public ResponseEntity<List<AdoptionMessage>> getMessagesBySender(@PathVariable Integer senderId) {
        List<AdoptionMessage> messages = messageService.getMessagesBySender(senderId);
        return ResponseEntity.ok(messages);
    }

    /**
     * marchează mesajul indicat ca fiind citit
     */
    @PatchMapping("/{messageId}/read")
    public ResponseEntity<Void> markAsRead(@PathVariable Long messageId) {
        messageService.markAsRead(messageId);
        return ResponseEntity.ok().build();
    }

    /**
     * marchează drept citite toate mesajele din conversația indicată
     */
    @PatchMapping("/adoption/{adoptionId}/read-all")
    public ResponseEntity<Void> markAllAsRead(@PathVariable Long adoptionId) {
        messageService.markAllAsRead(adoptionId);
        return ResponseEntity.ok().build();
    }
}
