package com.licenta.animalplatform.dto;

import com.licenta.animalplatform.model.User;

/**
 * prezinta informatiile publice ale unui utilizator in liste si conversatii
 */
public class UserPublicDto {
    private Integer id;
    private String username;
    private String role;
    private String firstName;
    private String lastName;
    private String avatar;

    /**
     * construieste un obiect gol folosit de framework la serializare si deserializare
     */
    public UserPublicDto() {
    }

    /**
     * construieste profilul public pornind de la entitatea utilizatorului
     *
     * @param user utilizatorul din care se preiau doar datele publice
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
     * ofera acces la identificatorul public al utilizatorului
     *
     * @return identificatorul utilizatorului
     */
    public Integer getId() {
        return id;
    }

    /**
     * actualizeaza identificatorul public al utilizatorului
     *
     * @param id identificatorul utilizatorului
     */
    public void setId(Integer id) {
        this.id = id;
    }

    /**
     * ofera acces la numele de utilizator afisat public
     *
     * @return username-ul utilizatorului
     */
    public String getUsername() {
        return username;
    }

    /**
     * actualizeaza numele de utilizator afisat public
     *
     * @param username username-ul utilizatorului
     */
    public void setUsername(String username) {
        this.username = username;
    }

    /**
     * ofera acces la rolul public al utilizatorului
     *
     * @return rolul utilizatorului
     */
    public String getRole() {
        return role;
    }

    /**
     * actualizeaza rolul public al utilizatorului
     *
     * @param role rolul utilizatorului
     */
    public void setRole(String role) {
        this.role = role;
    }

    /**
     * ofera acces la prenumele utilizatorului
     *
     * @return prenumele utilizatorului
     */
    public String getFirstName() {
        return firstName;
    }

    /**
     * actualizeaza prenumele utilizatorului
     *
     * @param firstName prenumele utilizatorului
     */
    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }

    /**
     * ofera acces la numele de familie al utilizatorului
     *
     * @return numele de familie al utilizatorului
     */
    public String getLastName() {
        return lastName;
    }

    /**
     * actualizeaza numele de familie al utilizatorului
     *
     * @param lastName numele de familie al utilizatorului
     */
    public void setLastName(String lastName) {
        this.lastName = lastName;
    }

    /**
     * ofera acces la adresa fotografiei de profil
     *
     * @return adresa avatarului utilizatorului
     */
    public String getAvatar() {
        return avatar;
    }

    /**
     * actualizeaza adresa fotografiei de profil
     *
     * @param avatar adresa avatarului utilizatorului
     */
    public void setAvatar(String avatar) {
        this.avatar = avatar;
    }
}
