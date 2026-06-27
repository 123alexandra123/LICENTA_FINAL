package com.licenta.animalplatform.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * reprezinta un mesaj trimis intr-o conversatie dintre doi utilizatori ai platformei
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
     * enumera tipurile de conversatii pe care le poate pastra platforma
     */
    public enum ChatType {
        ADOPTION_INFO,
        MEDICAL_INFO
    }

    /**
     * construieste o instanta de ChatMessage si initializeaza datele de care aceasta are nevoie
     */
    public ChatMessage() {
        this.sentAt = LocalDateTime.now();
        this.isRead = false;
    }

    /**
     * ofera acces la identificatorul din aceasta inregistrare
     *
     * @return id-ul mesajului din baza de date
     */
    public Long getId() {
        return id;
    }

    /**
     * actualizeaza identificatorul pentru aceasta inregistrare
     *
     * @param id id-ul mesajului primit din baza de date
     */
    public void setId(Long id) {
        this.id = id;
    }

    /**
     * ofera acces la identificatorul expeditorului din aceasta inregistrare
     *
     * @return id-ul utilizatorului care a trimis mesajul
     */
    public Integer getSenderId() {
        return senderId;
    }

    /**
     * actualizeaza identificatorul expeditorului pentru aceasta inregistrare
     *
     * @param senderId id-ul utilizatorului care trimite mesajul
     */
    public void setSenderId(Integer senderId) {
        this.senderId = senderId;
    }

    /**
     * ofera acces la identificatorul destinatarului din aceasta inregistrare
     *
     * @return id-ul utilizatorului care primeste mesajul
     */
    public Integer getReceiverId() {
        return receiverId;
    }

    /**
     * actualizeaza identificatorul destinatarului pentru aceasta inregistrare
     *
     * @param receiverId id-ul utilizatorului care primeste mesajul
     */
    public void setReceiverId(Integer receiverId) {
        this.receiverId = receiverId;
    }

    /**
     * ofera acces la numele expeditorului din aceasta inregistrare
     *
     * @return numele afisat pentru utilizatorul care a trimis mesajul
     */
    public String getSenderName() {
        return senderName;
    }

    /**
     * actualizeaza numele expeditorului pentru aceasta inregistrare
     *
     * @param senderName numele afisat pentru expeditor
     */
    public void setSenderName(String senderName) {
        this.senderName = senderName;
    }

    /**
     * ofera acces la numele destinatarului din aceasta inregistrare
     *
     * @return numele afisat pentru utilizatorul care primeste mesajul
     */
    public String getReceiverName() {
        return receiverName;
    }

    /**
     * actualizeaza numele destinatarului pentru aceasta inregistrare
     *
     * @param receiverName numele afisat pentru destinatar
     */
    public void setReceiverName(String receiverName) {
        this.receiverName = receiverName;
    }

    /**
     * ofera acces la rolul expeditorului din aceasta inregistrare
     *
     * @return rolul utilizatorului care a trimis mesajul
     */
    public String getSenderRole() {
        return senderRole;
    }

    /**
     * actualizeaza rolul expeditorului pentru aceasta inregistrare
     *
     * @param senderRole rolul utilizatorului care trimite mesajul
     */
    public void setSenderRole(String senderRole) {
        this.senderRole = senderRole;
    }

    /**
     * ofera acces la rolul destinatarului din aceasta inregistrare
     *
     * @return rolul utilizatorului care primeste mesajul
     */
    public String getReceiverRole() {
        return receiverRole;
    }

    /**
     * actualizeaza rolul destinatarului pentru aceasta inregistrare
     *
     * @param receiverRole rolul utilizatorului care primeste mesajul
     */
    public void setReceiverRole(String receiverRole) {
        this.receiverRole = receiverRole;
    }

    /**
     * ofera acces la mesajul din aceasta inregistrare
     *
     * @return textul scris in conversatie
     */
    public String getMessage() {
        return message;
    }

    /**
     * actualizeaza mesajul pentru aceasta inregistrare
     *
     * @param message textul care trebuie salvat in conversatie
     */
    public void setMessage(String message) {
        this.message = message;
    }

    /**
     * ofera acces la momentul trimiterii din aceasta inregistrare
     *
     * @return data si ora la care a fost trimis mesajul
     */
    public LocalDateTime getSentAt() {
        return sentAt;
    }

    /**
     * actualizeaza momentul trimiterii pentru aceasta inregistrare
     *
     * @param sentAt data si ora care trebuie salvate pentru mesaj
     */
    public void setSentAt(LocalDateTime sentAt) {
        this.sentAt = sentAt;
    }

    /**
     * ofera acces la starea de citire din aceasta inregistrare
     *
     * @return true daca mesajul a fost citit, altfel false
     */
    public Boolean getIsRead() {
        return isRead;
    }

    /**
     * actualizeaza starea de citire pentru aceasta inregistrare
     *
     * @param isRead true daca mesajul trebuie marcat ca citit, altfel false
     */
    public void setIsRead(Boolean isRead) {
        this.isRead = isRead;
    }

    /**
     * ofera acces la tipul conversatiei din aceasta inregistrare
     *
     * @return tipul conversatiei in care apare mesajul
     */
    public ChatType getChatType() {
        return chatType;
    }

    /**
     * actualizeaza tipul conversatiei pentru aceasta inregistrare
     *
     * @param chatType tipul conversatiei in care este incadrat mesajul
     */
    public void setChatType(ChatType chatType) {
        this.chatType = chatType;
    }
}
