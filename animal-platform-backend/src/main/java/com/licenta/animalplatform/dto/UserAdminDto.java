package com.licenta.animalplatform.dto;

import com.licenta.animalplatform.model.User;
import java.time.LocalDateTime;

/**
 * ofera administratorului datele de profil necesare pentru gestionarea unui utilizator, fara a expune parola
 */
public class UserAdminDto extends UserPublicDto {
    private String email;
    private String phone;
    private String address;
    private String city;
    private String country;
    private LocalDateTime createdAt;

    /**
     * construieste un obiect gol folosit de framework la serializare si deserializare
     */
    public UserAdminDto() {
    }

    /**
     * construieste profilul administrativ pornind de la entitatea utilizatorului
     *
     * @param user utilizatorul din care se preiau datele vizibile pentru administrator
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
     * ofera acces la adresa de e-mail a utilizatorului
     *
     * @return adresa de e-mail a utilizatorului
     */
    public String getEmail() {
        return email;
    }

    /**
     * actualizeaza adresa de e-mail a utilizatorului
     *
     * @param email adresa de e-mail a utilizatorului
     */
    public void setEmail(String email) {
        this.email = email;
    }

    /**
     * ofera acces la numarul de telefon al utilizatorului
     *
     * @return numarul de telefon al utilizatorului
     */
    public String getPhone() {
        return phone;
    }

    /**
     * actualizeaza numarul de telefon al utilizatorului
     *
     * @param phone numarul de telefon al utilizatorului
     */
    public void setPhone(String phone) {
        this.phone = phone;
    }

    /**
     * ofera acces la adresa utilizatorului
     *
     * @return adresa utilizatorului
     */
    public String getAddress() {
        return address;
    }

    /**
     * actualizeaza adresa utilizatorului
     *
     * @param address adresa utilizatorului
     */
    public void setAddress(String address) {
        this.address = address;
    }

    /**
     * ofera acces la orasul utilizatorului
     *
     * @return orasul utilizatorului
     */
    public String getCity() {
        return city;
    }

    /**
     * actualizeaza orasul utilizatorului
     *
     * @param city orasul utilizatorului
     */
    public void setCity(String city) {
        this.city = city;
    }

    /**
     * ofera acces la tara utilizatorului
     *
     * @return tara utilizatorului
     */
    public String getCountry() {
        return country;
    }

    /**
     * actualizeaza tara utilizatorului
     *
     * @param country tara utilizatorului
     */
    public void setCountry(String country) {
        this.country = country;
    }

    /**
     * ofera acces la data crearii contului
     *
     * @return data la care a fost creat contul
     */
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    /**
     * actualizeaza data crearii contului
     *
     * @param createdAt data la care a fost creat contul
     */
    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
