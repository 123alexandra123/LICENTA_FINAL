package com.licenta.animalplatform.dto;

/**
 * grupeaza informatiile necesare pentru crearea unui cont nou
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
     * ofera acces la numele de utilizator ales la inregistrare
     *
     * @return username-ul completat in formular
     */
    public String getUsername() { return username; }

    /**
     * actualizeaza numele de utilizator ales la inregistrare
     *
     * @param username username-ul completat in formular
     */
    public void setUsername(String username) { this.username = username; }

    /**
     * ofera acces la adresa de e-mail folosita pentru cont
     *
     * @return adresa de e-mail completata in formular
     */
    public String getEmail() { return email; }

    /**
     * actualizeaza adresa de e-mail folosita pentru cont
     *
     * @param email adresa de e-mail completata in formular
     */
    public void setEmail(String email) { this.email = email; }

    /**
     * ofera acces la parola aleasa pentru cont
     *
     * @return parola completata in formular
     */
    public String getPassword() { return password; }

    /**
     * actualizeaza parola aleasa pentru cont
     *
     * @param password parola completata in formular
     */
    public void setPassword(String password) { this.password = password; }

    /**
     * ofera acces la rolul cerut pentru cont
     *
     * @return rolul contului
     */
    public String getRole() { return role; }

    /**
     * actualizeaza rolul cerut pentru cont
     *
     * @param role rolul contului
     */
    public void setRole(String role) { this.role = role; }

    /**
     * ofera acces la prenumele utilizatorului
     *
     * @return prenumele completat in formular
     */
    public String getFirstName() { return firstName; }

    /**
     * actualizeaza prenumele utilizatorului
     *
     * @param firstName prenumele completat in formular
     */
    public void setFirstName(String firstName) { this.firstName = firstName; }

    /**
     * ofera acces la numele de familie al utilizatorului
     *
     * @return numele de familie completat in formular
     */
    public String getLastName() { return lastName; }

    /**
     * actualizeaza numele de familie al utilizatorului
     *
     * @param lastName numele de familie completat in formular
     */
    public void setLastName(String lastName) { this.lastName = lastName; }

    /**
     * ofera acces la numarul de telefon al utilizatorului
     *
     * @return numarul de telefon completat in formular
     */
    public String getPhone() { return phone; }

    /**
     * actualizeaza numarul de telefon al utilizatorului
     *
     * @param phone numarul de telefon completat in formular
     */
    public void setPhone(String phone) { this.phone = phone; }

    /**
     * ofera acces la adresa utilizatorului
     *
     * @return adresa completata in formular
     */
    public String getAddress() { return address; }

    /**
     * actualizeaza adresa utilizatorului
     *
     * @param address adresa completata in formular
     */
    public void setAddress(String address) { this.address = address; }

    /**
     * ofera acces la orasul utilizatorului
     *
     * @return orasul completat in formular
     */
    public String getCity() { return city; }

    /**
     * actualizeaza orasul utilizatorului
     *
     * @param city orasul completat in formular
     */
    public void setCity(String city) { this.city = city; }

    /**
     * ofera acces la tara utilizatorului
     *
     * @return tara completata in formular
     */
    public String getCountry() { return country; }

    /**
     * actualizeaza tara utilizatorului
     *
     * @param country tara completata in formular
     */
    public void setCountry(String country) { this.country = country; }
}
