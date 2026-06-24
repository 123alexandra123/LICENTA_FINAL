package com.licenta.animalplatform.dto;

/**
 * grupează informațiile despre animal și simptomele folosite la solicitarea unui diagnostic orientativ
 */
public class AiDiagnosisRequest {
    private String species;
    private String symptoms;
    private Integer age;
    private Double temperature;
    private String additionalInfo;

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
     * oferă acces la vârsta din această înregistrare
     */
    public Integer getAge() {
        return age;
    }

    /**
     * actualizează vârsta pentru această înregistrare
     */
    public void setAge(Integer age) {
        this.age = age;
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
     * oferă acces la informațiile suplimentare din această înregistrare
     */
    public String getAdditionalInfo() {
        return additionalInfo;
    }

    /**
     * actualizează informațiile suplimentare pentru această înregistrare
     */
    public void setAdditionalInfo(String additionalInfo) {
        this.additionalInfo = additionalInfo;
    }
}
