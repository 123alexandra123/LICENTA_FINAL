package com.licenta.animalplatform.dto;

/**
 * conține datele de autentificare trimise de utilizator
 */
public class LoginRequest {
    private String email;
    private String password;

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
     * oferă acces la parola din această înregistrare
     */
    public String getPassword() {
        return password;
    }

    /**
     * actualizează parola pentru această înregistrare
     */
    public void setPassword(String password) {
        this.password = password;
    }
}
