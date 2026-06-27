package com.licenta.animalplatform.controller;

import com.licenta.animalplatform.model.ChatMessage;
import com.licenta.animalplatform.model.User;
import com.licenta.animalplatform.repository.UserRepository;
import com.licenta.animalplatform.service.ChatMessageService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.handler.annotation.SendTo;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;
import org.springframework.web.server.ResponseStatusException;

import java.security.Principal;
import java.util.HashMap;
import java.util.Map;

/**
 * coordoneaza in timp real trimiterea, editarea si stergerea mesajelor din chat
 */
@Controller
public class WebSocketChatController {
    private static final Logger log = LoggerFactory.getLogger(WebSocketChatController.class);

    @Autowired
    private ChatMessageService chatMessageService;

    @Autowired
    private SimpMessagingTemplate messagingTemplate;

    @Autowired
    private UserRepository userRepository;

    /**
     * valideaza expeditorul, salveaza mesajul si il transmite prin WebSocket catre participanti
     *
     * @param message mesajul trimis de frontend prin canalul WebSocket
     * @param principal utilizatorul autentificat asociat conexiunii WebSocket
     */
    @MessageMapping("/chat.send")
    public void sendMessage(@Payload ChatMessage message, Principal principal) {
        User currentUser = getCurrentUser(principal);
        if (!currentUser.getId().equals(message.getSenderId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Invalid sender");
        }

        applySenderFromAuthenticatedUser(message, currentUser);


        ChatMessage savedMessage = chatMessageService.sendMessage(message);


        String receiverDestination = "/queue/messages/" + savedMessage.getReceiverId();
        messagingTemplate.convertAndSend(receiverDestination, savedMessage);


        String senderDestination = "/queue/messages/" + savedMessage.getSenderId();
        messagingTemplate.convertAndSend(senderDestination, savedMessage);
        log.info("WebSocket chat message sent");
    }

    /**
     * actualizeaza continutul unui mesaj si anunta participantii conversatiei
     *
     * @param payload datele primite prin WebSocket, cu id-ul mesajului si textul nou
     * @param principal utilizatorul autentificat care cere modificarea
     */
    @MessageMapping("/chat.edit")
    public void editMessage(@Payload Map<String, Object> payload, Principal principal) {
        Long messageId = ((Number) payload.get("messageId")).longValue();
        Integer requesterId = getCurrentUser(principal).getId();
        String newMessage = (String) payload.get("message");

        ChatMessage updatedMessage = chatMessageService.updateMessage(messageId, requesterId, newMessage);
        sendMessageEvent("UPDATED", updatedMessage);
        log.info("WebSocket chat message edited");
    }

    /**
     * sterge mesajul si notifica participantii conversatiei in timp real
     *
     * @param payload datele primite prin WebSocket, cu id-ul mesajului care trebuie sters
     * @param principal utilizatorul autentificat care cere stergerea
     */
    @MessageMapping("/chat.delete")
    public void deleteMessage(@Payload Map<String, Object> payload, Principal principal) {
        Long messageId = ((Number) payload.get("messageId")).longValue();
        Integer requesterId = getCurrentUser(principal).getId();

        ChatMessage deletedMessage = chatMessageService.deleteMessage(messageId, requesterId);
        sendMessageEvent("DELETED", deletedMessage);
        log.info("WebSocket chat message deleted");
    }

    /**
     * publica evenimentul de modificare a mesajului catre participantii conversatiei
     *
     * @param type tipul evenimentului trimis, de exemplu updated sau deleted
     * @param message mesajul pe baza caruia se construieste evenimentul
     */
    private void sendMessageEvent(String type, ChatMessage message) {
        Map<String, Object> event = new HashMap<>();
        event.put("type", type);
        event.put("messageId", message.getId());
        event.put("senderId", message.getSenderId());
        event.put("receiverId", message.getReceiverId());

        if ("UPDATED".equals(type)) {
            event.put("message", message);
        }

        messagingTemplate.convertAndSend("/queue/messages/" + message.getReceiverId(), event);
        messagingTemplate.convertAndSend("/queue/messages/" + message.getSenderId(), event);
    }

    /**
     * anunta intrarea unui utilizator in conversatie
     *
     * @param message mesajul primit la intrarea in conversatie
     * @return acelasi mesaj, retransmis pe topicul public
     */
    @MessageMapping("/chat.join")
    @SendTo("/topic/public")
    public ChatMessage joinChat(@Payload ChatMessage message) {
        return message;
    }

    /**
     * trimite unui utilizator conectat o actualizare punctuala prin WebSocket
     *
     * @param userId identificatorul utilizatorului care trebuie notificat
     * @param message mesajul folosit ca notificare
     */
    public void notifyUser(Integer userId, ChatMessage message) {
        messagingTemplate.convertAndSendToUser(
            String.valueOf(userId),
            "/queue/notifications",
            message
        );
    }

    /**
     * identifica si intoarce utilizatorul autentificat in conexiunea WebSocket curenta
     *
     * @param principal identitatea utilizatorului atasata conexiunii WebSocket
     * @return utilizatorul autentificat gasit in baza de date
     */
    private User getCurrentUser(Principal principal) {
        if (principal == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication required");
        }

        return userRepository.findByEmail(principal.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authenticated user not found"));
    }

    /**
     * completeaza datele expeditorului din contul autentificat, fara a avea incredere in valorile trimise de client
     *
     * @param message mesajul care trebuie completat cu datele reale ale expeditorului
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
