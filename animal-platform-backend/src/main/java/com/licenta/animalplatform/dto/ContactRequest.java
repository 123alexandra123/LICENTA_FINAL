package com.licenta.animalplatform.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * reprezintă datele completate de utilizator în formularul de contact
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
     * oferă acces la numele din această înregistrare
     */
    public String getName() {
        return name;
    }

    /**
     * actualizează numele pentru această înregistrare
     */
    public void setName(String name) {
        this.name = name;
    }

    /**
     * oferă acces la adresa de e-mail din această înregistrare
     */
    public String getEmail() {
        return email;
    }

    /**
     * actualizează adresa de e-mail pentru această înregistrare
     */
    public void setEmail(String email) {
        this.email = email;
    }

    /**
     * oferă acces la subiectul din această înregistrare
     */
    public String getSubject() {
        return subject;
    }

    /**
     * actualizează subiectul pentru această înregistrare
     */
    public void setSubject(String subject) {
        this.subject = subject;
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
}
