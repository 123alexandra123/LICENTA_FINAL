package com.licenta.animalplatform.repository;

import com.licenta.animalplatform.model.MedicalRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * asigură accesul la fișele medicale din baza de date
 */
@Repository
public interface MedicalRecordRepository extends JpaRepository<MedicalRecord, Long> {

    /**
     * încarcă istoricul medical al animalului, începând cu cea mai recentă înregistrare
     */
    List<MedicalRecord> findByAnimalIdOrderByRecordDateDesc(Long animalId);

    /**
     * întoarce fișele medicale completate de medicul veterinar indicat
     */
    List<MedicalRecord> findByVetId(Integer vetId);

    /**
     * filtrează fișele medicale după tipul înregistrării
     */
    List<MedicalRecord> findByRecordType(String recordType);
}
