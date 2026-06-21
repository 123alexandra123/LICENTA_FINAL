package com.licenta.animalplatform.repository;

import com.licenta.animalplatform.model.Adoption;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Repository
public interface AdoptionRepository extends JpaRepository<Adoption, Long> {
    List<Adoption> findByAnimalId(Long animalId);
    List<Adoption> findByUserId(Integer userId);
    List<Adoption> findByStatus(String status);
    boolean existsByAnimalIdAndUserId(Long animalId, Integer userId);

    @Transactional
    long deleteByAnimalIdAndStatus(Long animalId, String status);
}
