package com.licenta.animalplatform.repository;

import com.licenta.animalplatform.model.Adoption;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * asigura citirea si salvarea cererilor de adoptie in baza de date
 */
@Repository
public interface AdoptionRepository extends JpaRepository<Adoption, Long> {

    /**
     * intoarce cererile de adoptie depuse pentru animalul indicat
     *
     * @param animalId identificatorul animalului pentru care se cauta cererile
     * @return lista cererilor de adoptie asociate animalului
     */
    List<Adoption> findByAnimalId(Long animalId);

    /**
     * intoarce cererile de adoptie depuse de utilizatorul indicat
     *
     * @param userId identificatorul utilizatorului pentru care se cauta cererile
     * @return lista cererilor de adoptie depuse de utilizator
     */
    List<Adoption> findByUserId(Integer userId);

    /**
     * filtreaza inregistrarile dupa starea lor curenta
     *
     * @param status statusul dupa care se filtreaza cererile
     * @return lista cererilor care au statusul indicat
     */
    List<Adoption> findByStatus(String status);

    /**
     * verifica daca utilizatorul a depus deja o cerere pentru animalul indicat
     *
     * @param animalId identificatorul animalului verificat
     * @param userId identificatorul utilizatorului verificat
     * @return true daca exista deja o cerere pentru aceasta pereche animal-utilizator, altfel false
     */
    boolean existsByAnimalIdAndUserId(Long animalId, Integer userId);

    /**
     * sterge cererile care au starea indicata pentru un anumit animal
     *
     * @param animalId identificatorul animalului pentru care se sterg cererile
     * @param status statusul cererilor care trebuie sterse
     * @return numarul cererilor sterse
     */
    @Transactional
    long deleteByAnimalIdAndStatus(Long animalId, String status);
}
