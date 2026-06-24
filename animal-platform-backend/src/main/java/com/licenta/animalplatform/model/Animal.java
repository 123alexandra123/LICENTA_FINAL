package com.licenta.animalplatform.model;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * reprezintă un animal publicat în platformă, împreună cu datele sale descriptive și starea adopției
 */
@Entity
@Table(name = "animals")
public class Animal {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String species;

    private String breed;

    @Column(name = "birth_year")
    private Integer birthYear;

    @Column(name = "birth_month")
    private Integer birthMonth;

    @Column(name = "birth_day")
    private Integer birthDay;

    @Column(nullable = false)
    private String gender;

    @Column(length = 1000)
    private String description;

    private String imageUrl;

    @Column(nullable = false)
    private String status;

    @Column(nullable = false)
    private LocalDate dateArrived;

    private Double weight;

    private String color;

    private Boolean vaccinated;

    private Boolean neutered;

    /**
     * construiește o instanță de Animal și inițializează datele de care aceasta are nevoie
     */
    public Animal() {
        this.dateArrived = LocalDate.now();
        this.status = "Available";
    }

    /**
     * construiește o instanță de Animal și inițializează datele de care aceasta are nevoie
     */
    public Animal(String name, String species, String breed, Integer age, String gender) {
        this();
        this.name = name;
        this.species = species;
        this.breed = breed;
        this.setAge(age);
        this.gender = gender;
    }

    /**
     * oferă acces la identificatorul din această înregistrare
     */
    public Long getId() {
        return id;
    }

    /**
     * actualizează identificatorul pentru această înregistrare
     */
    public void setId(Long id) {
        this.id = id;
    }

    /**
     * oferă acces la numele din această înregistrare
     */
    public String getName() {
        return name;
    }

    /**
     * actualizează numele pentru această înregistrare
     */
    public void setName(String name) {
        this.name = name;
    }

    /**
     * oferă acces la specia din această înregistrare
     */
    public String getSpecies() {
        return species;
    }

    /**
     * actualizează specia pentru această înregistrare
     */
    public void setSpecies(String species) {
        this.species = species;
    }

    /**
     * oferă acces la rasa din această înregistrare
     */
    public String getBreed() {
        return breed;
    }

    /**
     * actualizează rasa pentru această înregistrare
     */
    public void setBreed(String breed) {
        this.breed = breed;
    }

    /**
     * oferă acces la vârsta din această înregistrare
     */
    public Integer getAge() {
        return calculateAgeFromBirthDate();
    }

    /**
     * actualizează vârsta pentru această înregistrare
     */
    public void setAge(Integer age) {
        if (age == null) {
            this.birthYear = null;
            this.birthMonth = null;
            return;
        }

        int normalizedAge = Math.max(age, 0);

        LocalDate birth = LocalDate.now().minusMonths(normalizedAge);
        this.birthYear = birth.getYear();
        this.birthMonth = birth.getMonthValue();
        this.birthDay = birth.getDayOfMonth();
    }

    /**
     * oferă acces la anul nașterii din această înregistrare
     */
    public Integer getBirthYear() {
        return birthYear;
    }

    /**
     * actualizează anul nașterii pentru această înregistrare
     */
    public void setBirthYear(Integer birthYear) {
        this.birthYear = birthYear;
    }

    /**
     * oferă acces la luna nașterii din această înregistrare
     */
    public Integer getBirthMonth() {
        return birthMonth;
    }

    /**
     * actualizează luna nașterii pentru această înregistrare
     */
    public void setBirthMonth(Integer birthMonth) {
        this.birthMonth = birthMonth;
    }

    /**
     * oferă acces la ziua nașterii din această înregistrare
     */
    public Integer getBirthDay() {
        return birthDay;
    }

    /**
     * actualizează ziua nașterii pentru această înregistrare
     */
    public void setBirthDay(Integer birthDay) {
        this.birthDay = birthDay;
    }

    /**
     * calculează vârsta animalului folosind componentele disponibile ale datei de naștere
     */
    private Integer calculateAgeFromBirthDate() {
        if (birthYear == null || birthMonth == null || birthDay == null) {
            return null;
        }

        if (birthMonth < 1 || birthMonth > 12 || birthDay < 1 || birthDay > 31) {
            return null;
        }

        LocalDate birthDate;
        try {
            birthDate = LocalDate.of(birthYear, birthMonth, birthDay);
        } catch (RuntimeException ex) {
            return null;
        }

        LocalDate now = LocalDate.now();
        if (birthDate.isAfter(now)) {
            return 0;
        }

        long months = ChronoUnit.MONTHS.between(birthDate, now);
        return (int) months;
    }

    /**
     * oferă acces la sexul din această înregistrare
     */
    public String getGender() {
        return gender;
    }

    /**
     * actualizează sexul pentru această înregistrare
     */
    public void setGender(String gender) {
        this.gender = gender;
    }

    /**
     * oferă acces la descrierea din această înregistrare
     */
    public String getDescription() {
        return description;
    }

    /**
     * actualizează descrierea pentru această înregistrare
     */
    public void setDescription(String description) {
        this.description = description;
    }

    /**
     * oferă acces la adresa imaginii din această înregistrare
     */
    public String getImageUrl() {
        return imageUrl;
    }

    /**
     * actualizează adresa imaginii pentru această înregistrare
     */
    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    /**
     * oferă acces la starea din această înregistrare
     */
    public String getStatus() {
        return status;
    }

    /**
     * actualizează starea pentru această înregistrare
     */
    public void setStatus(String status) {
        this.status = status;
    }

    /**
     * oferă acces la data sosirii din această înregistrare
     */
    public LocalDate getDateArrived() {
        return dateArrived;
    }

    /**
     * actualizează data sosirii pentru această înregistrare
     */
    public void setDateArrived(LocalDate dateArrived) {
        this.dateArrived = dateArrived;
    }

    /**
     * oferă acces la greutatea din această înregistrare
     */
    public Double getWeight() {
        return weight;
    }

    /**
     * actualizează greutatea pentru această înregistrare
     */
    public void setWeight(Double weight) {
        this.weight = weight;
    }

    /**
     * oferă acces la culoarea din această înregistrare
     */
    public String getColor() {
        return color;
    }

    /**
     * actualizează culoarea pentru această înregistrare
     */
    public void setColor(String color) {
        this.color = color;
    }

    /**
     * oferă acces la starea vaccinării din această înregistrare
     */
    public Boolean getVaccinated() {
        return vaccinated;
    }

    /**
     * actualizează starea vaccinării pentru această înregistrare
     */
    public void setVaccinated(Boolean vaccinated) {
        this.vaccinated = vaccinated;
    }

    /**
     * oferă acces la starea sterilizării din această înregistrare
     */
    public Boolean getNeutered() {
        return neutered;
    }

    /**
     * actualizează starea sterilizării pentru această înregistrare
     */
    public void setNeutered(Boolean neutered) {
        this.neutered = neutered;
    }
}
