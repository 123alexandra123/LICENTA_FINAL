package com.licenta.animalplatform.dto;

import java.util.List;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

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


    public AiDiagnosisResponse() {}

    public AiDiagnosisResponse(String primaryDiagnosis, Double confidence, List<String> possibleConditions,
                              List<String> recommendedTreatments, String urgencyLevel, String notes) {
        this.primaryDiagnosis = primaryDiagnosis;
        this.confidence = confidence;
        this.possibleConditions = possibleConditions;
        this.recommendedTreatments = recommendedTreatments;
        this.urgencyLevel = urgencyLevel;
        this.notes = notes;
    }


    public String getPrimaryDiagnosis() { return primaryDiagnosis; }
    public void setPrimaryDiagnosis(String primaryDiagnosis) { this.primaryDiagnosis = primaryDiagnosis; }

    public Double getConfidence() { return confidence; }
    public void setConfidence(Double confidence) { this.confidence = confidence; }

    public List<String> getPossibleConditions() { return possibleConditions; }
    public void setPossibleConditions(List<String> possibleConditions) { this.possibleConditions = possibleConditions; }

    public List<String> getRecommendedTreatments() { return recommendedTreatments; }
    public void setRecommendedTreatments(List<String> recommendedTreatments) { this.recommendedTreatments = recommendedTreatments; }

    public String getUrgencyLevel() { return urgencyLevel; }
    public void setUrgencyLevel(String urgencyLevel) { this.urgencyLevel = urgencyLevel; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    public String getProbabilityLevel() { return probabilityLevel; }
    public void setProbabilityLevel(String probabilityLevel) { this.probabilityLevel = probabilityLevel; }

    public String getSeverityLevel() { return severityLevel; }
    public void setSeverityLevel(String severityLevel) { this.severityLevel = severityLevel; }

    public List<String> getDifferentialDiagnoses() { return differentialDiagnoses; }
    public void setDifferentialDiagnoses(List<String> differentialDiagnoses) { this.differentialDiagnoses = differentialDiagnoses; }

    public String getAiModelVersion() { return aiModelVersion; }
    public void setAiModelVersion(String aiModelVersion) { this.aiModelVersion = aiModelVersion; }
}
