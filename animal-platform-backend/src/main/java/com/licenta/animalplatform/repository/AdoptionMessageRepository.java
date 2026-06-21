package com.licenta.animalplatform.repository;

import com.licenta.animalplatform.model.AdoptionMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AdoptionMessageRepository extends JpaRepository<AdoptionMessage, Long> {
    List<AdoptionMessage> findByAdoptionIdOrderBySentAtAsc(Long adoptionId);
    List<AdoptionMessage> findBySenderIdOrderBySentAtDesc(Integer senderId);
}
