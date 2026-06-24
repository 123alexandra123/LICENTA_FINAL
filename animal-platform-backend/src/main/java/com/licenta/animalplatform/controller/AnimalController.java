package com.licenta.animalplatform.controller;

import com.licenta.animalplatform.model.Animal;
import com.licenta.animalplatform.service.AnimalService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.util.List;
import java.util.Map;

/**
 * oferă endpoint-urile pentru consultarea, adăugarea și administrarea animalelor din platformă
 */
@RestController
@RequestMapping("/api/animals")
public class AnimalController {
    private static final Logger log = LoggerFactory.getLogger(AnimalController.class);

    @Autowired
    private AnimalService animalService;

    @Value("${app.upload-dir:${user.dir}/uploads}")
    private String uploadBaseDir;

    /**
     * întoarce animalele din dashboard, aplicând filtrele primite atunci când acestea sunt prezente
     */
    @GetMapping
    public ResponseEntity<List<Animal>> getAllAnimals(
            @RequestParam(required = false) String species,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Integer ageMin,
            @RequestParam(required = false) Integer ageMax,
            @RequestParam(required = false) String gender,
            @RequestParam(required = false) String query
    ) {
        List<Animal> animals = animalService.getFilteredAnimals(species, status, ageMin, ageMax, gender, query);
        return ResponseEntity.ok(animals);
    }

    /**
     * caută animalul după identificator și întoarce datele sale complete
     */
    @GetMapping("/{id}")
    public ResponseEntity<Animal> getAnimalById(@PathVariable Long id) {
        return animalService.getAnimalById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * întoarce animalele care sunt încă disponibile pentru adopție
     */
    @GetMapping("/available")
    public ResponseEntity<List<Animal>> getAvailableAnimals() {
        List<Animal> animals = animalService.getAvailableAnimals();
        return ResponseEntity.ok(animals);
    }

    /**
     * întoarce lista speciilor existente, fără valori duplicate
     */
    @GetMapping("/species")
    public ResponseEntity<List<String>> getDistinctSpecies() {
        return ResponseEntity.ok(animalService.getDistinctSpecies());
    }

    /**
     * filtrează animalele după specia indicată
     */
    @GetMapping("/species/{species}")
    public ResponseEntity<List<Animal>> getAnimalsBySpecies(@PathVariable String species) {
        List<Animal> animals = animalService.getAnimalsBySpecies(species);
        return ResponseEntity.ok(animals);
    }

    /**
     * filtrează animalele după starea curentă a adopției
     */
    @GetMapping("/status/{status}")
    public ResponseEntity<List<Animal>> getAnimalsByStatus(@PathVariable String status) {
        List<Animal> animals = animalService.getAnimalsByStatus(status);
        return ResponseEntity.ok(animals);
    }

    /**
     * validează și salvează un animal nou în catalog
     */
    @PostMapping
    public ResponseEntity<Animal> createAnimal(@RequestBody Animal animal) {
        Animal createdAnimal = animalService.createAnimal(animal);
        return ResponseEntity.status(HttpStatus.CREATED).body(createdAnimal);
    }

    /**
     * actualizează datele animalului identificat prin URL
     */
    @PutMapping("/{id}")
    public ResponseEntity<Animal> updateAnimal(@PathVariable Long id, @RequestBody Animal animal) {
        try {
            Animal updatedAnimal = animalService.updateAnimal(id, animal);
            return ResponseEntity.ok(updatedAnimal);
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * schimbă starea adopției pentru animalul indicat
     */
    @PatchMapping("/{id}/status")
    public ResponseEntity<Animal> updateAnimalStatus(@PathVariable Long id, @RequestBody String status) {
        try {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            boolean isAdmin = hasRole(authentication, "ROLE_ADMIN");
            boolean isVet = hasRole(authentication, "ROLE_VET");

            if (isVet && !isAdmin && !isVetStatusChangeAllowed(id, status)) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
            }

            Animal updatedAnimal = animalService.updateAnimalStatus(id, status);
            return ResponseEntity.ok(updatedAnimal);
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * verifică dacă identitatea autentificată deține rolul cerut
     */
    private boolean hasRole(Authentication authentication, String role) {
        return authentication != null && authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(role::equals);
    }

    /**
     * verifică dacă medicul veterinar poate face tranziția de status solicitată
     */
    private boolean isVetStatusChangeAllowed(Long animalId, String requestedStatus) {
        String normalizedRequestedStatus = requestedStatus == null ? "" : requestedStatus.trim();
        if ("Medical Treatment".equals(normalizedRequestedStatus)) {
            return true;
        }

        if (!"Available".equals(normalizedRequestedStatus)) {
            return false;
        }

        return animalService.getAnimalById(animalId)
                .map(animal -> "Medical Treatment".equals(animal.getStatus()))
                .orElse(false);
    }

    /**
     * șterge animalul și curăță informațiile dependente care nu mai sunt necesare
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteAnimal(@PathVariable Long id) {
        try {
            animalService.deleteAnimal(id);
            return ResponseEntity.noContent().build();
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * salvează imaginea unui animal și întoarce adresa publică a fișierului
     */
    @PostMapping("/upload-image")
    public ResponseEntity<?> uploadAnimalImage(@RequestParam("file") MultipartFile file) {
        try {
            if (file.isEmpty()) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(Map.of("error", "File is required"));
            }


            String contentType = file.getContentType();
            if (contentType == null || !contentType.startsWith("image/")) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(Map.of("error", "Only image files are allowed"));
            }


            if (file.getSize() > 5 * 1024 * 1024) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(Map.of("error", "File size must be less than 5MB"));
            }


            String uploadDir = uploadBaseDir + "/animals/";
            File directory = new File(uploadDir);
            if (!directory.exists()) {
                boolean created = directory.mkdirs();
                if (!created) {
                    return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                            .body(Map.of("error", "Could not create upload directory"));
                }
            }


            String originalFilename = file.getOriginalFilename();
            String extension = originalFilename != null && originalFilename.contains(".")
                ? originalFilename.substring(originalFilename.lastIndexOf("."))
                : ".jpg";
            String filename = "animal_" + System.currentTimeMillis() + extension;
            String filePath = uploadDir + filename;


            File dest = new File(filePath);
            file.transferTo(dest);
            log.info("Animal image uploaded successfully");


            String imageUrl = "/uploads/animals/" + filename;

            return ResponseEntity.ok(Map.of(
                    "imageUrl", imageUrl,
                    "message", "Image uploaded successfully"
            ));
        } catch (Exception e) {
            log.warn("Animal image upload failed: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to upload image: " + e.getMessage()));
        }
    }
}
