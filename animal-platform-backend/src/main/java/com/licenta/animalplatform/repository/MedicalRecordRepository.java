package com.licenta.animalplatform.repository;

import com.licenta.animalplatform.model.MedicalRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * asigura accesul la fisele medicale din baza de date
 */
@Repository
public interface MedicalRecordRepository extends JpaRepository<MedicalRecord, Long> {

    /**
     * incarca istoricul medical al animalului, incepand cu cea mai recenta inregistrare
     *
     * @param animalId identificatorul animalului pentru care se cauta istoricul
     * @return lista fiselor medicale ale animalului, ordonata descrescator dupa data
     */
    List<MedicalRecord> findByAnimalIdOrderByRecordDateDesc(Long animalId);

    /**
     * intoarce fisele medicale completate de medicul veterinar indicat
     *
     * @param vetId identificatorul medicului veterinar
     * @return lista fiselor medicale completate de medic
     */
    List<MedicalRecord> findByVetId(Integer vetId);

    /**
     * filtreaza fisele medicale dupa tipul inregistrarii
     *
     * @param recordType tipul fisei medicale cautate
     * @return lista fiselor medicale care au tipul indicat
     */
    List<MedicalRecord> findByRecordType(String recordType);
}
