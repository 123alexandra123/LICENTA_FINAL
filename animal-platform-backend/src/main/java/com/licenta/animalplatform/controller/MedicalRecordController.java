package com.licenta.animalplatform.controller;

import com.licenta.animalplatform.model.MedicalRecord;
import com.licenta.animalplatform.service.MedicalRecordService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * expune endpoint-urile REST pentru gestionarea fișelor medicale
 */
@RestController
@RequestMapping("/api/medical-records")
public class MedicalRecordController {

    @Autowired
    private MedicalRecordService medicalRecordService;

    /**
     * întoarce toate fișele medicale disponibile
     */
    @GetMapping
    public ResponseEntity<List<MedicalRecord>> getAllMedicalRecords() {
        List<MedicalRecord> records = medicalRecordService.getAllMedicalRecords();
        return ResponseEntity.ok(records);
    }

    /**
     * întoarce istoricul medical al animalului indicat
     */
    @GetMapping("/animal/{animalId}")
    public ResponseEntity<List<MedicalRecord>> getMedicalRecordsByAnimal(@PathVariable Long animalId) {
        List<MedicalRecord> records = medicalRecordService.getMedicalRecordsByAnimal(animalId);
        return ResponseEntity.ok(records);
    }

    /**
     * întoarce fișele completate de medicul veterinar indicat
     */
    @GetMapping("/vet/{vetId}")
    public ResponseEntity<List<MedicalRecord>> getMedicalRecordsByVet(@PathVariable Integer vetId) {
        List<MedicalRecord> records = medicalRecordService.getMedicalRecordsByVet(vetId);
        return ResponseEntity.ok(records);
    }

    /**
     * caută o fișă medicală după identificator
     */
    @GetMapping("/{id}")
    public ResponseEntity<MedicalRecord> getMedicalRecordById(@PathVariable Long id) {
        return medicalRecordService.getMedicalRecordById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * salvează o consultație nouă în istoricul animalului
     */
    @PostMapping
    public ResponseEntity<MedicalRecord> createMedicalRecord(@RequestBody MedicalRecord medicalRecord) {
        MedicalRecord created = medicalRecordService.createMedicalRecord(medicalRecord);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    /**
     * actualizează informațiile unei fișe medicale existente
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
     * șterge fișa medicală indicată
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
