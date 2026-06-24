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
 * coordonează în timp real trimiterea, editarea și ștergerea mesajelor din chat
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
     * validează și salvează mesajul, apoi îl transmite către destinatar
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
     * actualizează conținutul unui mesaj și anunță participanții conversației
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
     * șterge mesajul și notifică participanții conversației în timp real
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
     * publică evenimentul de modificare a mesajului către participanții conversației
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
     * anunță intrarea unui utilizator în conversație
     */
    @MessageMapping("/chat.join")
    @SendTo("/topic/public")
    public ChatMessage joinChat(@Payload ChatMessage message) {
        return message;
    }

    /**
     * trimite unui utilizator conectat o actualizare punctuală prin WebSocket
     */
    public void notifyUser(Integer userId, ChatMessage message) {
        messagingTemplate.convertAndSendToUser(
            String.valueOf(userId),
            "/queue/notifications",
            message
        );
    }

    /**
     * identifică și întoarce utilizatorul autentificat în cererea curentă
     */
    private User getCurrentUser(Principal principal) {
        if (principal == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication required");
        }

        return userRepository.findByEmail(principal.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authenticated user not found"));
    }

    /**
     * completează datele expeditorului din contul autentificat, fără a avea încredere în valorile trimise de client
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
     * alege numele afișat în conversație din datele disponibile în profil
     */
    private String getDisplayName(User user) {
        String fullName = ((user.getFirstName() != null ? user.getFirstName() : "") + " "
                + (user.getLastName() != null ? user.getLastName() : "")).trim();
        return fullName.isBlank() ? user.getUsername() : fullName;
    }
}
