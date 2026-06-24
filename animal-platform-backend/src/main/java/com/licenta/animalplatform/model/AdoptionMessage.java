package com.licenta.animalplatform.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * modelează un mesaj schimbat în contextul unei cereri de adopție
 */
@Entity
@Table(name = "adoption_messages")
public class AdoptionMessage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "adoption_id", nullable = false)
    private Long adoptionId;

    @Column(name = "sender_id", nullable = false)
    private Integer senderId;

    @Column(name = "sender_name", nullable = false)
    private String senderName;

    @Column(name = "sender_role", nullable = false)
    private String senderRole;

    @Column(name = "message", nullable = false, columnDefinition = "TEXT")
    private String message;

    @Column(name = "sent_at", nullable = false)
    private LocalDateTime sentAt;

    @Column(name = "is_read")
    private Boolean isRead = false;

    /**
     * construiește o instanță de AdoptionMessage și inițializează datele de care aceasta are nevoie
     */
    public AdoptionMessage() {
        this.sentAt = LocalDateTime.now();
    }

    /**
     * construiește o instanță de AdoptionMessage și inițializează datele de care aceasta are nevoie
     */
    public AdoptionMessage(Long adoptionId, Integer senderId, String senderName, String senderRole, String message) {
        this.adoptionId = adoptionId;
        this.senderId = senderId;
        this.senderName = senderName;
        this.senderRole = senderRole;
        this.message = message;
        this.sentAt = LocalDateTime.now();
        this.isRead = false;
    }

    /**
     * oferă acces la identificatorul din această înregistrare
     */
    public Long getId() { return id; }

    /**
     * actualizează identificatorul pentru această înregistrare
     */
    public void setId(Long id) { this.id = id; }

    /**
     * oferă acces la identificatorul adopției din această înregistrare
     */
    public Long getAdoptionId() { return adoptionId; }

    /**
     * actualizează identificatorul adopției pentru această înregistrare
     */
    public void setAdoptionId(Long adoptionId) { this.adoptionId = adoptionId; }

    /**
     * oferă acces la identificatorul expeditorului din această înregistrare
     */
    public Integer getSenderId() { return senderId; }

    /**
     * actualizează identificatorul expeditorului pentru această înregistrare
     */
    public void setSenderId(Integer senderId) { this.senderId = senderId; }

    /**
     * oferă acces la numele expeditorului din această înregistrare
     */
    public String getSenderName() { return senderName; }

    /**
     * actualizează numele expeditorului pentru această înregistrare
     */
    public void setSenderName(String senderName) { this.senderName = senderName; }

    /**
     * oferă acces la rolul expeditorului din această înregistrare
     */
    public String getSenderRole() { return senderRole; }

    /**
     * actualizează rolul expeditorului pentru această înregistrare
     */
    public void setSenderRole(String senderRole) { this.senderRole = senderRole; }

    /**
     * oferă acces la mesajul din această înregistrare
     */
    public String getMessage() { return message; }

    /**
     * actualizează mesajul pentru această înregistrare
     */
    public void setMessage(String message) { this.message = message; }

    /**
     * oferă acces la momentul trimiterii din această înregistrare
     */
    public LocalDateTime getSentAt() { return sentAt; }

    /**
     * actualizează momentul trimiterii pentru această înregistrare
     */
    public void setSentAt(LocalDateTime sentAt) { this.sentAt = sentAt; }

    /**
     * oferă acces la starea de citire din această înregistrare
     */
    public Boolean getIsRead() { return isRead; }

    /**
     * actualizează starea de citire pentru această înregistrare
     */
    public void setIsRead(Boolean isRead) { this.isRead = isRead; }
}
