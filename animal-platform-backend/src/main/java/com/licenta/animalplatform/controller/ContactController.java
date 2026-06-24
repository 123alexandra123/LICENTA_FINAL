package com.licenta.animalplatform.controller;

import com.licenta.animalplatform.dto.ContactRequest;
import com.licenta.animalplatform.service.ContactDeliveryException;
import com.licenta.animalplatform.service.ContactService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * preia mesajele trimise din formularul de contact și le transmite serviciului de e-mail
 */
@RestController
@RequestMapping("/api/contact")
public class ContactController {

    private final ContactService contactService;

    /**
     * construiește o instanță de ContactController și inițializează datele de care aceasta are nevoie
     */
    public ContactController(ContactService contactService) {
        this.contactService = contactService;
    }

    /**
     * validează și expediază mesajul completat în pagina de contact
     */
    @PostMapping
    public ResponseEntity<Map<String, String>> sendContactMessage(@Valid @RequestBody ContactRequest request) {
        try {
            contactService.sendContactMessage(request);
            return ResponseEntity.ok(Map.of("message", "Contact message sent successfully"));
        } catch (ContactDeliveryException ex) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(Map.of("error", "We couldn't send your message by email right now. Please try again later."));
        }
    }
}
