package com.licenta.animalplatform.service;

import com.licenta.animalplatform.model.MedicalRecord;
import com.licenta.animalplatform.repository.MedicalRecordRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

/**
 * conține operațiile de lucru cu istoricul medical al animalelor
 */
@Service
public class MedicalRecordService {

    @Autowired
    private MedicalRecordRepository medicalRecordRepository;

    /**
     * întoarce toate fișele medicale disponibile
     */
    public List<MedicalRecord> getAllMedicalRecords() {
        return medicalRecordRepository.findAll();
    }

    /**
     * întoarce istoricul medical al animalului indicat
     */
    public List<MedicalRecord> getMedicalRecordsByAnimal(Long animalId) {
        return medicalRecordRepository.findByAnimalIdOrderByRecordDateDesc(animalId);
    }

    /**
     * întoarce fișele completate de medicul veterinar indicat
     */
    public List<MedicalRecord> getMedicalRecordsByVet(Integer vetId) {
        return medicalRecordRepository.findByVetId(vetId);
    }

    /**
     * caută o fișă medicală după identificator
     */
    public Optional<MedicalRecord> getMedicalRecordById(Long id) {
        return medicalRecordRepository.findById(id);
    }

    /**
     * salvează o consultație nouă în istoricul animalului
     */
    public MedicalRecord createMedicalRecord(MedicalRecord medicalRecord) {
        return medicalRecordRepository.save(medicalRecord);
    }

    /**
     * actualizează informațiile unei fișe medicale existente
     */
    public MedicalRecord updateMedicalRecord(Long id, MedicalRecord recordDetails) {
        MedicalRecord record = medicalRecordRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Medical record not found with id: " + id));

        record.setRecordType(recordDetails.getRecordType());
        record.setSymptoms(recordDetails.getSymptoms());
        record.setDiagnosis(recordDetails.getDiagnosis());
        record.setTreatment(recordDetails.getTreatment());
        record.setNotes(recordDetails.getNotes());
        record.setTemperature(recordDetails.getTemperature());
        record.setWeight(recordDetails.getWeight());
        record.setMedications(recordDetails.getMedications());
        record.setNextVisitDate(recordDetails.getNextVisitDate());

        return medicalRecordRepository.save(record);
    }

    /**
     * șterge fișa medicală indicată
     */
    public void deleteMedicalRecord(Long id) {
        MedicalRecord record = medicalRecordRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Medical record not found with id: " + id));
        medicalRecordRepository.delete(record);
    }
}
