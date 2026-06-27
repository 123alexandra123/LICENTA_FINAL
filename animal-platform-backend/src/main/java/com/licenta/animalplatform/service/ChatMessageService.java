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
 * gestioneaza salvarea conversatiilor, starea de citire si modificarea mesajelor
 */
@Service
public class ChatMessageService {

    @Autowired
    private ChatMessageRepository chatMessageRepository;

    /**
     * salveaza mesajul trimis intr-o conversatie
     *
     * @param message mesajul care trebuie salvat
     * @return mesajul salvat in baza de date
     */
    public ChatMessage sendMessage(ChatMessage message) {
        return chatMessageRepository.save(message);
    }

    /**
     * intoarce, in ordine cronologica, conversatia dintre doi utilizatori
     *
     * @param user1 identificatorul primului utilizator din conversatie
     * @param user2 identificatorul celui de-al doilea utilizator din conversatie
     * @return lista mesajelor schimbate intre cei doi utilizatori
     */
    public List<ChatMessage> getConversation(Integer user1, Integer user2) {
        return chatMessageRepository.findConversationBetweenUsers(user1, user2);
    }

    /**
     * intoarce toate mesajele in care este implicat utilizatorul indicat
     *
     * @param userId identificatorul utilizatorului pentru care se cauta mesajele
     * @return lista mesajelor trimise sau primite de utilizator
     */
    public List<ChatMessage> getAllMessagesForUser(Integer userId) {
        return chatMessageRepository.findAllMessagesByUser(userId);
    }

    /**
     * intoarce mesajele care nu au fost inca citite de utilizator
     *
     * @param userId identificatorul utilizatorului care primeste mesajele
     * @return lista mesajelor necitite ale utilizatorului
     */
    public List<ChatMessage> getUnreadMessages(Integer userId) {
        return chatMessageRepository.findUnreadMessagesByReceiver(userId);
    }

    /**
     * intoarce mesajele utilizatorului care apartin tipului de conversatie cerut
     *
     * @param userId identificatorul utilizatorului pentru care se filtreaza mesajele
     * @param chatType tipul conversatiei folosit la filtrare
     * @return lista mesajelor care corespund tipului cerut
     */
    public List<ChatMessage> getMessagesByType(Integer userId, ChatMessage.ChatType chatType) {
        return chatMessageRepository.findMessagesByUserAndType(userId, chatType);
    }

    /**
     * marcheaza mesajul indicat ca fiind citit, doar daca solicitantul are dreptul sa faca asta
     *
     * @param messageId identificatorul mesajului care trebuie marcat ca citit
     * @param requesterId identificatorul utilizatorului care cere actualizarea
     * @param requesterIsAdmin arata daca solicitantul are rol de administrator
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
     * schimba textul unui mesaj existent, daca utilizatorul are dreptul sa il modifice
     *
     * @param messageId identificatorul mesajului care trebuie editat
     * @param requesterId identificatorul utilizatorului care cere modificarea
     * @param newMessage textul nou care va inlocui mesajul vechi
     * @return mesajul actualizat si salvat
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
     * sterge mesajul daca solicitantul este expeditorul lui
     *
     * @param messageId identificatorul mesajului care trebuie sters
     * @param requesterId identificatorul utilizatorului care cere stergerea
     * @return mesajul sters, folosit de controller pentru notificari sau confirmari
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
     * marcheaza drept citite toate mesajele trimise de un utilizator catre altul
     *
     * @param senderId identificatorul utilizatorului care a trimis mesajele
     * @param receiverId identificatorul utilizatorului care primeste mesajele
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
     * construieste lista persoanelor cu care utilizatorul a purtat conversatii
     *
     * @param userId identificatorul utilizatorului pentru care se cauta partenerii de conversatie
     * @return lista partenerilor, cu ultimul mesaj si numarul mesajelor necitite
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
