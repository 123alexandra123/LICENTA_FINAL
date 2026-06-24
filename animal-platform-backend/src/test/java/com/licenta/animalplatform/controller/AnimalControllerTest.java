package com.licenta.animalplatform.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.licenta.animalplatform.config.SecurityConfig;
import com.licenta.animalplatform.model.Animal;
import com.licenta.animalplatform.service.AnimalService;
import com.licenta.animalplatform.security.CustomUserDetailsService;
import com.licenta.animalplatform.util.JwtUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * testează prin MockMvc operațiile REST și autorizarea pentru catalogul de animale
 */
@WebMvcTest(AnimalController.class)
@Import({SecurityConfig.class, TestSecurityBeans.class})
@DisplayName("AnimalController Integration Tests (MockMvc)")
class AnimalControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private AnimalService animalService;

    @MockBean
    private JwtUtil jwtUtil;

    @MockBean
    private CustomUserDetailsService customUserDetailsService;

    private Animal rex;
    private Animal whiskers;

    /**
     * pregătește obiectele simulate și datele curate folosite înaintea fiecărui test
     */
    @BeforeEach
    void setUp() {
        rex = new Animal();
        rex.setId(1L);
        rex.setName("Rex");
        rex.setSpecies("Dog");
        rex.setBreed("German Shepherd");
        rex.setStatus("Available");
        rex.setDateArrived(LocalDate.of(2024, 1, 15));

        whiskers = new Animal();
        whiskers.setId(2L);
        whiskers.setName("Whiskers");
        whiskers.setSpecies("Cat");
        whiskers.setBreed("Siamese");
        whiskers.setStatus("Available");
        whiskers.setDateArrived(LocalDate.of(2024, 2, 10));
    }


    /**
     * verifică scenariul HTTP: GET /api/animals - întoarce lista tuturor animalelor
     */
    @Test
    @DisplayName("GET /api/animals - returneaza lista tuturor animalelor")
    @WithMockUser
    void getAllAnimals_Returns200WithList() throws Exception {
        when(animalService.getFilteredAnimals(any(), any(), any(), any(), any(), any())).thenReturn(Arrays.asList(rex, whiskers));

        mockMvc.perform(get("/api/animals"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].name").value("Rex"))
                .andExpect(jsonPath("$[1].name").value("Whiskers"));
    }

    /**
     * verifică scenariul HTTP: GET /api/animals - listă goală întoarce 200 cu array gol
     */
    @Test
    @DisplayName("GET /api/animals - lista goala returneaza 200 cu array gol")
    @WithMockUser
    void getAllAnimals_EmptyList_Returns200() throws Exception {
        when(animalService.getFilteredAnimals(any(), any(), any(), any(), any(), any())).thenReturn(List.of());

        mockMvc.perform(get("/api/animals"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    /**
     * verifică scenariul HTTP: GET /api/animals - acces public permis fără autentificare
     */
    @Test
    @DisplayName("GET /api/animals - acces public permis fara autentificare")
    void getAllAnimals_PublicEndpoint_Returns200() throws Exception {
        when(animalService.getFilteredAnimals(any(), any(), any(), any(), any(), any())).thenReturn(List.of(rex));

        mockMvc.perform(get("/api/animals"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }


    /**
     * verifică scenariul HTTP: GET /api/animals/{id} - animal existent întoarce 200
     */
    @Test
    @DisplayName("GET /api/animals/{id} - animal existent returneaza 200")
    @WithMockUser
    void getAnimalById_Found_Returns200() throws Exception {
        when(animalService.getAnimalById(1L)).thenReturn(Optional.of(rex));

        mockMvc.perform(get("/api/animals/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Rex"))
                .andExpect(jsonPath("$.species").value("Dog"));
    }

    /**
     * verifică scenariul HTTP: GET /api/animals/{id} - animal inexistent întoarce 404
     */
    @Test
    @DisplayName("GET /api/animals/{id} - animal inexistent returneaza 404")
    @WithMockUser
    void getAnimalById_NotFound_Returns404() throws Exception {
        when(animalService.getAnimalById(999L)).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/animals/999"))
                .andExpect(status().isNotFound());
    }


    /**
     * verifică scenariul HTTP: GET /api/animals/available - întoarce animalele disponibile
     */
    @Test
    @DisplayName("GET /api/animals/available - returneaza animalele disponibile")
    @WithMockUser
    void getAvailableAnimals_Returns200() throws Exception {
        when(animalService.getAvailableAnimals()).thenReturn(List.of(rex));

        mockMvc.perform(get("/api/animals/available"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].status").value("Available"));
    }

    /**
     * verifică scenariul HTTP: GET /api/animals/species - întoarce speciile distincte
     */
    @Test
    @DisplayName("GET /api/animals/species - returneaza speciile distincte")
    @WithMockUser
    void getDistinctSpecies_Returns200() throws Exception {
        when(animalService.getDistinctSpecies()).thenReturn(List.of("Cat", "Dog", "Guinea Pig"));

        mockMvc.perform(get("/api/animals/species"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0]").value("Cat"))
                .andExpect(jsonPath("$[2]").value("Guinea Pig"));
    }


    /**
     * verifică scenariul HTTP: GET /api/animals/species/{species} - filtrează după specie
     */
    @Test
    @DisplayName("GET /api/animals/species/{species} - filtreaza dupa specie")
    @WithMockUser
    void getAnimalsBySpecies_Returns200() throws Exception {
        when(animalService.getAnimalsBySpecies("Dog")).thenReturn(List.of(rex));

        mockMvc.perform(get("/api/animals/species/Dog"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].species").value("Dog"));
    }


    /**
     * verifică scenariul HTTP: POST /api/animals - creează animal nou întoarce 201
     */
    @Test
    @DisplayName("POST /api/animals - creaza animal nou returneaza 201")
    @WithMockUser(roles = "ADMIN")
    void createAnimal_Returns201() throws Exception {
        when(animalService.createAnimal(any(Animal.class))).thenReturn(rex);

        mockMvc.perform(post("/api/animals")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(rex)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Rex"));
    }

    /**
     * verifică scenariul HTTP: POST /api/animals - utilizator neautentificat nu poate crea animal
     */
    @Test
    @DisplayName("POST /api/animals - utilizator neautentificat nu poate crea animal")
    void createAnimal_AnonymousUser_ReturnsForbidden() throws Exception {
        mockMvc.perform(post("/api/animals")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(rex)))
                .andExpect(status().isForbidden());
    }

    /**
     * verifică scenariul HTTP: POST /api/animals - rol USER nu poate crea animal
     */
    @Test
    @DisplayName("POST /api/animals - rol USER nu poate crea animal")
    @WithMockUser(roles = "USER")
    void createAnimal_UserRole_ReturnsForbidden() throws Exception {
        mockMvc.perform(post("/api/animals")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(rex)))
                .andExpect(status().isForbidden());
    }


    /**
     * verifică scenariul HTTP: PUT /api/animals/{id} - actualizează animal întoarce 200
     */
    @Test
    @DisplayName("PUT /api/animals/{id} - actualizeaza animal returneaza 200")
    @WithMockUser(roles = "ADMIN")
    void updateAnimal_Returns200() throws Exception {
        rex.setName("Rex Updated");
        when(animalService.updateAnimal(eq(1L), any(Animal.class))).thenReturn(rex);

        mockMvc.perform(put("/api/animals/1")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(rex)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Rex Updated"));
    }

    /**
     * verifică scenariul HTTP: PUT /api/animals/{id} - rol USER nu poate actualiza animal
     */
    @Test
    @DisplayName("PUT /api/animals/{id} - rol USER nu poate actualiza animal")
    @WithMockUser(roles = "USER")
    void updateAnimal_UserRole_ReturnsForbidden() throws Exception {
        mockMvc.perform(put("/api/animals/1")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(rex)))
                .andExpect(status().isForbidden());
    }


    /**
     * verifică scenariul HTTP: DELETE /api/animals/{id} - șterge animal întoarce 204
     */
    @Test
    @DisplayName("DELETE /api/animals/{id} - sterge animal returneaza 204")
    @WithMockUser(roles = "ADMIN")
    void deleteAnimal_Returns204() throws Exception {
        when(animalService.getAnimalById(1L)).thenReturn(Optional.of(rex));

        mockMvc.perform(delete("/api/animals/1")
                .with(csrf()))
                .andExpect(status().isNoContent());
    }

    /**
     * verifică scenariul HTTP: DELETE /api/animals/{id} - rol USER nu poate șterge animal
     */
    @Test
    @DisplayName("DELETE /api/animals/{id} - rol USER nu poate sterge animal")
    @WithMockUser(roles = "USER")
    void deleteAnimal_UserRole_ReturnsForbidden() throws Exception {
        mockMvc.perform(delete("/api/animals/1")
                        .with(csrf()))
                .andExpect(status().isForbidden());
    }


    /**
     * verifică scenariul HTTP: PATCH /api/animals/{id}/status - schimbă statusul
     */
    @Test
    @DisplayName("PATCH /api/animals/{id}/status - schimba statusul")
    @WithMockUser(roles = "ADMIN")
    void updateAnimalStatus_Returns200() throws Exception {
        rex.setStatus("Adopted");
        when(animalService.updateAnimalStatus(eq(1L), anyString())).thenReturn(rex);

        mockMvc.perform(patch("/api/animals/1/status")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("\"Adopted\""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("Adopted"));
    }

    /**
     * verifică scenariul HTTP: PATCH /api/animals/{id}/status - rol USER nu poate schimbă statusul
     */
    @Test
    @DisplayName("PATCH /api/animals/{id}/status - rol USER nu poate schimba statusul")
    @WithMockUser(roles = "USER")
    void updateAnimalStatus_UserRole_ReturnsForbidden() throws Exception {
        mockMvc.perform(patch("/api/animals/1/status")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("\"Adopted\""))
                .andExpect(status().isForbidden());
    }


    /**
     * verifică scenariul HTTP: POST /api/animals/upload-image - imagine validă întoarce URL
     */
    @Test
    @DisplayName("POST /api/animals/upload-image - imagine valida returneaza URL")
    @WithMockUser(roles = "ADMIN")
    void uploadAnimalImage_ValidImage_ReturnsImageUrl() throws Exception {
        String originalUserDir = System.getProperty("user.dir");
        Path uploadWorkDir = Files.createDirectories(Path.of("target", "animal-upload-test-workdir"))
                .toAbsolutePath()
                .normalize();
        System.setProperty("user.dir", uploadWorkDir.toString());

        try {
            MockMultipartFile file = new MockMultipartFile(
                    "file",
                    "rex.png",
                    "image/png",
                    new byte[]{1, 2, 3}
            );

            mockMvc.perform(multipart("/api/animals/upload-image")
                            .file(file)
                            .with(csrf()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.imageUrl").exists())
                    .andExpect(jsonPath("$.message").value("Image uploaded successfully"));
        } finally {
            System.setProperty("user.dir", originalUserDir);
        }
    }

    /**
     * verifică scenariul HTTP: POST /api/animals/upload-image - fișier gol întoarce 400
     */
    @Test
    @DisplayName("POST /api/animals/upload-image - fisier gol returneaza 400")
    @WithMockUser(roles = "ADMIN")
    void uploadAnimalImage_EmptyFile_Returns400() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "empty.png", "image/png", new byte[]{});

        mockMvc.perform(multipart("/api/animals/upload-image")
                        .file(file)
                        .with(csrf()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("File is required"));
    }

    /**
     * verifică scenariul HTTP: POST /api/animals/upload-image - tip invalid întoarce 400
     */
    @Test
    @DisplayName("POST /api/animals/upload-image - tip invalid returneaza 400")
    @WithMockUser(roles = "ADMIN")
    void uploadAnimalImage_InvalidContentType_Returns400() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "notes.txt", "text/plain", "hello".getBytes());

        mockMvc.perform(multipart("/api/animals/upload-image")
                        .file(file)
                        .with(csrf()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Only image files are allowed"));
    }

    /**
     * verifică scenariul HTTP: POST /api/animals/upload-image - fișier prea mare întoarce 400
     */
    @Test
    @DisplayName("POST /api/animals/upload-image - fisier prea mare returneaza 400")
    @WithMockUser(roles = "ADMIN")
    void uploadAnimalImage_TooLarge_Returns400() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "big.png",
                "image/png",
                new byte[(5 * 1024 * 1024) + 1]
        );

        mockMvc.perform(multipart("/api/animals/upload-image")
                        .file(file)
                        .with(csrf()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("File size must be less than 5MB"));
    }
}
