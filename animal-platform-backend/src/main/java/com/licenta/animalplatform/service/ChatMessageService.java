package com.licenta.animalplatform.service;

import com.licenta.animalplatform.model.ChatMessage;
import com.licenta.animalplatform.repository.ChatMessageRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;
import java.util.stream.Collectors;

/**
 * gestionează salvarea conversațiilor, starea de citire și modificarea mesajelor
 */
@Service
public class ChatMessageService {

    @Autowired
    private ChatMessageRepository chatMessageRepository;

    /**
     * validează și salvează mesajul, apoi îl transmite către destinatar
     */
    public ChatMessage sendMessage(ChatMessage message) {
        return chatMessageRepository.save(message);
    }

    /**
     * întoarce, în ordine cronologică, conversația dintre cei doi utilizatori
     */
    public List<ChatMessage> getConversation(Integer user1, Integer user2) {
        return chatMessageRepository.findConversationBetweenUsers(user1, user2);
    }

    /**
     * întoarce toate mesajele în care este implicat utilizatorul indicat
     */
    public List<ChatMessage> getAllMessagesForUser(Integer userId) {
        return chatMessageRepository.findAllMessagesByUser(userId);
    }

    /**
     * întoarce mesajele care nu au fost încă citite de utilizator
     */
    public List<ChatMessage> getUnreadMessages(Integer userId) {
        return chatMessageRepository.findUnreadMessagesByReceiver(userId);
    }

    /**
     * întoarce mesajele utilizatorului care aparțin tipului de conversație cerut
     */
    public List<ChatMessage> getMessagesByType(Integer userId, ChatMessage.ChatType chatType) {
        return chatMessageRepository.findMessagesByUserAndType(userId, chatType);
    }

    /**
     * marchează mesajul indicat ca fiind citit
     */
    public void markAsRead(Long messageId, Integer requesterId, boolean requesterIsAdmin) {
        ChatMessage message = chatMessageRepository.findById(messageId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Message not found"));

        if (!requesterIsAdmin && !message.getReceiverId().equals(requesterId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the receiver can mark this message as read");
        }

        message.setIsRead(true);
        chatMessageRepository.save(message);
    }

    /**
     * schimbă textul unui mesaj existent, dacă utilizatorul are dreptul să îl modifice
     */
    public ChatMessage updateMessage(Long messageId, Integer requesterId, String newMessage) {
        ChatMessage message = chatMessageRepository.findById(messageId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Message not found"));

        if (!message.getSenderId().equals(requesterId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the sender can edit this message");
        }

        if (newMessage == null || newMessage.trim().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Message cannot be empty");
        }

        message.setMessage(newMessage.trim());
        return chatMessageRepository.save(message);
    }

    /**
     * șterge mesajul și notifică participanții conversației în timp real
     */
    public ChatMessage deleteMessage(Long messageId, Integer requesterId) {
        ChatMessage message = chatMessageRepository.findById(messageId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Message not found"));

        if (!message.getSenderId().equals(requesterId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the sender can delete this message");
        }

        chatMessageRepository.delete(message);
        return message;
    }

    /**
     * marchează drept citite toate mesajele din conversația indicată
     */
    public void markAllAsRead(Integer senderId, Integer receiverId) {
        List<ChatMessage> messages = chatMessageRepository.findConversationBetweenUsers(senderId, receiverId);
        messages.stream()
                .filter(msg -> msg.getReceiverId().equals(receiverId) && !msg.getIsRead())
                .forEach(msg -> {
                    msg.setIsRead(true);
                    chatMessageRepository.save(msg);
                });
    }

    /**
     * construiește lista persoanelor cu care utilizatorul a purtat conversații
     */
    public List<Map<String, Object>> getConversationPartners(Integer userId) {
        List<ChatMessage> allMessages = chatMessageRepository.findAllMessagesByUser(userId);

        Map<Integer, Map<String, Object>> partnersMap = new HashMap<>();

        for (ChatMessage msg : allMessages) {
            Integer partnerId = msg.getSenderId().equals(userId) ? msg.getReceiverId() : msg.getSenderId();

            if (!partnersMap.containsKey(partnerId)) {
                Map<String, Object> partnerInfo = new HashMap<>();
                partnerInfo.put("userId", partnerId);
                partnerInfo.put("userName", msg.getSenderId().equals(userId) ? msg.getReceiverName() : msg.getSenderName());
                partnerInfo.put("userRole", msg.getSenderId().equals(userId) ? msg.getReceiverRole() : msg.getSenderRole());
                partnerInfo.put("chatType", msg.getChatType());
                partnerInfo.put("lastMessage", msg.getMessage());
                partnerInfo.put("lastMessageTime", msg.getSentAt());
                partnerInfo.put("unreadCount", 0);
                partnersMap.put(partnerId, partnerInfo);
            }


            Map<String, Object> existing = partnersMap.get(partnerId);
            if (msg.getSentAt().isAfter((java.time.LocalDateTime) existing.get("lastMessageTime"))) {
                existing.put("lastMessage", msg.getMessage());
                existing.put("lastMessageTime", msg.getSentAt());
            }


            if (msg.getReceiverId().equals(userId) && !msg.getIsRead()) {
                existing.put("unreadCount", (Integer) existing.get("unreadCount") + 1);
            }
        }

        return new ArrayList<>(partnersMap.values())
                .stream()
                .sorted((a, b) -> ((java.time.LocalDateTime) b.get("lastMessageTime"))
                        .compareTo((java.time.LocalDateTime) a.get("lastMessageTime")))
                .collect(Collectors.toList());
    }
}
