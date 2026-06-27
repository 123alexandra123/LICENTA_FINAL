package com.licenta.animalplatform.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * reprezinta contul unui utilizator si informatiile sale de profil
 */
@Entity
@Table(name = "users")
public class User {

    private static final String DEFAULT_AVATAR_URL = "/Dog-Face-icon.png";
    private static final String LEGACY_DEFAULT_AVATAR_URL = "/uploads/avatars/Dog-Face-icon.png";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false, unique = true, length = 50)
    private String username;

    @Column(nullable = false, unique = true, length = 100)
    private String email;

    @Column(nullable = false, length = 255)
    private String password;

    @Column(nullable = false, length = 20)
    private String role = "USER";
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();


    @Column(name = "first_name", length = 50)
    private String firstName;

    @Column(name = "last_name", length = 50)
    private String lastName;

    @Column(length = 20)
    private String phone;

    @Column(length = 255)
    private String address;

    @Column(length = 100)
    private String city;

    @Column(length = 100)
    private String country;

    @Column(length = 500)
    private String avatar;

    @Column(name = "reset_password_token", length = 120)
    private String resetPasswordToken;

    @Column(name = "reset_password_token_expiry")
    private LocalDateTime resetPasswordTokenExpiry;

    /**
     * construieste un cont gol folosit de JPA la citirea datelor din baza de date
     */
    public User() {}

    /**
     * construieste un cont cu datele principale de autentificare
     *
     * @param username numele de utilizator al contului
     * @param email adresa de e-mail a contului
     * @param password parola contului, de obicei deja criptata inainte de salvare
     * @param role rolul utilizatorului in aplicatie
     */
    public User(String username, String email, String password, String role) {
        this.username = username;
        this.email = email;
        this.password = password;
        this.role = role;
    }

    /**
     * ofera acces la identificatorul utilizatorului
     *
     * @return identificatorul utilizatorului
     */
    public Integer getId() {
        return id;
    }

    /**
     * actualizeaza identificatorul utilizatorului
     *
     * @param id identificatorul utilizatorului
     */
    public void setId(Integer id) {
        this.id = id;
    }

    /**
     * ofera acces la numele de utilizator
     *
     * @return username-ul contului
     */
    public String getUsername() {
        return username;
    }

    /**
     * actualizeaza numele de utilizator
     *
     * @param username username-ul contului
     */
    public void setUsername(String username) {
        this.username = username;
    }

    /**
     * ofera acces la adresa de e-mail a contului
     *
     * @return adresa de e-mail a utilizatorului
     */
    public String getEmail() {
        return email;
    }

    /**
     * actualizeaza adresa de e-mail a contului
     *
     * @param email adresa de e-mail a utilizatorului
     */
    public void setEmail(String email) {
        this.email = email;
    }

    /**
     * ofera acces la parola salvata pentru cont
     *
     * @return parola contului, de regula in forma criptata
     */
    public String getPassword() {
        return password;
    }

    /**
     * actualizeaza parola salvata pentru cont
     *
     * @param password parola contului, de regula in forma criptata
     */
    public void setPassword(String password) {
        this.password = password;
    }

    /**
     * ofera acces la rolul utilizatorului
     *
     * @return rolul utilizatorului in aplicatie
     */
    public String getRole() {
        return role;
    }

    /**
     * actualizeaza rolul utilizatorului
     *
     * @param role rolul utilizatorului in aplicatie
     */
    public void setRole(String role) {
        this.role = role;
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
     * ofera acces la adresa fotografiei de profil
     *
     * @return adresa avatarului, normalizata inainte de afisare
     */
    public String getAvatar() {
        return normalizeAvatar(avatar);
    }

    /**
     * actualizeaza adresa fotografiei de profil
     *
     * @param avatar adresa avatarului care trebuie salvata
     */
    public void setAvatar(String avatar) {
        this.avatar = normalizeAvatar(avatar);
    }

    /**
     * curata adresa avatarului inainte ca profilul sa fie salvat sau actualizat
     */
    @PrePersist
    @PreUpdate
    private void normalizeAvatarBeforeSave() {
        avatar = normalizeAvatar(avatar);
    }

    /**
     * elimina valorile vechi folosite pentru fotografia de profil implicita
     *
     * @param avatar adresa avatarului care trebuie verificata
     * @return adresa avatarului in forma acceptata de aplicatie
     */
    private String normalizeAvatar(String avatar) {
        if (LEGACY_DEFAULT_AVATAR_URL.equals(avatar)) {
            return DEFAULT_AVATAR_URL;
        }
        return avatar;
    }

    /**
     * ofera acces la tokenul de resetare a parolei
     *
     * @return tokenul temporar folosit la resetarea parolei
     */
    public String getResetPasswordToken() {
        return resetPasswordToken;
    }

    /**
     * actualizeaza tokenul de resetare a parolei
     *
     * @param resetPasswordToken tokenul temporar folosit la resetarea parolei
     */
    public void setResetPasswordToken(String resetPasswordToken) {
        this.resetPasswordToken = resetPasswordToken;
    }

    /**
     * ofera acces la data expirarii tokenului de resetare
     *
     * @return momentul pana la care tokenul de resetare este valabil
     */
    public LocalDateTime getResetPasswordTokenExpiry() {
        return resetPasswordTokenExpiry;
    }

    /**
     * actualizeaza data expirarii tokenului de resetare
     *
     * @param resetPasswordTokenExpiry momentul pana la care tokenul de resetare este valabil
     */
    public void setResetPasswordTokenExpiry(LocalDateTime resetPasswordTokenExpiry) {
        this.resetPasswordTokenExpiry = resetPasswordTokenExpiry;
    }
}
