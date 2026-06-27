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
 * preia mesajele trimise din formularul de contact si le transmite serviciului de e-mail
 */
@RestController
@RequestMapping("/api/contact")
public class ContactController {

    private final ContactService contactService;

    /**
     * construieste controllerul de contact si primeste serviciul care trimite mesajele pe e-mail
     *
     * @param contactService serviciul care se ocupa de expedierea mesajelor de contact
     */
    public ContactController(ContactService contactService) {
        this.contactService = contactService;
    }

    /**
     * valideaza si expediaza mesajul completat in pagina de contact
     *
     * @param request datele completate in formularul de contact
     * @return mesaj de confirmare daca e-mailul a fost trimis, sau mesaj de eroare daca expedierea nu reuseste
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
