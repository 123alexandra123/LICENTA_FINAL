package com.licenta.animalplatform.dto;

import com.licenta.animalplatform.model.User;

/**
 * intoarce tokenul de acces impreuna cu datele contului autentificat
 */
public class LoginResponse {
    private String token;
    private User user;

    /**
     * construieste raspunsul trimis dupa autentificare
     *
     * @param token tokenul jwt generat pentru sesiunea curenta
     * @param user utilizatorul autentificat, fara parola expusa in raspuns
     */
    public LoginResponse(String token, User user) {
        this.token = token;
        this.user = user;
    }

    /**
     * ofera acces la tokenul jwt al sesiunii
     *
     * @return tokenul jwt trimis catre frontend
     */
    public String getToken() {
        return token;
    }

    /**
     * actualizeaza tokenul jwt al sesiunii
     *
     * @param token tokenul jwt care trebuie inclus in raspuns
     */
    public void setToken(String token) {
        this.token = token;
    }

    /**
     * ofera acces la utilizatorul autentificat
     *
     * @return utilizatorul trimis catre frontend
     */
    public User getUser() {
        return user;
    }

    /**
     * actualizeaza utilizatorul autentificat inclus in raspuns
     *
     * @param user utilizatorul care trebuie trimis catre frontend
     */
    public void setUser(User user) {
        this.user = user;
    }
}
