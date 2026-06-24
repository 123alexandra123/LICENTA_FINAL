package com.licenta.animalplatform.dto;

import com.licenta.animalplatform.model.User;

/**
 * întoarce tokenul de acces împreună cu datele contului autentificat
 */
public class LoginResponse {
    private String token;
    private User user;

    /**
     * construiește o instanță de LoginResponse și inițializează datele de care aceasta are nevoie
     */
    public LoginResponse(String token, User user) {
        this.token = token;
        this.user = user;
    }

    /**
     * oferă acces la tokenul din această înregistrare
     */
    public String getToken() {
        return token;
    }

    /**
     * actualizează tokenul pentru această înregistrare
     */
    public void setToken(String token) {
        this.token = token;
    }

    /**
     * oferă acces la utilizatorul din această înregistrare
     */
    public User getUser() {
        return user;
    }

    /**
     * actualizează utilizatorul pentru această înregistrare
     */
    public void setUser(User user) {
        this.user = user;
    }
}
