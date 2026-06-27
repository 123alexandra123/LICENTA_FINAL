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
 * ofera endpoint-urile pentru consultarea, adaugarea si administrarea animalelor din platforma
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
     * intoarce animalele afisate in dashboard si aplica filtrele primite din query atunci cand utilizatorul le completeaza
     *
     * @param species specia dupa care se filtreaza animalele, daca este aleasa in interfata
     * @param status starea animalului dupa care se filtreaza lista, de exemplu disponibil sau adoptat
     * @param ageMin varsta minima acceptata pentru rezultatele afisate
     * @param ageMax varsta maxima acceptata pentru rezultatele afisate
     * @param gender genul animalului folosit la filtrare, daca este selectat
     * @param query textul introdus pentru cautarea dupa nume sau alte informatii relevante
     * @return lista animalelor care respecta filtrele primite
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
     * cauta animalul dupa identificatorul primit in adresa
     *
     * @param id identificatorul animalului care trebuie gasit
     * @return datele complete ale animalului, sau raspuns not found daca animalul nu exista
     */
    @GetMapping("/{id}")
    public ResponseEntity<Animal> getAnimalById(@PathVariable Long id) {
        return animalService.getAnimalById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * intoarce animalele care sunt inca disponibile pentru adoptie
     *
     * @return lista animalelor care pot fi adoptate in acel moment
     */
    @GetMapping("/available")
    public ResponseEntity<List<Animal>> getAvailableAnimals() {
        List<Animal> animals = animalService.getAvailableAnimals();
        return ResponseEntity.ok(animals);
    }

    /**
     * intoarce lista speciilor existente in baza de date, fara valori duplicate
     *
     * @return lista speciilor folosite pentru filtrarea animalelor in frontend
     */
    @GetMapping("/species")
    public ResponseEntity<List<String>> getDistinctSpecies() {
        return ResponseEntity.ok(animalService.getDistinctSpecies());
    }

    /**
     * filtreaza animalele dupa specia primita in adresa
     *
     * @param species specia pentru care se cauta animalele
     * @return lista animalelor care apartin speciei indicate
     */
    @GetMapping("/species/{species}")
    public ResponseEntity<List<Animal>> getAnimalsBySpecies(@PathVariable String species) {
        List<Animal> animals = animalService.getAnimalsBySpecies(species);
        return ResponseEntity.ok(animals);
    }

    /**
     * filtreaza animalele dupa starea curenta a adoptiei
     *
     * @param status starea dupa care se cauta animalele
     * @return lista animalelor care au starea indicata
     */
    @GetMapping("/status/{status}")
    public ResponseEntity<List<Animal>> getAnimalsByStatus(@PathVariable String status) {
        List<Animal> animals = animalService.getAnimalsByStatus(status);
        return ResponseEntity.ok(animals);
    }

    /**
     * valideaza si salveaza in catalog datele unui animal nou
     *
     * @param animal datele animalului trimise din formular
     * @return animalul salvat, impreuna cu identificatorul generat in baza de date
     */
    @PostMapping
    public ResponseEntity<Animal> createAnimal(@RequestBody Animal animal) {
        Animal createdAnimal = animalService.createAnimal(animal);
        return ResponseEntity.status(HttpStatus.CREATED).body(createdAnimal);
    }

    /**
     * actualizeaza datele animalului identificat prin adresa cererii
     *
     * @param id identificatorul animalului care trebuie actualizat
     * @param animal noile date trimise pentru animal
     * @return animalul actualizat, sau raspuns not found daca identificatorul nu exista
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
     * schimba starea adoptiei pentru animalul indicat si aplica restrictiile speciale pentru rolul de medic veterinar
     *
     * @param id identificatorul animalului pentru care se schimba statusul
     * @param status noul status primit in corpul cererii
     * @return animalul cu statusul actualizat, raspuns forbidden pentru tranzitii nepermise sau not found daca animalul nu exista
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
     * verifica daca utilizatorul autentificat are rolul cerut pentru operatia curenta
     *
     * @param authentication obiectul Spring Security care contine utilizatorul autentificat si rolurile lui
     * @param role rolul care trebuie gasit in lista de autoritati
     * @return true daca utilizatorul are rolul cerut, altfel false
     */
    private boolean hasRole(Authentication authentication, String role) {
        return authentication != null && authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(role::equals);
    }

    /**
     * verifica daca medicul veterinar poate face tranzitia de status ceruta pentru animal
     *
     * @param animalId identificatorul animalului pentru care se cere schimbarea statusului
     * @param requestedStatus statusul nou solicitat de medicul veterinar
     * @return true daca tranzitia este permisa pentru medicul veterinar, altfel false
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
     * sterge animalul si curata informatiile dependente care nu mai sunt necesare
     *
     * @param id identificatorul animalului care trebuie sters
     * @return raspuns fara continut daca stergerea reuseste, sau not found daca animalul nu exista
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
     * salveaza imaginea incarcata pentru un animal si intoarce adresa publica a fisierului
     *
     * @param file fisierul imagine trimis din formularul de incarcare
     * @return adresa imaginii salvate, sau un mesaj de eroare daca fisierul nu este valid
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
