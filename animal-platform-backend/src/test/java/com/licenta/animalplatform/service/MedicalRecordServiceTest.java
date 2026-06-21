package com.licenta.animalplatform.service;

import com.licenta.animalplatform.model.MedicalRecord;
import com.licenta.animalplatform.repository.MedicalRecordRepository;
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

@ExtendWith(MockitoExtension.class)
@DisplayName("MedicalRecordService Unit Tests")
class MedicalRecordServiceTest {

    @Mock
    private MedicalRecordRepository medicalRecordRepository;

    @InjectMocks
    private MedicalRecordService medicalRecordService;

    private MedicalRecord recordDog;
    private MedicalRecord recordCat;

    @BeforeEach
    void setUp() {
        recordDog = new MedicalRecord();
        recordDog.setId(1L);
        recordDog.setAnimalId(10L);
        recordDog.setVetId(5);
        recordDog.setDiagnosis("Raceala");
        recordDog.setTreatment("Antibiotice");
        recordDog.setNotes("Sa revina dupa 7 zile");
        recordDog.setRecordDate(LocalDateTime.now());

        recordCat = new MedicalRecord();
        recordCat.setId(2L);
        recordCat.setAnimalId(11L);
        recordCat.setVetId(5);
        recordCat.setDiagnosis("Paraziti externi");
        recordCat.setTreatment("Antiparazitar");
        recordCat.setRecordDate(LocalDateTime.now().minusDays(7));
    }


    @Test
    @DisplayName("getAllMedicalRecords - returneaza toate fisele medicale")
    void getAllMedicalRecords_ReturnsAll() {
        when(medicalRecordRepository.findAll()).thenReturn(Arrays.asList(recordDog, recordCat));

        List<MedicalRecord> result = medicalRecordService.getAllMedicalRecords();

        assertThat(result).hasSize(2);
        verify(medicalRecordRepository).findAll();
    }

    @Test
    @DisplayName("getAllMedicalRecords - returneaza lista goala")
    void getAllMedicalRecords_EmptyList() {
        when(medicalRecordRepository.findAll()).thenReturn(List.of());

        List<MedicalRecord> result = medicalRecordService.getAllMedicalRecords();

        assertThat(result).isEmpty();
    }


    @Test
    @DisplayName("getMedicalRecordsByAnimal - filtreaza dupa animalId")
    void getMedicalRecordsByAnimal_ReturnsCorrectRecords() {
        when(medicalRecordRepository.findByAnimalIdOrderByRecordDateDesc(10L))
                .thenReturn(List.of(recordDog));

        List<MedicalRecord> result = medicalRecordService.getMedicalRecordsByAnimal(10L);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getAnimalId()).isEqualTo(10L);
    }

    @Test
    @DisplayName("getMedicalRecordsByAnimal - animal fara fise returneaza lista goala")
    void getMedicalRecordsByAnimal_NoRecords_ReturnsEmpty() {
        when(medicalRecordRepository.findByAnimalIdOrderByRecordDateDesc(999L))
                .thenReturn(List.of());

        List<MedicalRecord> result = medicalRecordService.getMedicalRecordsByAnimal(999L);

        assertThat(result).isEmpty();
    }


    @Test
    @DisplayName("getMedicalRecordsByVet - filtreaza dupa vetId")
    void getMedicalRecordsByVet_ReturnsCorrectRecords() {
        when(medicalRecordRepository.findByVetId(5)).thenReturn(Arrays.asList(recordDog, recordCat));

        List<MedicalRecord> result = medicalRecordService.getMedicalRecordsByVet(5);

        assertThat(result).hasSize(2);
        assertThat(result).allMatch(r -> r.getVetId() == 5);
    }


    @Test
    @DisplayName("getMedicalRecordById - gaseste fisa")
    void getMedicalRecordById_Found() {
        when(medicalRecordRepository.findById(1L)).thenReturn(Optional.of(recordDog));

        Optional<MedicalRecord> result = medicalRecordService.getMedicalRecordById(1L);

        assertThat(result).isPresent();
        assertThat(result.get().getDiagnosis()).isEqualTo("Raceala");
    }

    @Test
    @DisplayName("getMedicalRecordById - ID inexistent")
    void getMedicalRecordById_NotFound() {
        when(medicalRecordRepository.findById(999L)).thenReturn(Optional.empty());

        Optional<MedicalRecord> result = medicalRecordService.getMedicalRecordById(999L);

        assertThat(result).isEmpty();
    }


    @Test
    @DisplayName("createMedicalRecord - salveaza fisa medicala noua")
    void createMedicalRecord_SavesRecord() {
        when(medicalRecordRepository.save(recordDog)).thenReturn(recordDog);

        MedicalRecord result = medicalRecordService.createMedicalRecord(recordDog);

        assertThat(result).isNotNull();
        assertThat(result.getDiagnosis()).isEqualTo("Raceala");
        verify(medicalRecordRepository).save(recordDog);
    }


    @Test
    @DisplayName("updateMedicalRecord - actualizeaza fisa medicala")
    void updateMedicalRecord_ExistingId_UpdatesRecord() {
        MedicalRecord updates = new MedicalRecord();
        updates.setDiagnosis("Bronhopneumonie");
        updates.setTreatment("Tratament intensiv");
        updates.setNotes("Stare grava, monitorizare constanta");
        updates.setRecordDate(LocalDateTime.now());

        when(medicalRecordRepository.findById(1L)).thenReturn(Optional.of(recordDog));
        when(medicalRecordRepository.save(any(MedicalRecord.class))).thenAnswer(inv -> inv.getArgument(0));

        MedicalRecord result = medicalRecordService.updateMedicalRecord(1L, updates);

        assertThat(result.getDiagnosis()).isEqualTo("Bronhopneumonie");
        assertThat(result.getTreatment()).isEqualTo("Tratament intensiv");
    }

    @Test
    @DisplayName("updateMedicalRecord - ID inexistent arunca exceptie")
    void updateMedicalRecord_NotFound_ThrowsException() {
        when(medicalRecordRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> medicalRecordService.updateMedicalRecord(999L, recordDog))
                .isInstanceOf(RuntimeException.class);
    }


    @Test
    @DisplayName("deleteMedicalRecord - sterge fisa medicala")
    void deleteMedicalRecord_ExistingId_Deletes() {
        when(medicalRecordRepository.findById(1L)).thenReturn(Optional.of(recordDog));
        doNothing().when(medicalRecordRepository).delete(recordDog);

        medicalRecordService.deleteMedicalRecord(1L);

        verify(medicalRecordRepository, times(1)).delete(recordDog);
    }

    @Test
    @DisplayName("deleteMedicalRecord - ID inexistent arunca exceptie")
    void deleteMedicalRecord_NotFound_ThrowsException() {
        when(medicalRecordRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> medicalRecordService.deleteMedicalRecord(999L))
                .isInstanceOf(RuntimeException.class);
    }
}
