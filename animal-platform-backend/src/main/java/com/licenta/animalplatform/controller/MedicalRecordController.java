package com.licenta.animalplatform.controller;

import com.licenta.animalplatform.model.MedicalRecord;
import com.licenta.animalplatform.service.MedicalRecordService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * expune endpoint-urile REST pentru gestionarea fiselor medicale
 */
@RestController
@RequestMapping("/api/medical-records")
public class MedicalRecordController {

    @Autowired
    private MedicalRecordService medicalRecordService;

    /**
     * intoarce toate fisele medicale disponibile in sistem
     *
     * @return lista completa a fiselor medicale
     */
    @GetMapping
    public ResponseEntity<List<MedicalRecord>> getAllMedicalRecords() {
        List<MedicalRecord> records = medicalRecordService.getAllMedicalRecords();
        return ResponseEntity.ok(records);
    }

    /**
     * intoarce istoricul medical al animalului indicat
     *
     * @param animalId identificatorul animalului pentru care se cauta fisele medicale
     * @return lista consultatiilor si observatiilor medicale ale animalului
     */
    @GetMapping("/animal/{animalId}")
    public ResponseEntity<List<MedicalRecord>> getMedicalRecordsByAnimal(@PathVariable Long animalId) {
        List<MedicalRecord> records = medicalRecordService.getMedicalRecordsByAnimal(animalId);
        return ResponseEntity.ok(records);
    }

    /**
     * intoarce fisele completate de medicul veterinar indicat
     *
     * @param vetId identificatorul medicului veterinar
     * @return lista fiselor medicale completate de medicul respectiv
     */
    @GetMapping("/vet/{vetId}")
    public ResponseEntity<List<MedicalRecord>> getMedicalRecordsByVet(@PathVariable Integer vetId) {
        List<MedicalRecord> records = medicalRecordService.getMedicalRecordsByVet(vetId);
        return ResponseEntity.ok(records);
    }

    /**
     * cauta o fisa medicala dupa identificator
     *
     * @param id identificatorul fisei medicale
     * @return fisa medicala gasita, sau not found daca nu exista
     */
    @GetMapping("/{id}")
    public ResponseEntity<MedicalRecord> getMedicalRecordById(@PathVariable Long id) {
        return medicalRecordService.getMedicalRecordById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * salveaza o consultatie noua in istoricul animalului
     *
     * @param medicalRecord datele consultatiei completate de medicul veterinar
     * @return fisa medicala salvata, impreuna cu identificatorul generat
     */
    @PostMapping
    public ResponseEntity<MedicalRecord> createMedicalRecord(@RequestBody MedicalRecord medicalRecord) {
        MedicalRecord created = medicalRecordService.createMedicalRecord(medicalRecord);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    /**
     * actualizeaza informatiile unei fise medicale existente
     *
     * @param id identificatorul fisei medicale care trebuie actualizata
     * @param medicalRecord noile date ale fisei medicale
     * @return fisa medicala actualizata, sau not found daca identificatorul nu exista
     */
    @PutMapping("/{id}")
    public ResponseEntity<MedicalRecord> updateMedicalRecord(
            @PathVariable Long id,
            @RequestBody MedicalRecord medicalRecord
    ) {
        try {
            MedicalRecord updated = medicalRecordService.updateMedicalRecord(id, medicalRecord);
            return ResponseEntity.ok(updated);
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * sterge fisa medicala indicata
     *
     * @param id identificatorul fisei medicale care trebuie stearsa
     * @return raspuns fara continut daca stergerea reuseste, sau not found daca fisa nu exista
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteMedicalRecord(@PathVariable Long id) {
        try {
            medicalRecordService.deleteMedicalRecord(id);
            return ResponseEntity.noContent().build();
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }
}
