package com.licenta.animalplatform.dto;

/**
 * grupeaza informatiile despre animal si simptomele folosite la solicitarea unui diagnostic orientativ
 */
public class AiDiagnosisRequest {
    private String species;
    private String symptoms;
    private Integer age;
    private Double temperature;
    private String additionalInfo;

    /**
     * ofera acces la specia animalului pentru care se cere diagnosticul
     *
     * @return specia animalului trimisa catre model
     */
    public String getSpecies() {
        return species;
    }

    /**
     * actualizeaza specia animalului pentru care se cere diagnosticul
     *
     * @param species specia animalului trimisa din formular
     */
    public void setSpecies(String species) {
        this.species = species;
    }

    /**
     * ofera acces la simptomele descrise pentru animal
     *
     * @return textul cu simptomele introduse de utilizator
     */
    public String getSymptoms() {
        return symptoms;
    }

    /**
     * actualizeaza simptomele descrise pentru animal
     *
     * @param symptoms textul cu simptomele care vor fi analizate
     */
    public void setSymptoms(String symptoms) {
        this.symptoms = symptoms;
    }

    /**
     * ofera acces la varsta animalului
     *
     * @return varsta animalului, daca a fost completata
     */
    public Integer getAge() {
        return age;
    }

    /**
     * actualizeaza varsta animalului
     *
     * @param age varsta animalului trimisa din formular
     */
    public void setAge(Integer age) {
        this.age = age;
    }

    /**
     * ofera acces la temperatura animalului
     *
     * @return temperatura animalului, daca a fost completata
     */
    public Double getTemperature() {
        return temperature;
    }

    /**
     * actualizeaza temperatura animalului
     *
     * @param temperature temperatura animalului trimisa din formular
     */
    public void setTemperature(Double temperature) {
        this.temperature = temperature;
    }

    /**
     * ofera acces la informatiile suplimentare despre caz
     *
     * @return observatiile suplimentare introduse de utilizator
     */
    public String getAdditionalInfo() {
        return additionalInfo;
    }

    /**
     * actualizeaza informatiile suplimentare despre caz
     *
     * @param additionalInfo observatiile suplimentare trimise din formular
     */
    public void setAdditionalInfo(String additionalInfo) {
        this.additionalInfo = additionalInfo;
    }
}
