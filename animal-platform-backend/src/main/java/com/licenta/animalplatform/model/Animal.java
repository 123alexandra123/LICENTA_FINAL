package com.licenta.animalplatform.model;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * reprezinta un animal publicat in platforma, impreuna cu datele sale descriptive si starea adoptiei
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
     * construieste un animal nou cu data sosirii de astazi si statusul initial disponibil
     */
    public Animal() {
        this.dateArrived = LocalDate.now();
        this.status = "Available";
    }

    /**
     * construieste un animal nou cu datele principale completate
     *
     * @param name numele animalului
     * @param species specia animalului
     * @param breed rasa animalului
     * @param age varsta animalului exprimata in luni
     * @param gender sexul animalului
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
     * ofera acces la identificatorul animalului
     *
     * @return identificatorul animalului
     */
    public Long getId() {
        return id;
    }

    /**
     * actualizeaza identificatorul animalului
     *
     * @param id identificatorul animalului
     */
    public void setId(Long id) {
        this.id = id;
    }

    /**
     * ofera acces la numele animalului
     *
     * @return numele animalului
     */
    public String getName() {
        return name;
    }

    /**
     * actualizeaza numele animalului
     *
     * @param name numele animalului
     */
    public void setName(String name) {
        this.name = name;
    }

    /**
     * ofera acces la specia animalului
     *
     * @return specia animalului
     */
    public String getSpecies() {
        return species;
    }

    /**
     * actualizeaza specia animalului
     *
     * @param species specia animalului
     */
    public void setSpecies(String species) {
        this.species = species;
    }

    /**
     * ofera acces la rasa animalului
     *
     * @return rasa animalului
     */
    public String getBreed() {
        return breed;
    }

    /**
     * actualizeaza rasa animalului
     *
     * @param breed rasa animalului
     */
    public void setBreed(String breed) {
        this.breed = breed;
    }

    /**
     * calculeaza si intoarce varsta animalului pe baza datei de nastere salvate
     *
     * @return varsta animalului exprimata in luni, sau null daca data nasterii nu este completa
     */
    public Integer getAge() {
        return calculateAgeFromBirthDate();
    }

    /**
     * actualizeaza varsta animalului si o transforma in componente de data de nastere
     *
     * @param age varsta animalului exprimata in luni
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
     * ofera acces la anul nasterii animalului
     *
     * @return anul nasterii animalului
     */
    public Integer getBirthYear() {
        return birthYear;
    }

    /**
     * actualizeaza anul nasterii animalului
     *
     * @param birthYear anul nasterii animalului
     */
    public void setBirthYear(Integer birthYear) {
        this.birthYear = birthYear;
    }

    /**
     * ofera acces la luna nasterii animalului
     *
     * @return luna nasterii animalului
     */
    public Integer getBirthMonth() {
        return birthMonth;
    }

    /**
     * actualizeaza luna nasterii animalului
     *
     * @param birthMonth luna nasterii animalului
     */
    public void setBirthMonth(Integer birthMonth) {
        this.birthMonth = birthMonth;
    }

    /**
     * ofera acces la ziua nasterii animalului
     *
     * @return ziua nasterii animalului
     */
    public Integer getBirthDay() {
        return birthDay;
    }

    /**
     * actualizeaza ziua nasterii animalului
     *
     * @param birthDay ziua nasterii animalului
     */
    public void setBirthDay(Integer birthDay) {
        this.birthDay = birthDay;
    }

    /**
     * calculeaza varsta animalului folosind componentele disponibile ale datei de nastere
     *
     * @return varsta animalului exprimata in luni, sau null daca data nu poate fi calculata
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
     * ofera acces la sexul animalului
     *
     * @return sexul animalului
     */
    public String getGender() {
        return gender;
    }

    /**
     * actualizeaza sexul animalului
     *
     * @param gender sexul animalului
     */
    public void setGender(String gender) {
        this.gender = gender;
    }

    /**
     * ofera acces la descrierea animalului
     *
     * @return descrierea animalului
     */
    public String getDescription() {
        return description;
    }

    /**
     * actualizeaza descrierea animalului
     *
     * @param description descrierea animalului
     */
    public void setDescription(String description) {
        this.description = description;
    }

    /**
     * ofera acces la adresa imaginii animalului
     *
     * @return adresa imaginii animalului
     */
    public String getImageUrl() {
        return imageUrl;
    }

    /**
     * actualizeaza adresa imaginii animalului
     *
     * @param imageUrl adresa imaginii animalului
     */
    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    /**
     * ofera acces la statusul animalului
     *
     * @return statusul animalului in fluxul de adoptie
     */
    public String getStatus() {
        return status;
    }

    /**
     * actualizeaza statusul animalului
     *
     * @param status statusul animalului in fluxul de adoptie
     */
    public void setStatus(String status) {
        this.status = status;
    }

    /**
     * ofera acces la data sosirii animalului in platforma
     *
     * @return data la care animalul a fost adaugat in platforma
     */
    public LocalDate getDateArrived() {
        return dateArrived;
    }

    /**
     * actualizeaza data sosirii animalului in platforma
     *
     * @param dateArrived data la care animalul a fost adaugat in platforma
     */
    public void setDateArrived(LocalDate dateArrived) {
        this.dateArrived = dateArrived;
    }

    /**
     * ofera acces la greutatea animalului
     *
     * @return greutatea animalului
     */
    public Double getWeight() {
        return weight;
    }

    /**
     * actualizeaza greutatea animalului
     *
     * @param weight greutatea animalului
     */
    public void setWeight(Double weight) {
        this.weight = weight;
    }

    /**
     * ofera acces la culoarea animalului
     *
     * @return culoarea animalului
     */
    public String getColor() {
        return color;
    }

    /**
     * actualizeaza culoarea animalului
     *
     * @param color culoarea animalului
     */
    public void setColor(String color) {
        this.color = color;
    }

    /**
     * ofera acces la starea vaccinarii animalului
     *
     * @return true daca animalul este vaccinat, false daca nu este, sau null daca informatia lipseste
     */
    public Boolean getVaccinated() {
        return vaccinated;
    }

    /**
     * actualizeaza starea vaccinarii animalului
     *
     * @param vaccinated starea vaccinarii animalului
     */
    public void setVaccinated(Boolean vaccinated) {
        this.vaccinated = vaccinated;
    }

    /**
     * ofera acces la starea sterilizarii animalului
     *
     * @return true daca animalul este sterilizat, false daca nu este, sau null daca informatia lipseste
     */
    public Boolean getNeutered() {
        return neutered;
    }

    /**
     * actualizeaza starea sterilizarii animalului
     *
     * @param neutered starea sterilizarii animalului
     */
    public void setNeutered(Boolean neutered) {
        this.neutered = neutered;
    }
}
