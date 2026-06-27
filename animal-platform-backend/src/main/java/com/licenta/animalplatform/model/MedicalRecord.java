package com.licenta.animalplatform.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * pastreaza informatiile unei consultatii si recomandarile medicale asociate unui animal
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
     * construieste o instanta de MedicalRecord si initializeaza datele de care aceasta are nevoie
     */
    public MedicalRecord() {
        this.recordDate = LocalDateTime.now();
        this.isAiDiagnosis = false;
    }

    /**
     * ofera acces la identificatorul din aceasta inregistrare
     *
     * @return id-ul fisei medicale din baza de date
     */
    public Long getId() {
        return id;
    }

    /**
     * actualizeaza identificatorul pentru aceasta inregistrare
     *
     * @param id id-ul fisei medicale primit din baza de date
     */
    public void setId(Long id) {
        this.id = id;
    }

    /**
     * ofera acces la identificatorul animalului din aceasta inregistrare
     *
     * @return id-ul animalului pentru care este creata fisa
     */
    public Long getAnimalId() {
        return animalId;
    }

    /**
     * actualizeaza identificatorul animalului pentru aceasta inregistrare
     *
     * @param animalId id-ul animalului pentru care se salveaza fisa
     */
    public void setAnimalId(Long animalId) {
        this.animalId = animalId;
    }

    /**
     * ofera acces la identificatorul medicului veterinar din aceasta inregistrare
     *
     * @return id-ul medicului veterinar care completeaza fisa
     */
    public Integer getVetId() {
        return vetId;
    }

    /**
     * actualizeaza identificatorul medicului veterinar pentru aceasta inregistrare
     *
     * @param vetId id-ul medicului veterinar asociat fisei
     */
    public void setVetId(Integer vetId) {
        this.vetId = vetId;
    }

    /**
     * ofera acces la data inregistrarii din aceasta inregistrare
     *
     * @return data si ora la care a fost creata fisa medicala
     */
    public LocalDateTime getRecordDate() {
        return recordDate;
    }

    /**
     * actualizeaza data inregistrarii pentru aceasta inregistrare
     *
     * @param recordDate data si ora care trebuie salvate pentru fisa
     */
    public void setRecordDate(LocalDateTime recordDate) {
        this.recordDate = recordDate;
    }

    /**
     * ofera acces la tipul inregistrarii din aceasta inregistrare
     *
     * @return tipul fisei, de exemplu consultatie, vaccin sau control
     */
    public String getRecordType() {
        return recordType;
    }

    /**
     * actualizeaza tipul inregistrarii pentru aceasta inregistrare
     *
     * @param recordType tipul fisei medicale completate
     */
    public void setRecordType(String recordType) {
        this.recordType = recordType;
    }

    /**
     * ofera acces la simptomele din aceasta inregistrare
     *
     * @return simptomele observate la animal
     */
    public String getSymptoms() {
        return symptoms;
    }

    /**
     * actualizeaza simptomele pentru aceasta inregistrare
     *
     * @param symptoms simptomele care trebuie trecute in fisa
     */
    public void setSymptoms(String symptoms) {
        this.symptoms = symptoms;
    }

    /**
     * ofera acces la diagnosticul din aceasta inregistrare
     *
     * @return diagnosticul notat pentru animal
     */
    public String getDiagnosis() {
        return diagnosis;
    }

    /**
     * actualizeaza diagnosticul pentru aceasta inregistrare
     *
     * @param diagnosis diagnosticul care trebuie salvat in fisa
     */
    public void setDiagnosis(String diagnosis) {
        this.diagnosis = diagnosis;
    }

    /**
     * ofera acces la tratamentul din aceasta inregistrare
     *
     * @return tratamentul recomandat pentru animal
     */
    public String getTreatment() {
        return treatment;
    }

    /**
     * actualizeaza tratamentul pentru aceasta inregistrare
     *
     * @param treatment tratamentul care trebuie salvat in fisa
     */
    public void setTreatment(String treatment) {
        this.treatment = treatment;
    }

    /**
     * ofera acces la observatiile din aceasta inregistrare
     *
     * @return observatiile suplimentare notate de medic
     */
    public String getNotes() {
        return notes;
    }

    /**
     * actualizeaza observatiile pentru aceasta inregistrare
     *
     * @param notes observatiile suplimentare care trebuie salvate
     */
    public void setNotes(String notes) {
        this.notes = notes;
    }

    /**
     * ofera acces la temperatura din aceasta inregistrare
     *
     * @return temperatura animalului, daca a fost completata
     */
    public Double getTemperature() {
        return temperature;
    }

    /**
     * actualizeaza temperatura pentru aceasta inregistrare
     *
     * @param temperature temperatura animalului care trebuie salvata
     */
    public void setTemperature(Double temperature) {
        this.temperature = temperature;
    }

    /**
     * ofera acces la greutatea din aceasta inregistrare
     *
     * @return greutatea animalului, daca a fost completata
     */
    public Double getWeight() {
        return weight;
    }

    /**
     * actualizeaza greutatea pentru aceasta inregistrare
     *
     * @param weight greutatea animalului care trebuie salvata
     */
    public void setWeight(Double weight) {
        this.weight = weight;
    }

    /**
     * ofera acces la medicamentele recomandate din aceasta inregistrare
     *
     * @return medicamentele recomandate pentru animal
     */
    public String getMedications() {
        return medications;
    }

    /**
     * actualizeaza medicamentele recomandate pentru aceasta inregistrare
     *
     * @param medications lista sau descrierea medicamentelor recomandate
     */
    public void setMedications(String medications) {
        this.medications = medications;
    }

    /**
     * ofera acces la data urmatoarei consultatii din aceasta inregistrare
     *
     * @return data urmatoarei vizite, daca a fost stabilita
     */
    public LocalDateTime getNextVisitDate() {
        return nextVisitDate;
    }

    /**
     * actualizeaza data urmatoarei consultatii pentru aceasta inregistrare
     *
     * @param nextVisitDate data la care animalul ar trebui sa revina la control
     */
    public void setNextVisitDate(LocalDateTime nextVisitDate) {
        this.nextVisitDate = nextVisitDate;
    }

    /**
     * ofera acces la originea automata a diagnosticului din aceasta inregistrare
     *
     * @return true daca diagnosticul provine din analiza AI, altfel false
     */
    public Boolean getIsAiDiagnosis() {
        return isAiDiagnosis;
    }

    /**
     * actualizeaza originea automata a diagnosticului pentru aceasta inregistrare
     *
     * @param isAiDiagnosis true daca diagnosticul a fost generat cu ajutorul AI, altfel false
     */
    public void setIsAiDiagnosis(Boolean isAiDiagnosis) {
        this.isAiDiagnosis = isAiDiagnosis;
    }

    /**
     * ofera acces la gradul de incredere al diagnosticului AI din aceasta inregistrare
     *
     * @return scorul de incredere al diagnosticului AI, daca exista
     */
    public Double getAiConfidence() {
        return aiConfidence;
    }

    /**
     * actualizeaza gradul de incredere al diagnosticului AI pentru aceasta inregistrare
     *
     * @param aiConfidence scorul de incredere care trebuie salvat pentru diagnosticul AI
     */
    public void setAiConfidence(Double aiConfidence) {
        this.aiConfidence = aiConfidence;
    }
}
