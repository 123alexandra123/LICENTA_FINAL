package com.licenta.animalplatform.dto;

/**
 * grupează informațiile necesare pentru crearea unui cont nou
 */
public class RegisterRequest {
    private String username;
    private String email;
    private String password;
    private String role;
    private String firstName;
    private String lastName;
    private String phone;
    private String address;
    private String city;
    private String country;

    /**
     * oferă acces la numele de utilizator din această înregistrare
     */
    public String getUsername() { return username; }

    /**
     * actualizează numele de utilizator pentru această înregistrare
     */
    public void setUsername(String username) { this.username = username; }

    /**
     * oferă acces la adresa de e-mail din această înregistrare
     */
    public String getEmail() { return email; }

    /**
     * actualizează adresa de e-mail pentru această înregistrare
     */
    public void setEmail(String email) { this.email = email; }

    /**
     * oferă acces la parola din această înregistrare
     */
    public String getPassword() { return password; }

    /**
     * actualizează parola pentru această înregistrare
     */
    public void setPassword(String password) { this.password = password; }

    /**
     * oferă acces la rolul din această înregistrare
     */
    public String getRole() { return role; }

    /**
     * actualizează rolul pentru această înregistrare
     */
    public void setRole(String role) { this.role = role; }

    /**
     * oferă acces la prenumele din această înregistrare
     */
    public String getFirstName() { return firstName; }

    /**
     * actualizează prenumele pentru această înregistrare
     */
    public void setFirstName(String firstName) { this.firstName = firstName; }

    /**
     * oferă acces la numele de familie din această înregistrare
     */
    public String getLastName() { return lastName; }

    /**
     * actualizează numele de familie pentru această înregistrare
     */
    public void setLastName(String lastName) { this.lastName = lastName; }

    /**
     * oferă acces la numărul de telefon din această înregistrare
     */
    public String getPhone() { return phone; }

    /**
     * actualizează numărul de telefon pentru această înregistrare
     */
    public void setPhone(String phone) { this.phone = phone; }

    /**
     * oferă acces la adresa din această înregistrare
     */
    public String getAddress() { return address; }

    /**
     * actualizează adresa pentru această înregistrare
     */
    public void setAddress(String address) { this.address = address; }

    /**
     * oferă acces la orașul din această înregistrare
     */
    public String getCity() { return city; }

    /**
     * actualizează orașul pentru această înregistrare
     */
    public void setCity(String city) { this.city = city; }

    /**
     * oferă acces la țara din această înregistrare
     */
    public String getCountry() { return country; }

    /**
     * actualizează țara pentru această înregistrare
     */
    public void setCountry(String country) { this.country = country; }
}
