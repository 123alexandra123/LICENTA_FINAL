package com.licenta.animalplatform.repository;

import com.licenta.animalplatform.model.AdoptionMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * asigura accesul la mesajele asociate cererilor de adoptie
 */
@Repository
public interface AdoptionMessageRepository extends JpaRepository<AdoptionMessage, Long> {

    /**
     * intoarce mesajele unei adoptii in ordinea in care au fost trimise
     *
     * @param adoptionId identificatorul cererii de adoptie
     * @return lista mesajelor din conversatia adoptiei, ordonata cronologic
     */
    List<AdoptionMessage> findByAdoptionIdOrderBySentAtAsc(Long adoptionId);

    /**
     * intoarce mesajele expeditorului, incepand cu cel mai recent
     *
     * @param senderId identificatorul utilizatorului care a trimis mesajele
     * @return lista mesajelor trimise de utilizator, ordonata descrescator dupa data
     */
    List<AdoptionMessage> findBySenderIdOrderBySentAtDesc(Integer senderId);
}
