package com.licenta.animalplatform.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * modelează o cerere de adopție și starea ei pe parcursul procesului de aprobare
 */
@Entity
@Table(name = "adoptions")
public class Adoption {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long animalId;

    @Column(nullable = false)
    private Integer userId;

    @Column(nullable = false)
    private String status;

    @Column(length = 1000)
    private String message;

    @Column(length = 1000)
    private String responseMessage;

    @Column(nullable = false)
    private LocalDateTime requestDate;

    private LocalDateTime responseDate;

    /**
     * construiește o instanță de Adoption și inițializează datele de care aceasta are nevoie
     */
    public Adoption() {
        this.requestDate = LocalDateTime.now();
        this.status = "PENDING";
    }

    /**
     * construiește o instanță de Adoption și inițializează datele de care aceasta are nevoie
     */
    public Adoption(Long animalId, Integer userId, String message) {
        this();
        this.animalId = animalId;
        this.userId = userId;
        this.message = message;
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
     * oferă acces la identificatorul animalului din această înregistrare
     */
    public Long getAnimalId() {
        return animalId;
    }

    /**
     * actualizează identificatorul animalului pentru această înregistrare
     */
    public void setAnimalId(Long animalId) {
        this.animalId = animalId;
    }

    /**
     * oferă acces la identificatorul utilizatorului din această înregistrare
     */
    public Integer getUserId() {
        return userId;
    }

    /**
     * actualizează identificatorul utilizatorului pentru această înregistrare
     */
    public void setUserId(Integer userId) {
        this.userId = userId;
    }

    /**
     * oferă acces la starea din această înregistrare
     */
    public String getStatus() {
        return status;
    }

    /**
     * actualizează starea pentru această înregistrare
     */
    public void setStatus(String status) {
        this.status = status;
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
     * oferă acces la mesajul de răspuns din această înregistrare
     */
    public String getResponseMessage() {
        return responseMessage;
    }

    /**
     * actualizează mesajul de răspuns pentru această înregistrare
     */
    public void setResponseMessage(String responseMessage) {
        this.responseMessage = responseMessage;
    }

    /**
     * oferă acces la data solicitării din această înregistrare
     */
    public LocalDateTime getRequestDate() {
        return requestDate;
    }

    /**
     * actualizează data solicitării pentru această înregistrare
     */
    public void setRequestDate(LocalDateTime requestDate) {
        this.requestDate = requestDate;
    }

    /**
     * oferă acces la data răspunsului din această înregistrare
     */
    public LocalDateTime getResponseDate() {
        return responseDate;
    }

    /**
     * actualizează data răspunsului pentru această înregistrare
     */
    public void setResponseDate(LocalDateTime responseDate) {
        this.responseDate = responseDate;
    }
}
