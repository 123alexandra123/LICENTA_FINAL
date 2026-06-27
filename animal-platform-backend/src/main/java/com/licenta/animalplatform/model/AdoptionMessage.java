package com.licenta.animalplatform.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * modeleaza un mesaj schimbat in contextul unei cereri de adoptie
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
     * construieste un mesaj gol si seteaza momentul trimiterii la timpul curent
     */
    public AdoptionMessage() {
        this.sentAt = LocalDateTime.now();
    }

    /**
     * construieste un mesaj complet pentru conversatia unei adoptii
     *
     * @param adoptionId identificatorul cererii de adoptie
     * @param senderId identificatorul expeditorului
     * @param senderName numele afisat al expeditorului
     * @param senderRole rolul expeditorului
     * @param message textul mesajului trimis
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
     * ofera acces la identificatorul mesajului
     *
     * @return identificatorul mesajului
     */
    public Long getId() { return id; }

    /**
     * actualizeaza identificatorul mesajului
     *
     * @param id identificatorul mesajului
     */
    public void setId(Long id) { this.id = id; }

    /**
     * ofera acces la identificatorul cererii de adoptie
     *
     * @return identificatorul cererii de adoptie
     */
    public Long getAdoptionId() { return adoptionId; }

    /**
     * actualizeaza identificatorul cererii de adoptie
     *
     * @param adoptionId identificatorul cererii de adoptie
     */
    public void setAdoptionId(Long adoptionId) { this.adoptionId = adoptionId; }

    /**
     * ofera acces la identificatorul expeditorului
     *
     * @return identificatorul expeditorului
     */
    public Integer getSenderId() { return senderId; }

    /**
     * actualizeaza identificatorul expeditorului
     *
     * @param senderId identificatorul expeditorului
     */
    public void setSenderId(Integer senderId) { this.senderId = senderId; }

    /**
     * ofera acces la numele expeditorului
     *
     * @return numele afisat al expeditorului
     */
    public String getSenderName() { return senderName; }

    /**
     * actualizeaza numele expeditorului
     *
     * @param senderName numele afisat al expeditorului
     */
    public void setSenderName(String senderName) { this.senderName = senderName; }

    /**
     * ofera acces la rolul expeditorului
     *
     * @return rolul expeditorului
     */
    public String getSenderRole() { return senderRole; }

    /**
     * actualizeaza rolul expeditorului
     *
     * @param senderRole rolul expeditorului
     */
    public void setSenderRole(String senderRole) { this.senderRole = senderRole; }

    /**
     * ofera acces la textul mesajului
     *
     * @return textul mesajului trimis
     */
    public String getMessage() { return message; }

    /**
     * actualizeaza textul mesajului
     *
     * @param message textul mesajului trimis
     */
    public void setMessage(String message) { this.message = message; }

    /**
     * ofera acces la momentul trimiterii mesajului
     *
     * @return data si ora la care a fost trimis mesajul
     */
    public LocalDateTime getSentAt() { return sentAt; }

    /**
     * actualizeaza momentul trimiterii mesajului
     *
     * @param sentAt data si ora la care a fost trimis mesajul
     */
    public void setSentAt(LocalDateTime sentAt) { this.sentAt = sentAt; }

    /**
     * ofera acces la starea de citire a mesajului
     *
     * @return true daca mesajul a fost citit, altfel false
     */
    public Boolean getIsRead() { return isRead; }

    /**
     * actualizeaza starea de citire a mesajului
     *
     * @param isRead true daca mesajul a fost citit, altfel false
     */
    public void setIsRead(Boolean isRead) { this.isRead = isRead; }
}
