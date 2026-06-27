package com.licenta.animalplatform.service;

import com.licenta.animalplatform.model.Adoption;
import com.licenta.animalplatform.repository.AdoptionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * verifica regulile de creare, citire, actualizare si stergere a cererilor de adoptie
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("AdoptionService Unit Tests")
class AdoptionServiceTest {

    @Mock
    private AdoptionRepository adoptionRepository;

    @InjectMocks
    private AdoptionService adoptionService;

    private Adoption pendingAdoption;
    private Adoption approvedAdoption;
    private Adoption rejectedAdoption;

    /**
     * pregateste obiectele simulate si datele curate folosite inaintea fiecarui test
     */
    @BeforeEach
    void setUp() {
        pendingAdoption = new Adoption();
        pendingAdoption.setId(1L);
        pendingAdoption.setAnimalId(10L);
        pendingAdoption.setUserId(100);
        pendingAdoption.setStatus("PENDING");
        pendingAdoption.setMessage("Doresc sa adopt acest animal.");
        pendingAdoption.setRequestDate(LocalDateTime.now());

        approvedAdoption = new Adoption();
        approvedAdoption.setId(2L);
        approvedAdoption.setAnimalId(11L);
        approvedAdoption.setUserId(101);
        approvedAdoption.setStatus("APPROVED");
        approvedAdoption.setRequestDate(LocalDateTime.now().minusDays(5));
        approvedAdoption.setResponseDate(LocalDateTime.now());

        rejectedAdoption = new Adoption();
        rejectedAdoption.setId(3L);
        rejectedAdoption.setAnimalId(12L);
        rejectedAdoption.setUserId(102);
        rejectedAdoption.setStatus("REJECTED");
        rejectedAdoption.setRequestDate(LocalDateTime.now().minusDays(3));
    }


    /**
     * verifica metoda {@code createAdoptionRequest} atunci cand cererea de adoptie este salvata
     */
    @Test
    @DisplayName("createAdoptionRequest - salveaza cererea de adoptie")
    void createAdoptionRequest_SavesAdoption() {
        when(adoptionRepository.save(pendingAdoption)).thenReturn(pendingAdoption);

        Adoption result = adoptionService.createAdoptionRequest(pendingAdoption);

        assertThat(result).isNotNull();
        assertThat(result.getStatus()).isEqualTo("PENDING");
        assertThat(result.getAnimalId()).isEqualTo(10L);
        verify(adoptionRepository, times(1)).save(pendingAdoption);
    }


    /**
     * verifica metoda {@code getAllAdoptions} atunci cand sunt intoarse toate cererile de adoptie
     */
    @Test
    @DisplayName("getAllAdoptions - returneaza toate cererile")
    void getAllAdoptions_ReturnsAllAdoptions() {
        when(adoptionRepository.findAll()).thenReturn(Arrays.asList(pendingAdoption, approvedAdoption, rejectedAdoption));

        List<Adoption> result = adoptionService.getAllAdoptions();

        assertThat(result).hasSize(3);
    }

    /**
     * verifica metoda {@code getAllAdoptions} atunci cand repository-ul nu contine inregistrari
     */
    @Test
    @DisplayName("getAllAdoptions - lista goala")
    void getAllAdoptions_EmptyList() {
        when(adoptionRepository.findAll()).thenReturn(List.of());

        List<Adoption> result = adoptionService.getAllAdoptions();

        assertThat(result).isEmpty();
    }


