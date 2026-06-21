package com.licenta.animalplatform.service;

import com.licenta.animalplatform.model.MedicalRecord;
import com.licenta.animalplatform.repository.MedicalRecordRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class MedicalRecordService {

    @Autowired
    private MedicalRecordRepository medicalRecordRepository;


    public List<MedicalRecord> getAllMedicalRecords() {
        return medicalRecordRepository.findAll();
    }


    public List<MedicalRecord> getMedicalRecordsByAnimal(Long animalId) {
        return medicalRecordRepository.findByAnimalIdOrderByRecordDateDesc(animalId);
    }


    public List<MedicalRecord> getMedicalRecordsByVet(Integer vetId) {
        return medicalRecordRepository.findByVetId(vetId);
    }


    public Optional<MedicalRecord> getMedicalRecordById(Long id) {
        return medicalRecordRepository.findById(id);
    }


    public MedicalRecord createMedicalRecord(MedicalRecord medicalRecord) {
        return medicalRecordRepository.save(medicalRecord);
    }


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


    public void deleteMedicalRecord(Long id) {
        MedicalRecord record = medicalRecordRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Medical record not found with id: " + id));
        medicalRecordRepository.delete(record);
    }
}
