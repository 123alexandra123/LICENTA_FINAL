package com.licenta.animalplatform.service;

import com.licenta.animalplatform.model.MedicalRecord;
import com.licenta.animalplatform.repository.MedicalRecordRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

/**
 * contine operatiile de lucru cu istoricul medical al animalelor
 */
@Service
public class MedicalRecordService {

    @Autowired
    private MedicalRecordRepository medicalRecordRepository;

    /**
     * intoarce toate fisele medicale disponibile
     *
     * @return lista completa a fiselor medicale
     */
    public List<MedicalRecord> getAllMedicalRecords() {
        return medicalRecordRepository.findAll();
    }

    /**
     * intoarce istoricul medical al animalului indicat
     *
     * @param animalId identificatorul animalului pentru care se cauta istoricul
     * @return lista fiselor medicale ale animalului, de la cele mai recente
     */
    public List<MedicalRecord> getMedicalRecordsByAnimal(Long animalId) {
        return medicalRecordRepository.findByAnimalIdOrderByRecordDateDesc(animalId);
    }

    /**
     * intoarce fisele completate de medicul veterinar indicat
     *
     * @param vetId identificatorul medicului veterinar
     * @return lista fiselor medicale completate de acel medic
     */
    public List<MedicalRecord> getMedicalRecordsByVet(Integer vetId) {
        return medicalRecordRepository.findByVetId(vetId);
    }

    /**
     * cauta o fisa medicala dupa identificator
     *
     * @param id identificatorul fisei medicale
     * @return fisa gasita, impachetata in Optional, sau Optional gol daca nu exista
     */
    public Optional<MedicalRecord> getMedicalRecordById(Long id) {
        return medicalRecordRepository.findById(id);
    }

    /**
     * salveaza o consultatie noua in istoricul animalului
     *
     * @param medicalRecord datele consultatiei care trebuie salvate
     * @return fisa medicala salvata in baza de date
     */
    public MedicalRecord createMedicalRecord(MedicalRecord medicalRecord) {
        return medicalRecordRepository.save(medicalRecord);
    }

    /**
     * actualizeaza informatiile unei fise medicale existente
     *
     * @param id identificatorul fisei care trebuie actualizata
     * @param recordDetails noile date ale fisei medicale
     * @return fisa medicala actualizata si salvata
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
     * sterge fisa medicala indicata
     *
     * @param id identificatorul fisei medicale care trebuie stearsa
     */
    public void deleteMedicalRecord(Long id) {
        MedicalRecord record = medicalRecordRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Medical record not found with id: " + id));
        medicalRecordRepository.delete(record);
    }
}