    /**
     * verifica metoda {@code getAdoptionsByAnimal} atunci cand sunt intoarse numai cererile potrivite
     */
    @Test
    @DisplayName("getAdoptionsByAnimal - filtreaza dupa animalId")
    void getAdoptionsByAnimal_ReturnsCorrectAdoptions() {
        when(adoptionRepository.findByAnimalId(10L)).thenReturn(List.of(pendingAdoption));

        List<Adoption> result = adoptionService.getAdoptionsByAnimal(10L);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getAnimalId()).isEqualTo(10L);
    }


    /**
     * verifica metoda {@code getAdoptionsByUser} atunci cand sunt intoarse numai cererile potrivite
     */
    @Test
    @DisplayName("getAdoptionsByUser - filtreaza dupa userId")
    void getAdoptionsByUser_ReturnsCorrectAdoptions() {
        when(adoptionRepository.findByUserId(100)).thenReturn(List.of(pendingAdoption));

        List<Adoption> result = adoptionService.getAdoptionsByUser(100);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getUserId()).isEqualTo(100);
    }


    /**
     * verifica metoda {@code getAdoptionsByStatus} atunci cand filtrul solicitat este PENDING
     */
    @Test
    @DisplayName("getAdoptionsByStatus - returneaza cereri PENDING")
    void getAdoptionsByStatus_PendingStatus() {
        when(adoptionRepository.findByStatus("PENDING")).thenReturn(List.of(pendingAdoption));

        List<Adoption> result = adoptionService.getAdoptionsByStatus("PENDING");

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getStatus()).isEqualTo("PENDING");
    }

    /**
     * verifica metoda {@code getAdoptionsByStatus} atunci cand filtrul solicitat este APPROVED
     */
    @Test
    @DisplayName("getAdoptionsByStatus - returneaza cereri APPROVED")
    void getAdoptionsByStatus_ApprovedStatus() {
        when(adoptionRepository.findByStatus("APPROVED")).thenReturn(List.of(approvedAdoption));

        List<Adoption> result = adoptionService.getAdoptionsByStatus("APPROVED");

        assertThat(result).hasSize(1);
        assertThat(result).allMatch(a -> "APPROVED".equals(a.getStatus()));
    }

    /**
     * verifica metoda {@code getAdoptionsByStatus} atunci cand filtrul solicitat este REJECTED
     */
    @Test
    @DisplayName("getAdoptionsByStatus - returneaza cereri REJECTED")
    void getAdoptionsByStatus_RejectedStatus() {
        when(adoptionRepository.findByStatus("REJECTED")).thenReturn(List.of(rejectedAdoption));

        List<Adoption> result = adoptionService.getAdoptionsByStatus("REJECTED");

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getStatus()).isEqualTo("REJECTED");
    }


    /**
     * verifica metoda {@code getAdoptionById} atunci cand cererea exista si este intoarsa
     */
    @Test
    @DisplayName("getAdoptionById - gaseste cererea")
    void getAdoptionById_Found_ReturnsAdoption() {
        when(adoptionRepository.findById(1L)).thenReturn(Optional.of(pendingAdoption));

        Optional<Adoption> result = adoptionService.getAdoptionById(1L);

        assertThat(result).isPresent();
        assertThat(result.get().getId()).isEqualTo(1L);
    }

    /**
     * verifica metoda {@code getAdoptionById} atunci cand inregistrarea nu exista si rezultatul este gol
     */
    @Test
    @DisplayName("getAdoptionById - ID inexistent returneaza empty")
    void getAdoptionById_NotFound_ReturnsEmpty() {
        when(adoptionRepository.findById(999L)).thenReturn(Optional.empty());

        Optional<Adoption> result = adoptionService.getAdoptionById(999L);

        assertThat(result).isEmpty();
    }


    /**
     * verifica metoda {@code updateAdoptionStatus} atunci cand cererea este aprobata si starea ei se actualizeaza
     */
    @Test
    @DisplayName("updateAdoptionStatus - aproba cererea de adoptie")
    void updateAdoptionStatus_Approve_UpdatesStatus() {
        when(adoptionRepository.findById(1L)).thenReturn(Optional.of(pendingAdoption));
        when(adoptionRepository.save(any(Adoption.class))).thenAnswer(inv -> inv.getArgument(0));

        Adoption result = adoptionService.updateAdoptionStatus(1L, "APPROVED", "Cerere aprobata!");

        assertThat(result.getStatus()).isEqualTo("APPROVED");
        assertThat(result.getResponseMessage()).isEqualTo("Cerere aprobata!");
        assertThat(result.getResponseDate()).isNotNull();
    }

    /**
     * verifica metoda {@code updateAdoptionStatus} atunci cand cererea este respinsa si starea ei se actualizeaza
     */
    @Test
    @DisplayName("updateAdoptionStatus - respinge cererea de adoptie")
    void updateAdoptionStatus_Reject_UpdatesStatus() {
        when(adoptionRepository.findById(1L)).thenReturn(Optional.of(pendingAdoption));
        when(adoptionRepository.save(any(Adoption.class))).thenAnswer(inv -> inv.getArgument(0));

        Adoption result = adoptionService.updateAdoptionStatus(1L, "REJECTED", "Nu indepliniti criteriile.");

        assertThat(result.getStatus()).isEqualTo("REJECTED");
        assertThat(result.getResponseMessage()).isEqualTo("Nu indepliniti criteriile.");
    }

    /**
     * verifica metoda {@code updateAdoptionStatus} atunci cand data raspunsului este completata automat
     */
    @Test
    @DisplayName("updateAdoptionStatus - data raspunsului setata automat")
    void updateAdoptionStatus_ResponseDateIsAutoSet() {
        LocalDateTime before = LocalDateTime.now().minusSeconds(1);
        when(adoptionRepository.findById(1L)).thenReturn(Optional.of(pendingAdoption));
        when(adoptionRepository.save(any(Adoption.class))).thenAnswer(inv -> inv.getArgument(0));

        Adoption result = adoptionService.updateAdoptionStatus(1L, "APPROVED", "OK");

        assertThat(result.getResponseDate()).isAfterOrEqualTo(before);
    }

    /**
     * verifica metoda {@code updateAdoptionStatus} atunci cand inregistrarea nu exista si este aruncata exceptia asteptata
     */
    @Test
    @DisplayName("updateAdoptionStatus - ID inexistent arunca exceptie")
    void updateAdoptionStatus_NotFound_ThrowsException() {
        when(adoptionRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> adoptionService.updateAdoptionStatus(999L, "APPROVED", "OK"))
                .isInstanceOf(RuntimeException.class);
    }


    /**
     * verifica metoda {@code deleteAdoption} atunci cand identificatorul exista si inregistrarea este stearsa
     */
    @Test
    @DisplayName("deleteAdoption - sterge cererea")
    void deleteAdoption_ExistingId_Deletes() {
        when(adoptionRepository.findById(1L)).thenReturn(Optional.of(pendingAdoption));
        doNothing().when(adoptionRepository).delete(pendingAdoption);

        adoptionService.deleteAdoption(1L);

        verify(adoptionRepository, times(1)).delete(pendingAdoption);
    }

    /**
     * verifica metoda {@code deleteAdoption} atunci cand inregistrarea nu exista si este aruncata exceptia asteptata
     */
    @Test
    @DisplayName("deleteAdoption - ID inexistent arunca exceptie")
    void deleteAdoption_NotFound_ThrowsException() {
        when(adoptionRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> adoptionService.deleteAdoption(999L))
                .isInstanceOf(RuntimeException.class);
    }
}
