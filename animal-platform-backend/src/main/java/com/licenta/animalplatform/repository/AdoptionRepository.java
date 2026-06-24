package com.licenta.animalplatform.repository;

import com.licenta.animalplatform.model.Adoption;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * asigură citirea și salvarea cererilor de adopție în baza de date
 */
@Repository
public interface AdoptionRepository extends JpaRepository<Adoption, Long> {

    /**
     * întoarce cererile de adopție depuse pentru animalul indicat
     */
    List<Adoption> findByAnimalId(Long animalId);

    /**
     * întoarce cererile de adopție depuse de utilizatorul indicat
     */
    List<Adoption> findByUserId(Integer userId);

    /**
     * filtrează înregistrările după starea lor curentă
     */
    List<Adoption> findByStatus(String status);

    /**
     * verifică dacă utilizatorul a depus deja o cerere pentru animalul indicat
     */
    boolean existsByAnimalIdAndUserId(Long animalId, Integer userId);

    /**
     * șterge cererile care au starea indicată pentru un anumit animal
     */
    @Transactional
    long deleteByAnimalIdAndStatus(Long animalId, String status);
}
