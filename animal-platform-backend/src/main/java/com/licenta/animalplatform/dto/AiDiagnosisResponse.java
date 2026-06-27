package com.licenta.animalplatform.dto;

import java.util.List;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * contine rezultatul structurat intors de serviciul de diagnostic asistat de inteligenta artificiala
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class AiDiagnosisResponse {
    private String primaryDiagnosis;
    private Double confidence;
    private List<String> possibleConditions;
    private List<String> recommendedTreatments;
    private String urgencyLevel;
    private String notes;


    private String probabilityLevel;
    private String severityLevel;
    private List<String> differentialDiagnoses;
    private String aiModelVersion;

    /**
     * construieste un obiect gol folosit de framework la citirea raspunsului JSON
     */
    public AiDiagnosisResponse() {}

    /**
     * construieste raspunsul de diagnostic cu datele principale intoarse catre frontend
     *
     * @param primaryDiagnosis diagnosticul principal estimat
     * @param confidence procentul de incredere asociat diagnosticului
     * @param possibleConditions lista afectiunilor posibile
     * @param recommendedTreatments lista recomandarilor initiale
     * @param urgencyLevel nivelul de urgenta al cazului
     * @param notes observatiile explicative afisate langa rezultat
     */
    public AiDiagnosisResponse(String primaryDiagnosis, Double confidence, List<String> possibleConditions,
                              List<String> recommendedTreatments, String urgencyLevel, String notes) {
        this.primaryDiagnosis = primaryDiagnosis;
        this.confidence = confidence;
        this.possibleConditions = possibleConditions;
        this.recommendedTreatments = recommendedTreatments;
        this.urgencyLevel = urgencyLevel;
        this.notes = notes;
    }

    /**
     * ofera acces la diagnosticul principal estimat
     *
     * @return diagnosticul principal intors de model
     */
    public String getPrimaryDiagnosis() { return primaryDiagnosis; }

    /**
     * actualizeaza diagnosticul principal estimat
     *
     * @param primaryDiagnosis diagnosticul principal intors de model
     */
    public void setPrimaryDiagnosis(String primaryDiagnosis) { this.primaryDiagnosis = primaryDiagnosis; }

    /**
     * ofera acces la gradul de incredere al diagnosticului
     *
     * @return procentul de incredere calculat de model
     */
    public Double getConfidence() { return confidence; }

    /**
     * actualizeaza gradul de incredere al diagnosticului
     *
     * @param confidence procentul de incredere calculat de model
     */
    public void setConfidence(Double confidence) { this.confidence = confidence; }

    /**
     * ofera acces la afectiunile posibile
     *
     * @return lista afectiunilor posibile intoarse in rezultat
     */
    public List<String> getPossibleConditions() { return possibleConditions; }

    /**
     * actualizeaza afectiunile posibile
     *
     * @param possibleConditions lista afectiunilor posibile intoarse in rezultat
     */
    public void setPossibleConditions(List<String> possibleConditions) { this.possibleConditions = possibleConditions; }

    /**
     * ofera acces la recomandarile initiale
     *
     * @return lista recomandarilor initiale pentru caz
     */
    public List<String> getRecommendedTreatments() { return recommendedTreatments; }

    /**
     * actualizeaza recomandarile initiale
     *
     * @param recommendedTreatments lista recomandarilor initiale pentru caz
     */
    public void setRecommendedTreatments(List<String> recommendedTreatments) { this.recommendedTreatments = recommendedTreatments; }

    /**
     * ofera acces la nivelul de urgenta
     *
     * @return nivelul de urgenta calculat pentru caz
     */
    public String getUrgencyLevel() { return urgencyLevel; }

    /**
     * actualizeaza nivelul de urgenta
     *
     * @param urgencyLevel nivelul de urgenta calculat pentru caz
     */
    public void setUrgencyLevel(String urgencyLevel) { this.urgencyLevel = urgencyLevel; }

    /**
     * ofera acces la observatiile explicative ale rezultatului
     *
     * @return observatiile afisate langa diagnostic
     */
    public String getNotes() { return notes; }

    /**
     * actualizeaza observatiile explicative ale rezultatului
     *
     * @param notes observatiile afisate langa diagnostic
     */
    public void setNotes(String notes) { this.notes = notes; }

    /**
     * ofera acces la nivelul textual de probabilitate
     *
     * @return nivelul de probabilitate, de exemplu high sau medium
     */
    public String getProbabilityLevel() { return probabilityLevel; }

    /**
     * actualizeaza nivelul textual de probabilitate
     *
     * @param probabilityLevel nivelul de probabilitate, de exemplu high sau medium
     */
    public void setProbabilityLevel(String probabilityLevel) { this.probabilityLevel = probabilityLevel; }

    /**
     * ofera acces la nivelul de severitate
     *
     * @return nivelul de severitate estimat pentru caz
     */
    public String getSeverityLevel() { return severityLevel; }

    /**
     * actualizeaza nivelul de severitate
     *
     * @param severityLevel nivelul de severitate estimat pentru caz
     */
    public void setSeverityLevel(String severityLevel) { this.severityLevel = severityLevel; }

    /**
     * ofera acces la diagnosticele diferentiale
     *
     * @return lista diagnosticelor alternative luate in calcul
     */
    public List<String> getDifferentialDiagnoses() { return differentialDiagnoses; }

    /**
     * actualizeaza diagnosticele diferentiale
     *
     * @param differentialDiagnoses lista diagnosticelor alternative luate in calcul
     */
    public void setDifferentialDiagnoses(List<String> differentialDiagnoses) { this.differentialDiagnoses = differentialDiagnoses; }

    /**
     * ofera acces la versiunea modelului AI
     *
     * @return versiunea modelului care a produs rezultatul
     */
    public String getAiModelVersion() { return aiModelVersion; }

    /**
     * actualizeaza versiunea modelului AI
     *
     * @param aiModelVersion versiunea modelului care a produs rezultatul
     */
    public void setAiModelVersion(String aiModelVersion) { this.aiModelVersion = aiModelVersion; }
}
