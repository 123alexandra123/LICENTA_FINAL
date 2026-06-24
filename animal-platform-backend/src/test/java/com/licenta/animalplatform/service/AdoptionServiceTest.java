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
 * verifică regulile de creare, citire, actualizare și ștergere a cererilor de adopție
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
     * pregătește obiectele simulate și datele curate folosite înaintea fiecărui test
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
     * verifică metoda {@code createAdoptionRequest} atunci când cererea de adopție este salvată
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
     * verifică metoda {@code getAllAdoptions} atunci când sunt întoarse toate cererile de adopție
     */
    @Test
    @DisplayName("getAllAdoptions - returneaza toate cererile")
    void getAllAdoptions_ReturnsAllAdoptions() {
        when(adoptionRepository.findAll()).thenReturn(Arrays.asList(pendingAdoption, approvedAdoption, rejectedAdoption));

        List<Adoption> result = adoptionService.getAllAdoptions();

        assertThat(result).hasSize(3);
    }

    /**
     * verifică metoda {@code getAllAdoptions} atunci când repository-ul nu conține înregistrări
     */
    @Test
    @DisplayName("getAllAdoptions - lista goala")
    void getAllAdoptions_EmptyList() {
        when(adoptionRepository.findAll()).thenReturn(List.of());

        List<Adoption> result = adoptionService.getAllAdoptions();

        assertThat(result).isEmpty();
    }


    /**
     * verifică metoda {@code getAdoptionsByAnimal} atunci când sunt întoarse numai cererile potrivite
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
     * verifică metoda {@code getAdoptionsByUser} atunci când sunt întoarse numai cererile potrivite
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
     * verifică metoda {@code getAdoptionsByStatus} atunci când filtrul solicitat este PENDING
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
     * verifică metoda {@code getAdoptionsByStatus} atunci când filtrul solicitat este APPROVED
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
     * verifică metoda {@code getAdoptionsByStatus} atunci când filtrul solicitat este REJECTED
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
     * verifică metoda {@code getAdoptionById} atunci când cererea există și este întoarsă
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
     * verifică metoda {@code getAdoptionById} atunci când înregistrarea nu există și rezultatul este gol
     */
    @Test
    @DisplayName("getAdoptionById - ID inexistent returneaza empty")
    void getAdoptionById_NotFound_ReturnsEmpty() {
        when(adoptionRepository.findById(999L)).thenReturn(Optional.empty());

        Optional<Adoption> result = adoptionService.getAdoptionById(999L);

        assertThat(result).isEmpty();
    }


    /**
     * verifică metoda {@code updateAdoptionStatus} atunci când cererea este aprobată și starea ei se actualizează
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
     * verifică metoda {@code updateAdoptionStatus} atunci când cererea este respinsă și starea ei se actualizează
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
     * verifică metoda {@code updateAdoptionStatus} atunci când data răspunsului este completată automat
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
     * verifică metoda {@code updateAdoptionStatus} atunci când înregistrarea nu există și este aruncată excepția așteptată
     */
    @Test
    @DisplayName("updateAdoptionStatus - ID inexistent arunca exceptie")
    void updateAdoptionStatus_NotFound_ThrowsException() {
        when(adoptionRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> adoptionService.updateAdoptionStatus(999L, "APPROVED", "OK"))
                .isInstanceOf(RuntimeException.class);
    }


    /**
     * verifică metoda {@code deleteAdoption} atunci când identificatorul există și înregistrarea este ștearsă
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
     * verifică metoda {@code deleteAdoption} atunci când înregistrarea nu există și este aruncată excepția așteptată
     */
    @Test
    @DisplayName("deleteAdoption - ID inexistent arunca exceptie")
    void deleteAdoption_NotFound_ThrowsException() {
        when(adoptionRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> adoptionService.deleteAdoption(999L))
                .isInstanceOf(RuntimeException.class);
    }
}
