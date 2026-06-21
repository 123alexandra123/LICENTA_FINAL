package com.licenta.animalplatform.service;

import com.licenta.animalplatform.model.Adoption;
import com.licenta.animalplatform.repository.AdoptionRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class AdoptionService {

    @Autowired
    private AdoptionRepository adoptionRepository;


    public Adoption createAdoptionRequest(Adoption adoption) {
        if (adoption.getAnimalId() == null || adoption.getUserId() == null) {
            throw new IllegalArgumentException("Animal and user are required for an adoption request.");
        }

        boolean alreadyRequested = adoptionRepository.existsByAnimalIdAndUserId(
                adoption.getAnimalId(),
                adoption.getUserId()
        );

        if (alreadyRequested) {
            throw new IllegalStateException("You already have an adoption request for this animal.");
        }

        return adoptionRepository.save(adoption);
    }


    public List<Adoption> getAllAdoptions() {
        return adoptionRepository.findAll();
    }


    public List<Adoption> getAdoptionsByAnimal(Long animalId) {
        return adoptionRepository.findByAnimalId(animalId);
    }


    public List<Adoption> getAdoptionsByUser(Integer userId) {
        return adoptionRepository.findByUserId(userId);
    }


    public List<Adoption> getAdoptionsByStatus(String status) {
        return adoptionRepository.findByStatus(status);
    }


    public Optional<Adoption> getAdoptionById(Long id) {
        return adoptionRepository.findById(id);
    }


    public Adoption updateAdoptionStatus(Long id, String status, String responseMessage) {
        Adoption adoption = adoptionRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Adoption request not found with id: " + id));

        adoption.setStatus(status);
        adoption.setResponseMessage(responseMessage);
        adoption.setResponseDate(LocalDateTime.now());

        return adoptionRepository.save(adoption);
    }


    public void deleteAdoption(Long id) {
        Adoption adoption = adoptionRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Adoption request not found with id: " + id));
        adoptionRepository.delete(adoption);
    }

    @Transactional
    public long deleteRejectedAdoptionsForAnimal(Long animalId) {
        return adoptionRepository.deleteByAnimalIdAndStatus(animalId, "REJECTED");
    }
}
