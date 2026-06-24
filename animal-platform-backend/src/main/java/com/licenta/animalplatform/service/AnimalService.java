package com.licenta.animalplatform.service;

import com.licenta.animalplatform.model.Animal;
import com.licenta.animalplatform.repository.AnimalRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * conține regulile de administrare a animalelor și sincronizează schimbările de status cu adopțiile existente
 */
@Service
public class AnimalService {

    private static final String STATUS_AVAILABLE = "Available";
    private static final String STATUS_RESERVED = "Reserved";
    private static final String STATUS_ADOPTED = "Adopted";
    private static final String STATUS_MEDICAL_TREATMENT = "Medical Treatment";
    private static final Set<String> VALID_STATUSES = Set.of(
            STATUS_AVAILABLE,
            STATUS_RESERVED,
            STATUS_ADOPTED,
            STATUS_MEDICAL_TREATMENT
    );

    @Autowired
    private AnimalRepository animalRepository;

    /**
     * transformă variantele de status într-o valoare unică, folosită consecvent în aplicație
     */
    private String normalizeStatus(String status) {
        if (status == null) {
            return STATUS_AVAILABLE;
        }

        String s = status.trim();
        if (s.startsWith("\"") && s.endsWith("\"") && s.length() >= 2) {
            s = s.substring(1, s.length() - 1).trim();
        }

        String lower = s.toLowerCase();
        if (lower.equals("available")) return STATUS_AVAILABLE;
        if (lower.equals("reserved")) return STATUS_RESERVED;
        if (lower.equals("adopted")) return STATUS_ADOPTED;
        if (lower.equals("medical treatment") || lower.equals("under medical care") || lower.equals("medical")) {
            return STATUS_MEDICAL_TREATMENT;
        }

        return STATUS_AVAILABLE;
    }

    /**
     * curăță denumirea speciei înainte de salvare sau filtrare
     */
    private String normalizeSpecies(String species) {
        if (species == null) {
            return "";
        }

        String normalized = species.trim().replaceAll("\\s+", " ");
        if (normalized.startsWith("\"") && normalized.endsWith("\"") && normalized.length() >= 2) {
            normalized = normalized.substring(1, normalized.length() - 1).trim();
        }

        if (normalized.isBlank()) {
            return "";
        }

        String[] words = normalized.split(" ");
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < words.length; i++) {
            String word = words[i];
            if (word.isBlank()) {
                continue;
            }

            if (builder.length() > 0) {
                builder.append(' ');
            }

            builder.append(word.substring(0, 1).toUpperCase())
                    .append(word.substring(1).toLowerCase());
        }

