package com.licenta.animalplatform.model;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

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


    public Animal() {
        this.dateArrived = LocalDate.now();
        this.status = "Available";
    }

    public Animal(String name, String species, String breed, Integer age, String gender) {
        this();
        this.name = name;
        this.species = species;
        this.breed = breed;
        this.setAge(age);
        this.gender = gender;
    }


    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getSpecies() {
        return species;
    }

    public void setSpecies(String species) {
        this.species = species;
    }

    public String getBreed() {
        return breed;
    }

    public void setBreed(String breed) {
        this.breed = breed;
    }

    public Integer getAge() {
        return calculateAgeFromBirthDate();
    }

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

    public Integer getBirthYear() {
        return birthYear;
    }

    public void setBirthYear(Integer birthYear) {
        this.birthYear = birthYear;
    }

    public Integer getBirthMonth() {
        return birthMonth;
    }

    public void setBirthMonth(Integer birthMonth) {
        this.birthMonth = birthMonth;
    }

    public Integer getBirthDay() {
        return birthDay;
    }

    public void setBirthDay(Integer birthDay) {
        this.birthDay = birthDay;
    }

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

    public String getGender() {
        return gender;
    }

    public void setGender(String gender) {
        this.gender = gender;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public LocalDate getDateArrived() {
        return dateArrived;
    }

    public void setDateArrived(LocalDate dateArrived) {
        this.dateArrived = dateArrived;
    }

    public Double getWeight() {
        return weight;
    }

    public void setWeight(Double weight) {
        this.weight = weight;
    }

    public String getColor() {
        return color;
    }

    public void setColor(String color) {
        this.color = color;
    }

    public Boolean getVaccinated() {
        return vaccinated;
    }

    public void setVaccinated(Boolean vaccinated) {
        this.vaccinated = vaccinated;
    }

    public Boolean getNeutered() {
        return neutered;
    }

    public void setNeutered(Boolean neutered) {
        this.neutered = neutered;
    }
}
