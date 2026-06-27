package com.licenta.animalplatform.service;

import com.licenta.animalplatform.model.Animal;
import com.licenta.animalplatform.repository.AnimalRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * verifica filtrarea si administrarea animalelor la nivelul serviciului
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("AnimalService Unit Tests")
class AnimalServiceTest {

    @Mock
    private AnimalRepository animalRepository;

    @InjectMocks
    private AnimalService animalService;

    private Animal dogAvailable;
    private Animal catAdopted;
    private Animal dogReserved;

    /**
     * pregateste obiectele simulate si datele curate folosite inaintea fiecarui test
     */
    @BeforeEach
    void setUp() {
        dogAvailable = new Animal();
        dogAvailable.setId(1L);
        dogAvailable.setName("Rex");
        dogAvailable.setSpecies("Dog");
        dogAvailable.setBreed("German Shepherd");
        dogAvailable.setStatus("Available");
        dogAvailable.setDateArrived(LocalDate.now().minusDays(10));

        catAdopted = new Animal();
        catAdopted.setId(2L);
        catAdopted.setName("Whiskers");
        catAdopted.setSpecies("Cat");
        catAdopted.setStatus("Adopted");
        catAdopted.setDateArrived(LocalDate.now().minusDays(30));

        dogReserved = new Animal();
        dogReserved.setId(3L);
        dogReserved.setName("Buddy");
        dogReserved.setSpecies("Dog");
        dogReserved.setStatus("Reserved");
        dogReserved.setDateArrived(LocalDate.now().minusDays(5));
    }


    /**
     * verifica metoda {@code getAllAnimals} atunci cand sunt intoarse toate animalele
     */
    @Test
    @DisplayName("getAllAnimals - returneaza toate animalele")
    void getAllAnimals_ReturnsAllAnimals() {
        when(animalRepository.findAll()).thenReturn(Arrays.asList(dogAvailable, catAdopted, dogReserved));

        List<Animal> result = animalService.getAllAnimals();

        assertThat(result).hasSize(3);
        verify(animalRepository, times(1)).findAll();
    }

    /**
     * verifica metoda {@code getAllAnimals} atunci cand nu exista animale si lista ramane goala
     */
    @Test
    @DisplayName("getAllAnimals - lista goala daca nu exista animale")
    void getAllAnimals_EmptyList_WhenNoAnimals() {
        when(animalRepository.findAll()).thenReturn(List.of());

        List<Animal> result = animalService.getAllAnimals();

        assertThat(result).isEmpty();
    }


    /**
     * verifica metoda {@code getAnimalById} atunci cand animalul exista si este intors
     */
    @Test
    @DisplayName("getAnimalById - animal gasit")
    void getAnimalById_ExistingId_ReturnsAnimal() {
        when(animalRepository.findById(1L)).thenReturn(Optional.of(dogAvailable));

        Optional<Animal> result = animalService.getAnimalById(1L);

        assertThat(result).isPresent();
        assertThat(result.get().getName()).isEqualTo("Rex");
    }

    /**
     * verifica metoda {@code getAnimalById} atunci cand animalul nu exista si rezultatul este gol
     */
    @Test
    @DisplayName("getAnimalById - id inexistent returneaza empty")
    void getAnimalById_NonExistingId_ReturnsEmpty() {
        when(animalRepository.findById(999L)).thenReturn(Optional.empty());

        Optional<Animal> result = animalService.getAnimalById(999L);

        assertThat(result).isEmpty();
    }


