package com.licenta.animalplatform.dto;

import com.licenta.animalplatform.model.User;
import java.time.LocalDateTime;

/**
 * oferă administratorului datele de profil necesare pentru gestionarea unui utilizator, fără a expune parola
 */
public class UserAdminDto extends UserPublicDto {
    private String email;
    private String phone;
    private String address;
    private String city;
    private String country;
    private LocalDateTime createdAt;

    /**
     * construiește o instanță de UserAdminDto și inițializează datele de care aceasta are nevoie
     */
    public UserAdminDto() {
    }

    /**
     * construiește o instanță de UserAdminDto și inițializează datele de care aceasta are nevoie
     */
    public UserAdminDto(User user) {
        super(user);
        this.email = user.getEmail();
        this.phone = user.getPhone();
        this.address = user.getAddress();
        this.city = user.getCity();
        this.country = user.getCountry();
        this.createdAt = user.getCreatedAt();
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
     * oferă acces la numărul de telefon din această înregistrare
     */
    public String getPhone() {
        return phone;
    }

    /**
     * actualizează numărul de telefon pentru această înregistrare
     */
    public void setPhone(String phone) {
        this.phone = phone;
    }

    /**
     * oferă acces la adresa din această înregistrare
     */
    public String getAddress() {
        return address;
    }

    /**
     * actualizează adresa pentru această înregistrare
     */
    public void setAddress(String address) {
        this.address = address;
    }

    /**
     * oferă acces la orașul din această înregistrare
     */
    public String getCity() {
        return city;
    }

    /**
     * actualizează orașul pentru această înregistrare
     */
    public void setCity(String city) {
        this.city = city;
    }

    /**
     * oferă acces la țara din această înregistrare
     */
    public String getCountry() {
        return country;
    }

    /**
     * actualizează țara pentru această înregistrare
     */
    public void setCountry(String country) {
        this.country = country;
    }

    /**
     * oferă acces la data creării din această înregistrare
     */
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    /**
     * actualizează data creării pentru această înregistrare
     */
    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
