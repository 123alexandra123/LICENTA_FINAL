package com.licenta.animalplatform.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * reprezintă contul unui utilizator și informațiile sale de profil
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
     * construiește o instanță de User și inițializează datele de care aceasta are nevoie
     */
    public User() {}

    /**
     * construiește o instanță de User și inițializează datele de care aceasta are nevoie
     */
    public User(String username, String email, String password, String role) {
        this.username = username;
        this.email = email;
        this.password = password;
        this.role = role;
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
     * oferă acces la adresa fotografiei de profil din această înregistrare
     */
    public String getAvatar() {
        return normalizeAvatar(avatar);
    }

    /**
     * actualizează adresa fotografiei de profil pentru această înregistrare
     */
    public void setAvatar(String avatar) {
        this.avatar = normalizeAvatar(avatar);
    }

    /**
     * curăță adresa avatarului înainte ca profilul să fie salvat sau actualizat
     */
    @PrePersist
    @PreUpdate
    private void normalizeAvatarBeforeSave() {
        avatar = normalizeAvatar(avatar);
    }

    /**
     * elimină valorile goale sau nevalide folosite pentru fotografia de profil
     */
    private String normalizeAvatar(String avatar) {
        if (LEGACY_DEFAULT_AVATAR_URL.equals(avatar)) {
            return DEFAULT_AVATAR_URL;
        }
        return avatar;
    }

    /**
     * oferă acces la tokenul de resetare a parolei din această înregistrare
     */
    public String getResetPasswordToken() {
        return resetPasswordToken;
    }

    /**
     * actualizează tokenul de resetare a parolei pentru această înregistrare
     */
    public void setResetPasswordToken(String resetPasswordToken) {
        this.resetPasswordToken = resetPasswordToken;
    }

    /**
     * oferă acces la data expirării tokenului de resetare din această înregistrare
     */
    public LocalDateTime getResetPasswordTokenExpiry() {
        return resetPasswordTokenExpiry;
    }

    /**
     * actualizează data expirării tokenului de resetare pentru această înregistrare
     */
    public void setResetPasswordTokenExpiry(LocalDateTime resetPasswordTokenExpiry) {
        this.resetPasswordTokenExpiry = resetPasswordTokenExpiry;
    }
}
