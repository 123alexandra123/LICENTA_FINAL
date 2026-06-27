package com.licenta.animalplatform.service;

import com.licenta.animalplatform.model.Adoption;
import com.licenta.animalplatform.repository.AdoptionRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * aplica regulile de creare, consultare si solutionare a cererilor de adoptie
 */
@Service
public class AdoptionService {

    @Autowired
    private AdoptionRepository adoptionRepository;

    /**
     * creeaza o cerere de adoptie noua dupa verificarea animalului si a utilizatorului
     *
     * @param adoption cererea de adoptie care trebuie validata si salvata
     * @return cererea de adoptie salvata in baza de date
     */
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

    /**
     * intoarce toate cererile de adoptie inregistrate
     *
     * @return lista completa a cererilor de adoptie
     */
    public List<Adoption> getAllAdoptions() {
        return adoptionRepository.findAll();
    }

    /**
     * intoarce cererile de adoptie depuse pentru animalul indicat
     *
     * @param animalId identificatorul animalului pentru care se cauta cererile
     * @return lista cererilor asociate animalului
     */
    public List<Adoption> getAdoptionsByAnimal(Long animalId) {
        return adoptionRepository.findByAnimalId(animalId);
    }

    /**
     * intoarce cererile de adoptie trimise de utilizatorul indicat
     *
     * @param userId identificatorul utilizatorului pentru care se cauta cererile
     * @return lista cererilor trimise de utilizator
     */
    public List<Adoption> getAdoptionsByUser(Integer userId) {
        return adoptionRepository.findByUserId(userId);
    }

    /**
     * filtreaza cererile de adoptie dupa starea lor curenta
     *
     * @param status statusul dupa care se filtreaza cererile
     * @return lista cererilor care au statusul indicat
     */
    public List<Adoption> getAdoptionsByStatus(String status) {
        return adoptionRepository.findByStatus(status);
    }

    /**
     * cauta o cerere de adoptie dupa identificator
     *
     * @param id identificatorul cererii de adoptie
     * @return cererea gasita, impachetata in Optional, sau Optional gol daca nu exista
     */
    public Optional<Adoption> getAdoptionById(Long id) {
        return adoptionRepository.findById(id);
    }

    /**
     * schimba starea cererii de adoptie si pastreaza raspunsul oferit solicitantului
     *
     * @param id identificatorul cererii care trebuie actualizata
     * @param status noul status al cererii de adoptie
     * @param responseMessage mesajul scris pentru persoana care a trimis cererea
     * @return cererea de adoptie actualizata
     */
    public Adoption updateAdoptionStatus(Long id, String status, String responseMessage) {
        Adoption adoption = adoptionRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Adoption request not found with id: " + id));

        adoption.setStatus(status);
        adoption.setResponseMessage(responseMessage);
        adoption.setResponseDate(LocalDateTime.now());

        return adoptionRepository.save(adoption);
    }

    /**
     * sterge cererea de adoptie indicata
     *
     * @param id identificatorul cererii de adoptie care trebuie stearsa
     */
    public void deleteAdoption(Long id) {
        Adoption adoption = adoptionRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Adoption request not found with id: " + id));
        adoptionRepository.delete(adoption);
    }

    /**
     * elimina cererile respinse ramase pentru un animal si intoarce numarul lor
     *
     * @param animalId identificatorul animalului pentru care se sterg cererile respinse
     * @return numarul cererilor respinse sterse
     */
    @Transactional
    public long deleteRejectedAdoptionsForAnimal(Long animalId) {
        return adoptionRepository.deleteByAnimalIdAndStatus(animalId, "REJECTED");
    }
}
