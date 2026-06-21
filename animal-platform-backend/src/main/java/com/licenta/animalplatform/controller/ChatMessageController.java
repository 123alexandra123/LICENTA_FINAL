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

    @GetMapping("/user/{userId}")
    public ResponseEntity<List<ChatMessage>> getAllMessagesForUser(@PathVariable Integer userId) {
        authenticatedUserService.requireSelfOrAdmin(userId);
        List<ChatMessage> messages = chatMessageService.getAllMessagesForUser(userId);
        return ResponseEntity.ok(messages);
    }

    @GetMapping("/unread/{userId}")
    public ResponseEntity<List<ChatMessage>> getUnreadMessages(@PathVariable Integer userId) {
        authenticatedUserService.requireSelfOrAdmin(userId);
        List<ChatMessage> messages = chatMessageService.getUnreadMessages(userId);
        return ResponseEntity.ok(messages);
    }

    @GetMapping("/type")
    public ResponseEntity<List<ChatMessage>> getMessagesByType(
            @RequestParam Integer userId,
            @RequestParam String chatType) {
        authenticatedUserService.requireSelfOrAdmin(userId);
        ChatMessage.ChatType type = ChatMessage.ChatType.valueOf(chatType);
        List<ChatMessage> messages = chatMessageService.getMessagesByType(userId, type);
        return ResponseEntity.ok(messages);
    }

    @PatchMapping("/{messageId}/read")
    public ResponseEntity<Void> markAsRead(@PathVariable Long messageId) {
        User currentUser = authenticatedUserService.getCurrentUser();
        chatMessageService.markAsRead(messageId, currentUser.getId(), authenticatedUserService.isAdmin(currentUser));
        return ResponseEntity.ok().build();
    }

    @PatchMapping("/{messageId}")
    public ResponseEntity<ChatMessage> updateMessage(
            @PathVariable Long messageId,
            @RequestParam Integer requesterId,
            @RequestBody Map<String, String> payload) {
        User currentUser = authenticatedUserService.getCurrentUser();
        ChatMessage updatedMessage = chatMessageService.updateMessage(messageId, currentUser.getId(), payload.get("message"));
        return ResponseEntity.ok(updatedMessage);
    }

    @DeleteMapping("/{messageId}")
    public ResponseEntity<Void> deleteMessage(
            @PathVariable Long messageId,
            @RequestParam Integer requesterId) {
        User currentUser = authenticatedUserService.getCurrentUser();
        chatMessageService.deleteMessage(messageId, currentUser.getId());
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/read-all")
    public ResponseEntity<Void> markAllAsRead(
            @RequestParam Integer senderId,
            @RequestParam Integer receiverId) {
        authenticatedUserService.requireSelfOrAdmin(receiverId);
        chatMessageService.markAllAsRead(senderId, receiverId);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/partners/{userId}")
    public ResponseEntity<List<Map<String, Object>>> getConversationPartners(@PathVariable Integer userId) {
        authenticatedUserService.requireSelfOrAdmin(userId);
        List<Map<String, Object>> partners = chatMessageService.getConversationPartners(userId);
        return ResponseEntity.ok(partners);
    }

    private void broadcastMessage(ChatMessage message) {
        messagingTemplate.convertAndSend("/queue/messages/" + message.getReceiverId(), message);
        messagingTemplate.convertAndSend("/queue/messages/" + message.getSenderId(), message);
    }

    private void applySenderFromAuthenticatedUser(ChatMessage message, User currentUser) {
        message.setSenderId(currentUser.getId());
        message.setSenderName(getDisplayName(currentUser));
        message.setSenderRole(currentUser.getRole());

        userRepository.findById(message.getReceiverId()).ifPresent(receiver -> {
            message.setReceiverName(getDisplayName(receiver));
            message.setReceiverRole(receiver.getRole());
        });
    }

    private String getDisplayName(User user) {
        String fullName = ((user.getFirstName() != null ? user.getFirstName() : "") + " "
                + (user.getLastName() != null ? user.getLastName() : "")).trim();
        return fullName.isBlank() ? user.getUsername() : fullName;
    }
}
