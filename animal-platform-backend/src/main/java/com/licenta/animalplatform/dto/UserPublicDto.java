package com.licenta.animalplatform.dto;

import com.licenta.animalplatform.model.User;

/**
 * prezintă informațiile publice ale unui utilizator în liste și conversații
 */
public class UserPublicDto {
    private Integer id;
    private String username;
    private String role;
    private String firstName;
    private String lastName;
    private String avatar;

    /**
     * construiește o instanță de UserPublicDto și inițializează datele de care aceasta are nevoie
     */
    public UserPublicDto() {
    }

    /**
     * construiește o instanță de UserPublicDto și inițializează datele de care aceasta are nevoie
     */
    public UserPublicDto(User user) {
        this.id = user.getId();
        this.username = user.getUsername();
        this.role = user.getRole();
        this.firstName = user.getFirstName();
        this.lastName = user.getLastName();
        this.avatar = user.getAvatar();
    }

    /**
     * oferă acces la identificatorul din această înregistrare
     */
    public Integer getId() {
        return id;
    }

    /**
     * actualizează identificatorul pentru această înregistrare
     */
    public void setId(Integer id) {
        this.id = id;
    }

    /**
     * oferă acces la numele de utilizator din această înregistrare
     */
    public String getUsername() {
        return username;
    }

    /**
     * actualizează numele de utilizator pentru această înregistrare
     */
    public void setUsername(String username) {
        this.username = username;
    }

    /**
     * oferă acces la rolul din această înregistrare
     */
    public String getRole() {
        return role;
    }

    /**
     * actualizează rolul pentru această înregistrare
     */
    public void setRole(String role) {
        this.role = role;
    }

    /**
     * oferă acces la prenumele din această înregistrare
     */
    public String getFirstName() {
        return firstName;
    }

    /**
     * actualizează prenumele pentru această înregistrare
     */
    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }

    /**
     * oferă acces la numele de familie din această înregistrare
     */
    public String getLastName() {
        return lastName;
    }

    /**
     * actualizează numele de familie pentru această înregistrare
     */
    public void setLastName(String lastName) {
        this.lastName = lastName;
    }

    /**
     * oferă acces la adresa fotografiei de profil din această înregistrare
     */
    public String getAvatar() {
        return avatar;
    }

    /**
     * actualizează adresa fotografiei de profil pentru această înregistrare
     */
    public void setAvatar(String avatar) {
        this.avatar = avatar;
    }
}
