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
 * expune operațiile REST folosite pentru trimiterea și administrarea cererilor de adopție
 */
@RestController
@RequestMapping("/api/adoptions")
public class AdoptionController {

    @Autowired
    private AdoptionService adoptionService;

    @Autowired
    private AuthenticatedUserService authenticatedUserService;

    /**
     * creează o cerere de adopție nouă după verificarea datelor și a disponibilității animalului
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
     * întoarce toate cererile de adopție înregistrate
     */
    @GetMapping
    public ResponseEntity<List<Adoption>> getAllAdoptions() {
        authenticatedUserService.requireAdmin(authenticatedUserService.getCurrentUser());
        List<Adoption> adoptions = adoptionService.getAllAdoptions();
        return ResponseEntity.ok(adoptions);
    }

    /**
     * întoarce cererile de adopție depuse pentru animalul indicat
     */
    @GetMapping("/animal/{animalId}")
    public ResponseEntity<List<Adoption>> getAdoptionsByAnimal(@PathVariable Long animalId) {
        authenticatedUserService.requireAdmin(authenticatedUserService.getCurrentUser());
        List<Adoption> adoptions = adoptionService.getAdoptionsByAnimal(animalId);
        return ResponseEntity.ok(adoptions);
    }

    /**
     * întoarce cererile de adopție trimise de utilizatorul indicat
     */
    @GetMapping("/user/{userId}")
    public ResponseEntity<List<Adoption>> getAdoptionsByUser(@PathVariable Integer userId) {
        authenticatedUserService.requireSelfOrAdmin(userId);
        List<Adoption> adoptions = adoptionService.getAdoptionsByUser(userId);
        return ResponseEntity.ok(adoptions);
    }

    /**
     * filtrează cererile de adopție după starea lor curentă
     */
    @GetMapping("/status/{status}")
    public ResponseEntity<List<Adoption>> getAdoptionsByStatus(@PathVariable String status) {
        authenticatedUserService.requireAdmin(authenticatedUserService.getCurrentUser());
        List<Adoption> adoptions = adoptionService.getAdoptionsByStatus(status);
        return ResponseEntity.ok(adoptions);
    }

    /**
     * caută o cerere de adopție după identificator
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
     * schimbă starea cererii de adopție și păstrează răspunsul oferit solicitantului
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
     * șterge cererea de adopție indicată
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
     * elimină cererile respinse rămase pentru un animal și întoarce numărul lor
     */
    @DeleteMapping("/animal/{animalId}/rejected")
    public ResponseEntity<Map<String, Long>> deleteRejectedAdoptionsForAnimal(@PathVariable Long animalId) {
        long deletedCount = adoptionService.deleteRejectedAdoptionsForAnimal(animalId);
        return ResponseEntity.ok(Map.of("deletedCount", deletedCount));
    }
}
