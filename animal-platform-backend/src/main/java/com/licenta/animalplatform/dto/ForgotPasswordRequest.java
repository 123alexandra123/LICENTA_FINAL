package com.licenta.animalplatform.dto;

/**
 * conține adresa de e-mail pentru care se solicită recuperarea parolei
 */
public class ForgotPasswordRequest {
    private String email;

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
}
