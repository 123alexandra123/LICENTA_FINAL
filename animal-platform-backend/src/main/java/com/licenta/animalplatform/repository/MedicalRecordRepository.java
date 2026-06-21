package com.licenta.animalplatform.repository;

import com.licenta.animalplatform.model.MedicalRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface MedicalRecordRepository extends JpaRepository<MedicalRecord, Long> {
    List<MedicalRecord> findByAnimalIdOrderByRecordDateDesc(Long animalId);
    List<MedicalRecord> findByVetId(Integer vetId);
    List<MedicalRecord> findByRecordType(String recordType);
}
