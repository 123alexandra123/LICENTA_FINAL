package com.licenta.animalplatform.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * reprezinta datele completate de utilizator in formularul de contact
 */
public class ContactRequest {

    @NotBlank(message = "Name is required")
    @Size(max = 100, message = "Name must be at most 100 characters")
    private String name;

    @NotBlank(message = "Email is required")
    @Email(message = "Email must be valid")
    @Size(max = 150, message = "Email must be at most 150 characters")
    private String email;

    @NotBlank(message = "Subject is required")
    @Size(max = 150, message = "Subject must be at most 150 characters")
    private String subject;

    @NotBlank(message = "Message is required")
    @Size(max = 4000, message = "Message must be at most 4000 characters")
    private String message;

    /**
     * ofera acces la numele persoanei care trimite formularul
     *
     * @return numele completat in formularul de contact
     */
    public String getName() {
        return name;
    }

    /**
     * actualizeaza numele persoanei care trimite formularul
     *
     * @param name numele completat in formularul de contact
     */
    public void setName(String name) {
        this.name = name;
    }

    /**
     * ofera acces la adresa de e-mail a expeditorului
     *
     * @return adresa de e-mail completata in formular
     */
    public String getEmail() {
        return email;
    }

    /**
     * actualizeaza adresa de e-mail a expeditorului
     *
     * @param email adresa de e-mail completata in formular
     */
    public void setEmail(String email) {
        this.email = email;
    }

    /**
     * ofera acces la subiectul mesajului
     *
     * @return subiectul completat in formular
     */
    public String getSubject() {
        return subject;
    }

    /**
     * actualizeaza subiectul mesajului
     *
     * @param subject subiectul completat in formular
     */
    public void setSubject(String subject) {
        this.subject = subject;
    }

    /**
     * ofera acces la mesajul trimis prin formular
     *
     * @return continutul mesajului de contact
     */
    public String getMessage() {
        return message;
    }

    /**
     * actualizeaza mesajul trimis prin formular
     *
     * @param message continutul mesajului de contact
     */
    public void setMessage(String message) {
        this.message = message;
    }
}
