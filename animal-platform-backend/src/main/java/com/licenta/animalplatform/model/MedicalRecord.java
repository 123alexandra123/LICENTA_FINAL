package com.licenta.animalplatform.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * păstrează informațiile unei consultații și recomandările medicale asociate unui animal
 */
@Entity
@Table(name = "medical_records")
public class MedicalRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long animalId;

    @Column(nullable = false)
    private Integer vetId;

    @Column(nullable = false)
    private LocalDateTime recordDate;

    @Column(nullable = false, length = 100)
    private String recordType;

    @Column(length = 2000)
    private String symptoms;

    @Column(length = 2000)
    private String diagnosis;

    @Column(length = 2000)
    private String treatment;

    @Column(length = 2000)
    private String notes;

    private Double temperature;

    private Double weight;

    @Column(length = 500)
    private String medications;

    private LocalDateTime nextVisitDate;


    private Boolean isAiDiagnosis;

    private Double aiConfidence;

    /**
     * construiește o instanță de MedicalRecord și inițializează datele de care aceasta are nevoie
     */
    public MedicalRecord() {
        this.recordDate = LocalDateTime.now();
        this.isAiDiagnosis = false;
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
     * oferă acces la identificatorul animalului din această înregistrare
     */
    public Long getAnimalId() {
        return animalId;
    }

    /**
     * actualizează identificatorul animalului pentru această înregistrare
     */
    public void setAnimalId(Long animalId) {
        this.animalId = animalId;
    }

    /**
     * oferă acces la identificatorul medicului veterinar din această înregistrare
     */
    public Integer getVetId() {
        return vetId;
    }

    /**
     * actualizează identificatorul medicului veterinar pentru această înregistrare
     */
    public void setVetId(Integer vetId) {
        this.vetId = vetId;
    }

    /**
     * oferă acces la data înregistrării din această înregistrare
     */
    public LocalDateTime getRecordDate() {
        return recordDate;
    }

    /**
     * actualizează data înregistrării pentru această înregistrare
     */
    public void setRecordDate(LocalDateTime recordDate) {
        this.recordDate = recordDate;
    }

    /**
     * oferă acces la tipul înregistrării din această înregistrare
     */
    public String getRecordType() {
        return recordType;
    }

    /**
     * actualizează tipul înregistrării pentru această înregistrare
     */
    public void setRecordType(String recordType) {
        this.recordType = recordType;
    }

    /**
     * oferă acces la simptomele din această înregistrare
     */
    public String getSymptoms() {
        return symptoms;
    }

    /**
     * actualizează simptomele pentru această înregistrare
     */
    public void setSymptoms(String symptoms) {
        this.symptoms = symptoms;
    }

    /**
     * oferă acces la diagnosticul din această înregistrare
     */
    public String getDiagnosis() {
        return diagnosis;
    }

    /**
     * actualizează diagnosticul pentru această înregistrare
     */
    public void setDiagnosis(String diagnosis) {
        this.diagnosis = diagnosis;
    }

    /**
     * oferă acces la tratamentul din această înregistrare
     */
    public String getTreatment() {
        return treatment;
    }

    /**
     * actualizează tratamentul pentru această înregistrare
     */
    public void setTreatment(String treatment) {
        this.treatment = treatment;
    }

    /**
     * oferă acces la observațiile din această înregistrare
     */
    public String getNotes() {
        return notes;
    }

    /**
     * actualizează observațiile pentru această înregistrare
     */
    public void setNotes(String notes) {
        this.notes = notes;
    }

    /**
     * oferă acces la temperatura din această înregistrare
     */
    public Double getTemperature() {
        return temperature;
    }

    /**
     * actualizează temperatura pentru această înregistrare
     */
    public void setTemperature(Double temperature) {
        this.temperature = temperature;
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
     * oferă acces la medicamentele recomandate din această înregistrare
     */
    public String getMedications() {
        return medications;
    }

    /**
     * actualizează medicamentele recomandate pentru această înregistrare
     */
    public void setMedications(String medications) {
        this.medications = medications;
    }

    /**
     * oferă acces la data următoarei consultații din această înregistrare
     */
    public LocalDateTime getNextVisitDate() {
        return nextVisitDate;
    }

    /**
     * actualizează data următoarei consultații pentru această înregistrare
     */
    public void setNextVisitDate(LocalDateTime nextVisitDate) {
        this.nextVisitDate = nextVisitDate;
    }

    /**
     * oferă acces la originea automată a diagnosticului din această înregistrare
     */
    public Boolean getIsAiDiagnosis() {
        return isAiDiagnosis;
    }

    /**
     * actualizează originea automată a diagnosticului pentru această înregistrare
     */
    public void setIsAiDiagnosis(Boolean isAiDiagnosis) {
        this.isAiDiagnosis = isAiDiagnosis;
    }

    /**
     * oferă acces la gradul de încredere al diagnosticului AI din această înregistrare
     */
    public Double getAiConfidence() {
        return aiConfidence;
    }

    /**
     * actualizează gradul de încredere al diagnosticului AI pentru această înregistrare
     */
    public void setAiConfidence(Double aiConfidence) {
        this.aiConfidence = aiConfidence;
    }
}
