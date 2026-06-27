package com.licenta.animalplatform.controller;

import com.licenta.animalplatform.model.ChatMessage;
import com.licenta.animalplatform.model.User;
import com.licenta.animalplatform.repository.UserRepository;
import com.licenta.animalplatform.service.AuthenticatedUserService;
import com.licenta.animalplatform.service.ChatMessageService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

/**
 * ofera acces REST la conversatiile dintre utilizatori si medicii veterinari
 */
@RestController
@RequestMapping("/api/chat")
public class ChatMessageController {

    @Autowired
    private ChatMessageService chatMessageService;

    @Autowired
    private SimpMessagingTemplate messagingTemplate;

    @Autowired
    private AuthenticatedUserService authenticatedUserService;

    @Autowired
    private UserRepository userRepository;

    /**
     * valideaza expeditorul, salveaza mesajul si il transmite in timp real catre participantii conversatiei
     *
     * @param message mesajul trimis din frontend, cu destinatarul, tipul conversatiei si textul introdus
     * @return mesajul salvat, completat cu datele reale ale expeditorului autentificat
     */
    @PostMapping("/send")
    public ResponseEntity<ChatMessage> sendMessage(@RequestBody ChatMessage message) {
        User currentUser = authenticatedUserService.getCurrentUser();
        if (!currentUser.getId().equals(message.getSenderId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Invalid sender");
        }
        applySenderFromAuthenticatedUser(message, currentUser);
        ChatMessage savedMessage = chatMessageService.sendMessage(message);
        broadcastMessage(savedMessage);
        return ResponseEntity.ok(savedMessage);
    }

    /**
     * intoarce, in ordine cronologica, conversatia dintre doi utilizatori
     *
     * @param user1 identificatorul primului utilizator din conversatie
     * @param user2 identificatorul celui de-al doilea utilizator din conversatie
     * @return lista mesajelor schimbate intre cei doi utilizatori
     */
    @GetMapping("/conversation")
    public ResponseEntity<List<ChatMessage>> getConversation(
            @RequestParam Integer user1,
            @RequestParam Integer user2) {
        User currentUser = authenticatedUserService.getCurrentUser();
        if (!authenticatedUserService.isAdmin(currentUser)
                && !currentUser.getId().equals(user1)
                && !currentUser.getId().equals(user2)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied");
        }
        List<ChatMessage> messages = chatMessageService.getConversation(user1, user2);
        return ResponseEntity.ok(messages);
    }

    /**
     * intoarce toate mesajele in care este implicat utilizatorul indicat
     *
     * @param userId identificatorul utilizatorului pentru care se cauta mesajele
     * @return lista mesajelor trimise sau primite de utilizator
     */
    @GetMapping("/user/{userId}")
    public ResponseEntity<List<ChatMessage>> getAllMessagesForUser(@PathVariable Integer userId) {
        authenticatedUserService.requireSelfOrAdmin(userId);
        List<ChatMessage> messages = chatMessageService.getAllMessagesForUser(userId);
        return ResponseEntity.ok(messages);
    }

    /**
     * intoarce mesajele care nu au fost inca citite de utilizator
     *
     * @param userId identificatorul utilizatorului pentru care se cauta mesajele necitite
     * @return lista mesajelor necitite ale utilizatorului
     */
    @GetMapping("/unread/{userId}")
    public ResponseEntity<List<ChatMessage>> getUnreadMessages(@PathVariable Integer userId) {
        authenticatedUserService.requireSelfOrAdmin(userId);
        List<ChatMessage> messages = chatMessageService.getUnreadMessages(userId);
        return ResponseEntity.ok(messages);
    }

    /**
     * intoarce mesajele utilizatorului care apartin tipului de conversatie cerut
     *
     * @param userId identificatorul utilizatorului pentru care se filtreaza mesajele
     * @param chatType tipul conversatiei, de exemplu mesaj general sau conversatie cu medic veterinar
     * @return lista mesajelor care apartin tipului cerut
     */
    @GetMapping("/type")
    public ResponseEntity<List<ChatMessage>> getMessagesByType(
            @RequestParam Integer userId,
            @RequestParam String chatType) {
        authenticatedUserService.requireSelfOrAdmin(userId);
        ChatMessage.ChatType type = ChatMessage.ChatType.valueOf(chatType);
        List<ChatMessage> messages = chatMessageService.getMessagesByType(userId, type);
        return ResponseEntity.ok(messages);
    }

    /**
     * marcheaza mesajul indicat ca fiind citit pentru utilizatorul autentificat
     *
     * @param messageId identificatorul mesajului care trebuie marcat ca citit
     * @return raspuns simplu de confirmare dupa actualizare
     */
    @PatchMapping("/{messageId}/read")
    public ResponseEntity<Void> markAsRead(@PathVariable Long messageId) {
        User currentUser = authenticatedUserService.getCurrentUser();
        chatMessageService.markAsRead(messageId, currentUser.getId(), authenticatedUserService.isAdmin(currentUser));
        return ResponseEntity.ok().build();
    }

    /**
     * schimba textul unui mesaj existent, daca utilizatorul autentificat are dreptul sa il modifice
     *
     * @param messageId identificatorul mesajului care trebuie modificat
     * @param requesterId identificatorul trimis din frontend pentru compatibilitate cu cererea
     * @param payload datele trimise pentru modificare, in special noul text al mesajului
     * @return mesajul actualizat
     */
    @PatchMapping("/{messageId}")
    public ResponseEntity<ChatMessage> updateMessage(
            @PathVariable Long messageId,
            @RequestParam Integer requesterId,
            @RequestBody Map<String, String> payload) {
        User currentUser = authenticatedUserService.getCurrentUser();
        ChatMessage updatedMessage = chatMessageService.updateMessage(messageId, currentUser.getId(), payload.get("message"));
        return ResponseEntity.ok(updatedMessage);
    }

    /**
     * sterge mesajul indicat daca utilizatorul autentificat are dreptul sa faca aceasta actiune
     *
     * @param messageId identificatorul mesajului care trebuie sters
     * @param requesterId identificatorul trimis din frontend pentru compatibilitate cu cererea
     * @return raspuns fara continut dupa stergerea mesajului
     */
    @DeleteMapping("/{messageId}")
    public ResponseEntity<Void> deleteMessage(
            @PathVariable Long messageId,
            @RequestParam Integer requesterId) {
        User currentUser = authenticatedUserService.getCurrentUser();
        chatMessageService.deleteMessage(messageId, currentUser.getId());
        return ResponseEntity.noContent().build();
    }

    /**
     * marcheaza drept citite toate mesajele din conversatia indicata pentru destinatar
     *
     * @param senderId identificatorul utilizatorului care a trimis mesajele
     * @param receiverId identificatorul utilizatorului care primeste mesajele si le marcheaza ca citite
     * @return raspuns simplu de confirmare dupa actualizarea conversatiei
     */
    @PatchMapping("/read-all")
    public ResponseEntity<Void> markAllAsRead(
            @RequestParam Integer senderId,
            @RequestParam Integer receiverId) {
        authenticatedUserService.requireSelfOrAdmin(receiverId);
        chatMessageService.markAllAsRead(senderId, receiverId);
        return ResponseEntity.ok().build();
    }

    /**
     * construieste lista persoanelor cu care utilizatorul a purtat conversatii
     *
     * @param userId identificatorul utilizatorului pentru care se cauta partenerii de conversatie
     * @return lista partenerilor de conversatie, impreuna cu informatii utile pentru afisare
     */
    @GetMapping("/partners/{userId}")
    public ResponseEntity<List<Map<String, Object>>> getConversationPartners(@PathVariable Integer userId) {
        authenticatedUserService.requireSelfOrAdmin(userId);
        List<Map<String, Object>> partners = chatMessageService.getConversationPartners(userId);
        return ResponseEntity.ok(partners);
    }

    /**
     * publica mesajul pe canalele WebSocket ale expeditorului si destinatarului
     *
     * @param message mesajul salvat care trebuie transmis in timp real catre participanti
     */
    private void broadcastMessage(ChatMessage message) {
        messagingTemplate.convertAndSend("/queue/messages/" + message.getReceiverId(), message);
        messagingTemplate.convertAndSend("/queue/messages/" + message.getSenderId(), message);
    }

    /**
     * pune in mesaj datele utilizatorului autentificat, ca expeditorul sa nu poata fi falsificat din frontend
     *
     * @param message mesajul care urmeaza sa fie completat cu datele reale ale expeditorului
     * @param currentUser utilizatorul autentificat care trimite mesajul
     */
    private void applySenderFromAuthenticatedUser(ChatMessage message, User currentUser) {
        message.setSenderId(currentUser.getId());
        message.setSenderName(getDisplayName(currentUser));
        message.setSenderRole(currentUser.getRole());

        userRepository.findById(message.getReceiverId()).ifPresent(receiver -> {
            message.setReceiverName(getDisplayName(receiver));
            message.setReceiverRole(receiver.getRole());
        });
    }

    /**
     * alege numele afisat in conversatie din datele disponibile in profil
     *
     * @param user utilizatorul pentru care se construieste numele afisat
     * @return prenumele si numele daca exista, altfel username-ul contului
     */
    private String getDisplayName(User user) {
        String fullName = ((user.getFirstName() != null ? user.getFirstName() : "") + " "
                + (user.getLastName() != null ? user.getLastName() : "")).trim();
        return fullName.isBlank() ? user.getUsername() : fullName;
    }
}
