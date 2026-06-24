package com.licenta.animalplatform.repository;

import com.licenta.animalplatform.model.AdoptionMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * asigură accesul la mesajele asociate cererilor de adopție
 */
@Repository
public interface AdoptionMessageRepository extends JpaRepository<AdoptionMessage, Long> {

    /**
     * întoarce mesajele unei adopții în ordinea în care au fost trimise
     */
    List<AdoptionMessage> findByAdoptionIdOrderBySentAtAsc(Long adoptionId);

    /**
     * întoarce mesajele expeditorului, începând cu cel mai recent
     */
    List<AdoptionMessage> findBySenderIdOrderBySentAtDesc(Integer senderId);
}