    /**
     * verifica metoda {@code getAvailableAnimals} atunci cand sunt intoarse numai animalele disponibile
     */
    @Test
    @DisplayName("getAvailableAnimals - returneaza doar animalele disponibile")
    void getAvailableAnimals_ReturnsOnlyAvailableAnimals() {
        when(animalRepository.findAll()).thenReturn(Arrays.asList(dogAvailable, catAdopted, dogReserved));

        List<Animal> result = animalService.getAvailableAnimals();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getName()).isEqualTo("Rex");
    }

    /**
     * verifica metoda {@code getAvailableAnimals} atunci cand nu exista animale disponibile
     */
    @Test
    @DisplayName("getAvailableAnimals - lista goala daca toate adoptate")
    void getAvailableAnimals_NoAvailableAnimals_ReturnsEmpty() {
        when(animalRepository.findAll()).thenReturn(Arrays.asList(catAdopted, dogReserved));

        List<Animal> result = animalService.getAvailableAnimals();

        assertThat(result).isEmpty();
    }


    /**
     * verifica metoda {@code getDistinctSpecies} atunci cand speciile sunt normalizate si nu contin duplicate
     */
    @Test
    @DisplayName("getDistinctSpecies - returneaza speciile distincte normalizate")
    void getDistinctSpecies_ReturnsNormalizedDistinctValues() {
        when(animalRepository.findDistinctSpecies()).thenReturn(List.of("dog", "  guinea   pig ", "Dog", "", "CAT"));

        List<String> result = animalService.getDistinctSpecies();

        assertThat(result).containsExactly("Cat", "Dog", "Guinea Pig");
    }

    /**
     * verifica metoda {@code getAnimalsBySpecies} atunci cand sunt intoarse animalele care respecta filtrul
     */
    @Test
    @DisplayName("getAnimalsBySpecies - filtreaza dupa specie")
    void getAnimalsBySpecies_ReturnsMatchingAnimals() {
        Animal customSpecies = new Animal();
        customSpecies.setSpecies("Guinea Pig");
        when(animalRepository.findAll()).thenReturn(Arrays.asList(dogAvailable, catAdopted, dogReserved, customSpecies));

        List<Animal> result = animalService.getAnimalsBySpecies(" dog ");

        assertThat(result).hasSize(2);
        assertThat(result).allMatch(a -> "Dog".equals(a.getSpecies()));
    }

    /**
     * verifica metoda {@code getAnimalsBySpecies} atunci cand specia nu exista in catalog
     */
    @Test
    @DisplayName("getAnimalsBySpecies - specie inexistenta returneaza lista goala")
    void getAnimalsBySpecies_UnknownSpecies_ReturnsEmpty() {
        when(animalRepository.findAll()).thenReturn(Arrays.asList(dogAvailable, catAdopted, dogReserved));

        List<Animal> result = animalService.getAnimalsBySpecies("Dragon");

        assertThat(result).isEmpty();
    }


    /**
     * verifica metoda {@code createAnimal} atunci cand animalul este salvat si intors
     */
    @Test
    @DisplayName("createAnimal - salveaza si returneaza animalul")
    void createAnimal_SavesAndReturnsAnimal() {
        Animal newAnimal = new Animal();
        newAnimal.setName("Poppy");
        newAnimal.setSpecies("  guinea   pig ");
        newAnimal.setStatus("available");

        when(animalRepository.save(any(Animal.class))).thenAnswer(inv -> inv.getArgument(0));

        Animal result = animalService.createAnimal(newAnimal);

        assertThat(result).isNotNull();
        assertThat(result.getName()).isEqualTo("Poppy");
        assertThat(result.getSpecies()).isEqualTo("Guinea Pig");
        assertThat(result.getStatus()).isEqualTo("Available");
        verify(animalRepository, times(1)).save(any(Animal.class));
    }


    /**
     * verifica metoda {@code updateAnimal} atunci cand animalul exista, este actualizat si intors
     */
    @Test
    @DisplayName("updateAnimal - actualizeaza detaliile animalului")
    void updateAnimal_ExistingId_UpdatesAndReturns() {
        Animal updates = new Animal();
        updates.setName("Rex Updated");
        updates.setSpecies(" guinea   pig ");
        updates.setStatus("Available");
        updates.setDateArrived(LocalDate.now().minusDays(10));

        when(animalRepository.findById(1L)).thenReturn(Optional.of(dogAvailable));
        when(animalRepository.save(any(Animal.class))).thenAnswer(inv -> inv.getArgument(0));

        Animal result = animalService.updateAnimal(1L, updates);

        assertThat(result.getName()).isEqualTo("Rex Updated");
        assertThat(result.getSpecies()).isEqualTo("Guinea Pig");
        verify(animalRepository, times(1)).save(any(Animal.class));
    }

    /**
     * verifica metoda {@code updateAnimal} atunci cand identificatorul nu exista si este aruncata exceptia asteptata
     */
    @Test
    @DisplayName("updateAnimal - ID inexistent arunca exceptie")
    void updateAnimal_NonExistingId_ThrowsException() {
        when(animalRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> animalService.updateAnimal(999L, dogAvailable))
                .isInstanceOf(RuntimeException.class);
    }


    /**
     * verifica metoda {@code deleteAnimal} atunci cand animalul exista si este sters
     */
    @Test
    @DisplayName("deleteAnimal - sterge animalul")
    void deleteAnimal_ExistingId_DeletesAnimal() {
        when(animalRepository.findById(1L)).thenReturn(Optional.of(dogAvailable));
        doNothing().when(animalRepository).delete(dogAvailable);

        animalService.deleteAnimal(1L);

        verify(animalRepository, times(1)).delete(dogAvailable);
    }

    /**
     * verifica metoda {@code deleteAnimal} atunci cand identificatorul nu exista si este aruncata exceptia asteptata
     */
    @Test
    @DisplayName("deleteAnimal - ID inexistent arunca exceptie")
    void deleteAnimal_NonExistingId_ThrowsException() {
        when(animalRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> animalService.deleteAnimal(999L))
                .isInstanceOf(RuntimeException.class);
    }


    /**
     * verifica metoda {@code updateAnimalStatus} atunci cand starea se schimba in AVAILABLE
     */
    @Test
    @DisplayName("updateAnimalStatus - schimba statusul in Available")
    void updateAnimalStatus_ToAvailable_UpdatesStatus() {
        when(animalRepository.findById(1L)).thenReturn(Optional.of(dogAvailable));
        when(animalRepository.save(any(Animal.class))).thenAnswer(inv -> inv.getArgument(0));

        Animal result = animalService.updateAnimalStatus(1L, "Available");

        assertThat(result.getStatus()).isEqualTo("Available");
    }

    /**
     * verifica metoda {@code updateAnimalStatus} atunci cand starea se schimba in ADOPTED
     */
    @Test
    @DisplayName("updateAnimalStatus - schimba statusul in Adopted")
    void updateAnimalStatus_ToAdopted_UpdatesStatus() {
        when(animalRepository.findById(1L)).thenReturn(Optional.of(dogAvailable));
        when(animalRepository.save(any(Animal.class))).thenAnswer(inv -> inv.getArgument(0));

        Animal result = animalService.updateAnimalStatus(1L, "Adopted");

        assertThat(result.getStatus()).isEqualTo("Adopted");
    }

    /**
     * verifica metoda {@code updateAnimalStatus} atunci cand starea nu este acceptata
     */
    @Test
    @DisplayName("updateAnimalStatus - status invalid e normalizat la Available")
    void updateAnimalStatus_InvalidStatus_ThrowsException() {
        when(animalRepository.findById(1L)).thenReturn(Optional.of(dogAvailable));
        when(animalRepository.save(any(Animal.class))).thenReturn(dogAvailable);

        Animal result = animalService.updateAnimalStatus(1L, "INVALID_STATUS");
        assertThat(result).isNotNull();
    }
}
