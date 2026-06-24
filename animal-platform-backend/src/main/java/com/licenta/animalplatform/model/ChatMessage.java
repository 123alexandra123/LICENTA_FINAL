package com.licenta.animalplatform.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * reprezintă un mesaj trimis într-o conversație dintre doi utilizatori ai platformei
 */
@Entity
@Table(name = "chat_messages")
public class ChatMessage {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Integer senderId;

    @Column(nullable = false)
    private Integer receiverId;

    @Column(nullable = false)
    private String senderName;

    @Column(nullable = false)
    private String receiverName;

    @Column(nullable = false)
    private String senderRole;

    @Column(nullable = false)
    private String receiverRole;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String message;

    @Column(nullable = false)
    private LocalDateTime sentAt;

    @Column(nullable = false)
    private Boolean isRead = false;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ChatType chatType;

    /**
     * enumeră tipurile de conversații pe care le poate păstra platforma
     */
    public enum ChatType {
        ADOPTION_INFO,
        MEDICAL_INFO
    }

    /**
     * construiește o instanță de ChatMessage și inițializează datele de care aceasta are nevoie
     */
    public ChatMessage() {
        this.sentAt = LocalDateTime.now();
        this.isRead = false;
    }

    /**
     * oferă acces la identificatorul din această înregistrare
     */
    public Long getId() {
        return id;
    }

    /**
     * actualizează identificatorul pentru această înregistrare
     */
    public void setId(Long id) {
        this.id = id;
    }

    /**
     * oferă acces la identificatorul expeditorului din această înregistrare
     */
    public Integer getSenderId() {
        return senderId;
    }

    /**
     * actualizează identificatorul expeditorului pentru această înregistrare
     */
    public void setSenderId(Integer senderId) {
        this.senderId = senderId;
    }

    /**
     * oferă acces la identificatorul destinatarului din această înregistrare
     */
    public Integer getReceiverId() {
        return receiverId;
    }

    /**
     * actualizează identificatorul destinatarului pentru această înregistrare
     */
    public void setReceiverId(Integer receiverId) {
        this.receiverId = receiverId;
    }

    /**
     * oferă acces la numele expeditorului din această înregistrare
     */
    public String getSenderName() {
        return senderName;
    }

    /**
     * actualizează numele expeditorului pentru această înregistrare
     */
    public void setSenderName(String senderName) {
        this.senderName = senderName;
    }

    /**
     * oferă acces la numele destinatarului din această înregistrare
     */
    public String getReceiverName() {
        return receiverName;
    }

    /**
     * actualizează numele destinatarului pentru această înregistrare
     */
    public void setReceiverName(String receiverName) {
        this.receiverName = receiverName;
    }

    /**
     * oferă acces la rolul expeditorului din această înregistrare
     */
    public String getSenderRole() {
        return senderRole;
    }

    /**
     * actualizează rolul expeditorului pentru această înregistrare
     */
    public void setSenderRole(String senderRole) {
        this.senderRole = senderRole;
    }

    /**
     * oferă acces la rolul destinatarului din această înregistrare
     */
    public String getReceiverRole() {
        return receiverRole;
    }

    /**
     * actualizează rolul destinatarului pentru această înregistrare
     */
    public void setReceiverRole(String receiverRole) {
        this.receiverRole = receiverRole;
    }

    /**
     * oferă acces la mesajul din această înregistrare
     */
    public String getMessage() {
        return message;
    }

    /**
     * actualizează mesajul pentru această înregistrare
     */
    public void setMessage(String message) {
        this.message = message;
    }

    /**
     * oferă acces la momentul trimiterii din această înregistrare
     */
    public LocalDateTime getSentAt() {
        return sentAt;
    }

    /**
     * actualizează momentul trimiterii pentru această înregistrare
     */
    public void setSentAt(LocalDateTime sentAt) {
        this.sentAt = sentAt;
    }

    /**
     * oferă acces la starea de citire din această înregistrare
     */
    public Boolean getIsRead() {
        return isRead;
    }

    /**
     * actualizează starea de citire pentru această înregistrare
     */
    public void setIsRead(Boolean isRead) {
        this.isRead = isRead;
    }

    /**
     * oferă acces la tipul conversației din această înregistrare
     */
    public ChatType getChatType() {
        return chatType;
    }

    /**
     * actualizează tipul conversației pentru această înregistrare
     */
    public void setChatType(ChatType chatType) {
        this.chatType = chatType;
    }
}
