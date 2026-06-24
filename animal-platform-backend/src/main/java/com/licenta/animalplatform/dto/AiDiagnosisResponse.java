package com.licenta.animalplatform.dto;

import java.util.List;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * conține rezultatul structurat întors de serviciul de diagnostic asistat de inteligență artificială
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
     * construiește o instanță de AiDiagnosisResponse și inițializează datele de care aceasta are nevoie
     */
    public AiDiagnosisResponse() {}

    /**
     * construiește o instanță de AiDiagnosisResponse și inițializează datele de care aceasta are nevoie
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
     * oferă acces la diagnosticul principal din această înregistrare
     */
    public String getPrimaryDiagnosis() { return primaryDiagnosis; }

    /**
     * actualizează diagnosticul principal pentru această înregistrare
     */
    public void setPrimaryDiagnosis(String primaryDiagnosis) { this.primaryDiagnosis = primaryDiagnosis; }

    /**
     * oferă acces la gradul de încredere din această înregistrare
     */
    public Double getConfidence() { return confidence; }

    /**
     * actualizează gradul de încredere pentru această înregistrare
     */
    public void setConfidence(Double confidence) { this.confidence = confidence; }

    /**
     * oferă acces la afecțiunile posibile din această înregistrare
     */
    public List<String> getPossibleConditions() { return possibleConditions; }

    /**
     * actualizează afecțiunile posibile pentru această înregistrare
     */
    public void setPossibleConditions(List<String> possibleConditions) { this.possibleConditions = possibleConditions; }

    /**
     * oferă acces la tratamentele recomandate din această înregistrare
     */
    public List<String> getRecommendedTreatments() { return recommendedTreatments; }

    /**
     * actualizează tratamentele recomandate pentru această înregistrare
     */
    public void setRecommendedTreatments(List<String> recommendedTreatments) { this.recommendedTreatments = recommendedTreatments; }

    /**
     * oferă acces la nivelul de urgență din această înregistrare
     */
    public String getUrgencyLevel() { return urgencyLevel; }

    /**
     * actualizează nivelul de urgență pentru această înregistrare
     */
    public void setUrgencyLevel(String urgencyLevel) { this.urgencyLevel = urgencyLevel; }

    /**
     * oferă acces la observațiile din această înregistrare
     */
    public String getNotes() { return notes; }

    /**
     * actualizează observațiile pentru această înregistrare
     */
    public void setNotes(String notes) { this.notes = notes; }

    /**
     * oferă acces la nivelul de probabilitate din această înregistrare
     */
    public String getProbabilityLevel() { return probabilityLevel; }

    /**
     * actualizează nivelul de probabilitate pentru această înregistrare
     */
    public void setProbabilityLevel(String probabilityLevel) { this.probabilityLevel = probabilityLevel; }

    /**
     * oferă acces la nivelul de severitate din această înregistrare
     */
    public String getSeverityLevel() { return severityLevel; }

    /**
     * actualizează nivelul de severitate pentru această înregistrare
     */
    public void setSeverityLevel(String severityLevel) { this.severityLevel = severityLevel; }

    /**
     * oferă acces la diagnosticele diferențiale din această înregistrare
     */
    public List<String> getDifferentialDiagnoses() { return differentialDiagnoses; }

    /**
     * actualizează diagnosticele diferențiale pentru această înregistrare
     */
    public void setDifferentialDiagnoses(List<String> differentialDiagnoses) { this.differentialDiagnoses = differentialDiagnoses; }

    /**
     * oferă acces la versiunea modelului AI din această înregistrare
     */
    public String getAiModelVersion() { return aiModelVersion; }

    /**
     * actualizează versiunea modelului AI pentru această înregistrare
     */
    public void setAiModelVersion(String aiModelVersion) { this.aiModelVersion = aiModelVersion; }
}
