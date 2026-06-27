package com.licenta.animalplatform.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * modeleaza o cerere de adoptie si starea ei pe parcursul procesului de aprobare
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
     * construieste o cerere de adoptie noua cu statusul initial pending
     */
    public Adoption() {
        this.requestDate = LocalDateTime.now();
        this.status = "PENDING";
    }

    /**
     * construieste o cerere de adoptie pentru un animal si un utilizator
     *
     * @param animalId identificatorul animalului solicitat
     * @param userId identificatorul utilizatorului care trimite cererea
     * @param message mesajul scris de utilizator in cererea de adoptie
     */
    public Adoption(Long animalId, Integer userId, String message) {
        this();
        this.animalId = animalId;
        this.userId = userId;
        this.message = message;
    }

    /**
     * ofera acces la identificatorul cererii de adoptie
     *
     * @return identificatorul cererii de adoptie
     */
    public Long getId() {
        return id;
    }

    /**
     * actualizeaza identificatorul cererii de adoptie
     *
     * @param id identificatorul cererii de adoptie
     */
    public void setId(Long id) {
        this.id = id;
    }

    /**
     * ofera acces la identificatorul animalului solicitat
     *
     * @return identificatorul animalului solicitat
     */
    public Long getAnimalId() {
        return animalId;
    }

    /**
     * actualizeaza identificatorul animalului solicitat
     *
     * @param animalId identificatorul animalului solicitat
     */
    public void setAnimalId(Long animalId) {
        this.animalId = animalId;
    }

    /**
     * ofera acces la identificatorul utilizatorului care a trimis cererea
     *
     * @return identificatorul utilizatorului solicitant
     */
    public Integer getUserId() {
        return userId;
    }

    /**
     * actualizeaza identificatorul utilizatorului care a trimis cererea
     *
     * @param userId identificatorul utilizatorului solicitant
     */
    public void setUserId(Integer userId) {
        this.userId = userId;
    }

    /**
     * ofera acces la statusul cererii de adoptie
     *
     * @return statusul cererii, de exemplu pending, approved sau rejected
     */
    public String getStatus() {
        return status;
    }

    /**
     * actualizeaza statusul cererii de adoptie
     *
     * @param status statusul cererii, de exemplu pending, approved sau rejected
     */
    public void setStatus(String status) {
        this.status = status;
    }

    /**
     * ofera acces la mesajul trimis de solicitant
     *
     * @return mesajul cererii de adoptie
     */
    public String getMessage() {
        return message;
    }

    /**
     * actualizeaza mesajul trimis de solicitant
     *
     * @param message mesajul cererii de adoptie
     */
    public void setMessage(String message) {
        this.message = message;
    }

    /**
     * ofera acces la mesajul de raspuns al administratorului
     *
     * @return mesajul de raspuns pentru solicitant
     */
    public String getResponseMessage() {
        return responseMessage;
    }

    /**
     * actualizeaza mesajul de raspuns al administratorului
     *
     * @param responseMessage mesajul de raspuns pentru solicitant
     */
    public void setResponseMessage(String responseMessage) {
        this.responseMessage = responseMessage;
    }

    /**
     * ofera acces la data trimiterii cererii
     *
     * @return data la care a fost trimisa cererea
     */
    public LocalDateTime getRequestDate() {
        return requestDate;
    }

    /**
     * actualizeaza data trimiterii cererii
     *
     * @param requestDate data la care a fost trimisa cererea
     */
    public void setRequestDate(LocalDateTime requestDate) {
        this.requestDate = requestDate;
    }

    /**
     * ofera acces la data raspunsului oferit cererii
     *
     * @return data la care administratorul a raspuns cererii
     */
    public LocalDateTime getResponseDate() {
        return responseDate;
    }

    /**
     * actualizeaza data raspunsului oferit cererii
     *
     * @param responseDate data la care administratorul a raspuns cererii
     */
    public void setResponseDate(LocalDateTime responseDate) {
        this.responseDate = responseDate;
    }
}