        return builder.toString();
    }

    /**
     * întoarce animalele din catalog, aplicând filtrele primite atunci când acestea sunt prezente
     */
    public List<Animal> getAllAnimals() {
        return animalRepository.findAll();
    }

    /**
     * aplică filtrele de căutare peste catalogul de animale
     */
    public List<Animal> getFilteredAnimals(String species, String status, Integer ageMin, Integer ageMax, String gender, String query) {
        List<Animal> animals = animalRepository.findAll();
        String normalizedSpecies = species == null || species.isBlank() ? null : normalizeSpecies(species);
        String normalizedStatus = status == null || status.isBlank() ? null : normalizeStatus(status);

        return animals.stream()
                .filter(animal -> normalizedSpecies == null
                        || normalizeSpecies(animal.getSpecies()).equalsIgnoreCase(normalizedSpecies))
                .filter(animal -> normalizedStatus == null || normalizeStatus(animal.getStatus()).equals(normalizedStatus))
                .filter(animal -> ageMin == null || (animal.getAge() != null && animal.getAge() >= ageMin))
                .filter(animal -> ageMax == null || (animal.getAge() != null && animal.getAge() <= ageMax))
                .filter(animal -> gender == null || animal.getGender().equalsIgnoreCase(gender))
                .filter(animal -> query == null ||
                        animal.getName().toLowerCase().contains(query.toLowerCase()) ||
                        (animal.getBreed() != null && animal.getBreed().toLowerCase().contains(query.toLowerCase())))
                .toList();
    }

    /**
     * caută animalul după identificator și întoarce datele sale complete
     */
    public Optional<Animal> getAnimalById(Long id) {
        return animalRepository.findById(id);
    }

    /**
     * întoarce animalele care sunt încă disponibile pentru adopție
     */
    public List<Animal> getAvailableAnimals() {
        return animalRepository.findAll().stream()
                .filter(animal -> STATUS_AVAILABLE.equals(normalizeStatus(animal.getStatus())))
                .sorted((a, b) -> b.getDateArrived().compareTo(a.getDateArrived()))
                .toList();
    }

    /**
     * întoarce lista speciilor existente, fără valori duplicate
     */
    public List<String> getDistinctSpecies() {
        return animalRepository.findDistinctSpecies().stream()
                .map(this::normalizeSpecies)
                .filter(species -> !species.isBlank())
                .distinct()
                .sorted(String::compareToIgnoreCase)
                .toList();
    }

    /**
     * filtrează animalele după specia indicată
     */
    public List<Animal> getAnimalsBySpecies(String species) {
        String normalizedSpecies = normalizeSpecies(species);
        return animalRepository.findAll().stream()
                .filter(animal -> !normalizedSpecies.isBlank())
                .filter(animal -> normalizeSpecies(animal.getSpecies()).equalsIgnoreCase(normalizedSpecies))
                .toList();
    }

    /**
     * filtrează animalele după starea curentă a adopției
     */
    public List<Animal> getAnimalsByStatus(String status) {
        String normalizedStatus = normalizeStatus(status);
        return animalRepository.findAll().stream()
                .filter(animal -> normalizeStatus(animal.getStatus()).equals(normalizedStatus))
                .toList();
    }

    /**
     * validează și salvează un animal nou în catalog
     */
    public Animal createAnimal(Animal animal) {
        animal.setSpecies(normalizeSpecies(animal.getSpecies()));
        animal.setStatus(normalizeStatus(animal.getStatus()));
        return animalRepository.save(animal);
    }

    /**
     * actualizează datele animalului identificat prin URL
     */
    public Animal updateAnimal(Long id, Animal animalDetails) {
        Animal animal = animalRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Animal not found with id: " + id));

        animal.setName(animalDetails.getName());
        animal.setSpecies(normalizeSpecies(animalDetails.getSpecies()));
        animal.setBreed(animalDetails.getBreed());
        animal.setAge(animalDetails.getAge());
        animal.setGender(animalDetails.getGender());
        animal.setDescription(animalDetails.getDescription());
        animal.setImageUrl(animalDetails.getImageUrl());
        animal.setStatus(normalizeStatus(animalDetails.getStatus()));
        animal.setWeight(animalDetails.getWeight());
        animal.setColor(animalDetails.getColor());
        animal.setVaccinated(animalDetails.getVaccinated());
        animal.setNeutered(animalDetails.getNeutered());

        return animalRepository.save(animal);
    }

    /**
     * șterge animalul și curăță informațiile dependente care nu mai sunt necesare
     */
    public void deleteAnimal(Long id) {
        Animal animal = animalRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Animal not found with id: " + id));
        animalRepository.delete(animal);
    }

    /**
     * schimbă starea adopției pentru animalul indicat
     */
    public Animal updateAnimalStatus(Long id, String status) {
        Animal animal = animalRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Animal not found with id: " + id));
        animal.setStatus(normalizeStatus(status));
        return animalRepository.save(animal);
    }

    /**
     * parcurge animalele salvate și aduce toate statusurile la forma folosită în prezent de aplicație
     */
    @Transactional
    public int normalizeAllStatusesInDatabase() {
        List<Animal> animals = animalRepository.findAll();
        int changed = 0;

        for (Animal animal : animals) {
            String current = animal.getStatus();
            String normalized = normalizeStatus(current);
            if (current == null || !normalized.equals(current.trim())) {
                animal.setStatus(normalized);
                changed++;
            }
        }

        if (changed > 0) {
            animalRepository.saveAll(animals);
        }
        return changed;
    }
}
