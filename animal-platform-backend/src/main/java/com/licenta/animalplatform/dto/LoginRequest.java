package com.licenta.animalplatform.dto;

/**
 * contine datele de autentificare trimise de utilizator
 */
public class LoginRequest {
    private String email;
    private String password;

    /**
     * ofera acces la adresa de e-mail folosita la autentificare
     *
     * @return adresa de e-mail introdusa de utilizator
     */
    public String getEmail() {
        return email;
    }

    /**
     * actualizeaza adresa de e-mail folosita la autentificare
     *
     * @param email adresa de e-mail introdusa in formular
     */
    public void setEmail(String email) {
        this.email = email;
    }

    /**
     * ofera acces la parola folosita la autentificare
     *
     * @return parola introdusa de utilizator
     */
    public String getPassword() {
        return password;
    }

    /**
     * actualizeaza parola folosita la autentificare
     *
     * @param password parola introdusa in formular
     */
    public void setPassword(String password) {
        this.password = password;
    }
}
