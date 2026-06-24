package com.licenta.animalplatform.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.licenta.animalplatform.config.SecurityConfig;
import com.licenta.animalplatform.model.Adoption;
import com.licenta.animalplatform.model.User;
import com.licenta.animalplatform.service.AuthenticatedUserService;
import com.licenta.animalplatform.service.AdoptionService;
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
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * testează prin MockMvc endpoint-urile pentru cererile de adopție și regulile lor de acces
 */
@WebMvcTest(AdoptionController.class)
@Import({SecurityConfig.class, TestSecurityBeans.class})
@DisplayName("AdoptionController Integration Tests (MockMvc)")
class AdoptionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private AdoptionService adoptionService;

    @MockBean
    private AuthenticatedUserService authenticatedUserService;

    @MockBean
    private JwtUtil jwtUtil;

    @MockBean
    private CustomUserDetailsService customUserDetailsService;

    private Adoption pending;
    private Adoption approved;
    private User currentUser;

    /**
     * pregătește obiectele simulate și datele curate folosite înaintea fiecărui test
     */
    @BeforeEach
    void setUp() {
        pending = new Adoption();
        pending.setId(1L);
        pending.setAnimalId(10L);
        pending.setUserId(100);
        pending.setStatus("PENDING");
        pending.setMessage("Vreau sa adopt acest animal.");
        pending.setRequestDate(LocalDateTime.now());

        approved = new Adoption();
        approved.setId(2L);
        approved.setAnimalId(11L);
        approved.setUserId(101);
        approved.setStatus("APPROVED");
        approved.setResponseMessage("Aprobat!");
        approved.setRequestDate(LocalDateTime.now().minusDays(3));
        approved.setResponseDate(LocalDateTime.now());

        currentUser = new User();
        currentUser.setId(100);
        currentUser.setUsername("adopter");
        currentUser.setEmail("adopter@example.com");
        currentUser.setRole("USER");

        when(authenticatedUserService.getCurrentUser()).thenReturn(currentUser);
        when(authenticatedUserService.isAdmin(any(User.class))).thenReturn(false);
    }


    /**
     * verifică scenariul HTTP: POST /api/adoptions - creează cerere adopție întoarce 201
     */
    @Test
    @DisplayName("POST /api/adoptions - creeaza cerere adoptie returneaza 201")
    @WithMockUser
    void createAdoptionRequest_Returns201() throws Exception {
        when(adoptionService.createAdoptionRequest(any(Adoption.class))).thenReturn(pending);

        mockMvc.perform(post("/api/adoptions")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(pending)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.animalId").value(10));
    }

    /**
     * verifică scenariul HTTP: POST /api/adoptions - utilizator neautentificat nu poate crea cerere
     */
    @Test
    @DisplayName("POST /api/adoptions - utilizator neautentificat nu poate crea cerere")
    void createAdoptionRequest_AnonymousUser_ReturnsForbidden() throws Exception {
        mockMvc.perform(post("/api/adoptions")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(pending)))
                .andExpect(status().isForbidden());
    }


    /**
     * verifică scenariul HTTP: GET /api/adoptions - întoarce toate cererile
     */
    @Test
    @DisplayName("GET /api/adoptions - returneaza toate cererile")
    @WithMockUser(roles = "ADMIN")
    void getAllAdoptions_Returns200() throws Exception {
        when(adoptionService.getAllAdoptions()).thenReturn(Arrays.asList(pending, approved));

        mockMvc.perform(get("/api/adoptions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }

    /**
     * verifică scenariul HTTP: GET /api/adoptions - utilizator neautentificat nu poate consulta cereri
     */
    @Test
    @DisplayName("GET /api/adoptions - utilizator neautentificat nu poate citi cereri")
    void getAllAdoptions_AnonymousUser_ReturnsForbidden() throws Exception {
        mockMvc.perform(get("/api/adoptions"))
                .andExpect(status().isForbidden());
    }


    /**
     * verifică scenariul HTTP: GET /api/adoptions/{id} - cerere găsită întoarce 200
     */
    @Test
    @DisplayName("GET /api/adoptions/{id} - cerere gasita returneaza 200")
    @WithMockUser
    void getAdoptionById_Found_Returns200() throws Exception {
        when(adoptionService.getAdoptionById(1L)).thenReturn(Optional.of(pending));

        mockMvc.perform(get("/api/adoptions/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.status").value("PENDING"));
    }

    /**
     * verifică scenariul HTTP: GET /api/adoptions/{id} - ID inexistent întoarce 404
     */
    @Test
    @DisplayName("GET /api/adoptions/{id} - ID inexistent returneaza 404")
    @WithMockUser
    void getAdoptionById_NotFound_Returns404() throws Exception {
        when(adoptionService.getAdoptionById(999L)).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/adoptions/999"))
                .andExpect(status().isNotFound());
    }


    /**
     * verifică scenariul HTTP: GET /api/adoptions/user/{userId} - întoarce cererile utilizatorului
     */
    @Test
    @DisplayName("GET /api/adoptions/user/{userId} - returneaza cererile utilizatorului")
    @WithMockUser
    void getAdoptionsByUser_Returns200() throws Exception {
        when(adoptionService.getAdoptionsByUser(100)).thenReturn(List.of(pending));

        mockMvc.perform(get("/api/adoptions/user/100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].userId").value(100));
    }


    /**
     * verifică scenariul HTTP: GET /api/adoptions/animal/{animalId} - întoarce cererile pentru un animal
     */
    @Test
    @DisplayName("GET /api/adoptions/animal/{animalId} - returneaza cererile pentru un animal")
    @WithMockUser(roles = "ADMIN")
    void getAdoptionsByAnimal_Returns200() throws Exception {
        when(adoptionService.getAdoptionsByAnimal(10L)).thenReturn(List.of(pending));

        mockMvc.perform(get("/api/adoptions/animal/10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].animalId").value(10));
    }


    /**
     * verifică scenariul HTTP: GET /api/adoptions/status/{status} - filtrează după status
     */
    @Test
    @DisplayName("GET /api/adoptions/status/{status} - filtreaza dupa status")
    @WithMockUser(roles = "ADMIN")
    void getAdoptionsByStatus_Returns200() throws Exception {
        when(adoptionService.getAdoptionsByStatus("PENDING")).thenReturn(List.of(pending));

        mockMvc.perform(get("/api/adoptions/status/PENDING"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("PENDING"));
    }


    /**
     * verifică scenariul HTTP: PATCH /api/adoptions/{id}/approve - aprobă cererea
     */
    @Test
    @DisplayName("PATCH /api/adoptions/{id}/approve - aproba cererea")
    @WithMockUser(roles = "ADMIN")
    void approveAdoption_Returns200() throws Exception {
        approved.setStatus("APPROVED");
        when(adoptionService.updateAdoptionStatus(eq(1L), eq("APPROVED"), anyString())).thenReturn(approved);

        mockMvc.perform(patch("/api/adoptions/1")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"APPROVED\",\"responseMessage\":\"Aprobat cu succes!\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));
    }

    /**
     * verifică scenariul HTTP: PATCH /api/adoptions/{id} - rol USER nu poate modifica statusul
     */
    @Test
    @DisplayName("PATCH /api/adoptions/{id} - rol USER nu poate modifica statusul")
    @WithMockUser(roles = "USER")
    void updateAdoptionStatus_UserRole_ReturnsForbidden() throws Exception {
        mockMvc.perform(patch("/api/adoptions/1")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"APPROVED\",\"responseMessage\":\"Aprobat.\"}"))
                .andExpect(status().isForbidden());
    }


    /**
     * verifică scenariul HTTP: PATCH /api/adoptions/{id}/reject - respinge cererea
     */
    @Test
    @DisplayName("PATCH /api/adoptions/{id}/reject - respinge cererea")
    @WithMockUser(roles = "ADMIN")
    void rejectAdoption_Returns200() throws Exception {
        pending.setStatus("REJECTED");
        when(adoptionService.updateAdoptionStatus(eq(1L), eq("REJECTED"), anyString())).thenReturn(pending);

        mockMvc.perform(patch("/api/adoptions/1")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"REJECTED\",\"responseMessage\":\"Nu indepliniti criteriile.\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"));
    }


    /**
     * verifică scenariul HTTP: DELETE /api/adoptions/{id} - șterge cererea întoarce 204
     */
    @Test
    @DisplayName("DELETE /api/adoptions/{id} - sterge cererea returneaza 204")
    @WithMockUser(roles = "ADMIN")
    void deleteAdoption_Returns204() throws Exception {
        when(adoptionService.getAdoptionById(1L)).thenReturn(Optional.of(pending));

        mockMvc.perform(delete("/api/adoptions/1")
                        .with(csrf()))
                .andExpect(status().isNoContent());
    }

    /**
     * verifică scenariul HTTP: DELETE /api/adoptions/{id} - rol USER nu poate șterge cererea
     */
    @Test
    @DisplayName("DELETE /api/adoptions/{id} - rol USER nu poate sterge cererea")
    @WithMockUser(roles = "USER")
    void deleteAdoption_UserRole_ReturnsForbidden() throws Exception {
        mockMvc.perform(delete("/api/adoptions/1")
                        .with(csrf()))
                .andExpect(status().isForbidden());
    }
}
