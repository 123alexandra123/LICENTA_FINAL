package com.licenta.animalplatform.controller;

import com.licenta.animalplatform.model.Adoption;
import com.licenta.animalplatform.model.User;
import com.licenta.animalplatform.service.AuthenticatedUserService;
import com.licenta.animalplatform.service.AdoptionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

/**
 * expune operatiile REST folosite pentru trimiterea si administrarea cererilor de adoptie
 */
@RestController
@RequestMapping("/api/adoptions")
public class AdoptionController {

    @Autowired
    private AdoptionService adoptionService;

    @Autowired
    private AuthenticatedUserService authenticatedUserService;

    /**
     * creeaza o cerere de adoptie noua pentru utilizatorul autentificat si seteaza automat starea initiala
     *
     * @param adoption datele cererii de adoptie trimise din formular
     * @return cererea de adoptie salvata, sau conflict daca animalul nu mai poate fi solicitat
     */
    @PostMapping
    public ResponseEntity<Adoption> createAdoptionRequest(@RequestBody Adoption adoption) {
        User currentUser = authenticatedUserService.getCurrentUser();
        adoption.setUserId(currentUser.getId());
        adoption.setStatus("PENDING");
        try {
            Adoption created = adoptionService.createAdoptionRequest(adoption);
            return ResponseEntity.status(HttpStatus.CREATED).body(created);
        } catch (IllegalStateException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, e.getMessage());
        }
    }

    /**
     * intoarce toate cererile de adoptie inregistrate, doar pentru utilizatorii cu rol de administrator
     *
     * @return lista completa a cererilor de adoptie
     */
    @GetMapping
    public ResponseEntity<List<Adoption>> getAllAdoptions() {
        authenticatedUserService.requireAdmin(authenticatedUserService.getCurrentUser());
        List<Adoption> adoptions = adoptionService.getAllAdoptions();
        return ResponseEntity.ok(adoptions);
    }

    /**
     * intoarce cererile de adoptie depuse pentru animalul indicat
     *
     * @param animalId identificatorul animalului pentru care se cauta cererile
     * @return lista cererilor de adoptie asociate animalului
     */
    @GetMapping("/animal/{animalId}")
    public ResponseEntity<List<Adoption>> getAdoptionsByAnimal(@PathVariable Long animalId) {
        authenticatedUserService.requireAdmin(authenticatedUserService.getCurrentUser());
        List<Adoption> adoptions = adoptionService.getAdoptionsByAnimal(animalId);
        return ResponseEntity.ok(adoptions);
    }

    /**
     * intoarce cererile de adoptie trimise de utilizatorul indicat
     *
     * @param userId identificatorul utilizatorului pentru care se cauta cererile
     * @return lista cererilor trimise de utilizator
     */
    @GetMapping("/user/{userId}")
    public ResponseEntity<List<Adoption>> getAdoptionsByUser(@PathVariable Integer userId) {
        authenticatedUserService.requireSelfOrAdmin(userId);
        List<Adoption> adoptions = adoptionService.getAdoptionsByUser(userId);
        return ResponseEntity.ok(adoptions);
    }

    /**
     * filtreaza cererile de adoptie dupa starea lor curenta
     *
     * @param status starea dupa care se filtreaza cererile, de exemplu pending, approved sau rejected
     * @return lista cererilor care au statusul indicat
     */
    @GetMapping("/status/{status}")
    public ResponseEntity<List<Adoption>> getAdoptionsByStatus(@PathVariable String status) {
        authenticatedUserService.requireAdmin(authenticatedUserService.getCurrentUser());
        List<Adoption> adoptions = adoptionService.getAdoptionsByStatus(status);
        return ResponseEntity.ok(adoptions);
    }

    /**
     * cauta o cerere de adoptie dupa identificator si verifica daca utilizatorul are voie sa o vada
     *
     * @param id identificatorul cererii de adoptie
     * @return cererea gasita, sau eroare daca nu exista ori utilizatorul nu are acces
     */
    @GetMapping("/{id}")
    public ResponseEntity<Adoption> getAdoptionById(@PathVariable Long id) {
        Adoption adoption = adoptionService.getAdoptionById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Adoption request not found"));
        User currentUser = authenticatedUserService.getCurrentUser();
        if (!authenticatedUserService.isAdmin(currentUser) && !currentUser.getId().equals(adoption.getUserId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied");
        }
        return ResponseEntity.ok(adoption);
    }

    /**
     * schimba starea cererii de adoptie si pastreaza raspunsul oferit solicitantului
     *
     * @param id identificatorul cererii de adoptie care trebuie actualizata
     * @param request datele trimise pentru actualizare, inclusiv statusul nou si mesajul de raspuns
     * @return cererea de adoptie actualizata, sau not found daca identificatorul nu exista
     */
    @PatchMapping("/{id}")
    public ResponseEntity<Adoption> updateAdoptionStatus(
            @PathVariable Long id,
            @RequestBody Map<String, String> request
    ) {
        try {
            String status = request.get("status");
            String responseMessage = request.get("responseMessage");
            Adoption updated = adoptionService.updateAdoptionStatus(id, status, responseMessage);
            return ResponseEntity.ok(updated);
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * sterge cererea de adoptie indicata
     *
     * @param id identificatorul cererii de adoptie care trebuie stearsa
     * @return raspuns fara continut daca stergerea reuseste, sau not found daca cererea nu exista
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteAdoption(@PathVariable Long id) {
        try {
            adoptionService.deleteAdoption(id);
            return ResponseEntity.noContent().build();
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * elimina cererile respinse ramase pentru un animal si intoarce numarul lor
     *
     * @param animalId identificatorul animalului pentru care se curata cererile respinse
     * @return numarul cererilor respinse care au fost sterse
     */
    @DeleteMapping("/animal/{animalId}/rejected")
    public ResponseEntity<Map<String, Long>> deleteRejectedAdoptionsForAnimal(@PathVariable Long animalId) {
        long deletedCount = adoptionService.deleteRejectedAdoptionsForAnimal(animalId);
        return ResponseEntity.ok(Map.of("deletedCount", deletedCount));
    }
}
