package com.licenta.animalplatform.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.licenta.animalplatform.config.SecurityConfig;
import com.licenta.animalplatform.dto.AiDiagnosisRequest;
import com.licenta.animalplatform.dto.AiDiagnosisResponse;
import com.licenta.animalplatform.model.MedicalRecord;
import com.licenta.animalplatform.security.CustomUserDetailsService;
import com.licenta.animalplatform.service.AiDiagnosisService;
import com.licenta.animalplatform.service.MedicalRecordService;
import com.licenta.animalplatform.util.JwtUtil;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * verifica regulile de acces pentru diagnosticul AI si fisele medicale
 */
@WebMvcTest({AiDiagnosisController.class, MedicalRecordController.class})
@Import({SecurityConfig.class, TestSecurityBeans.class})
@DisplayName("Security rules for AI and medical endpoints")
class SecurityRulesControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private AiDiagnosisService aiDiagnosisService;

    @MockBean
    private MedicalRecordService medicalRecordService;

    @MockBean
    private JwtUtil jwtUtil;

    @MockBean
    private CustomUserDetailsService customUserDetailsService;

    /**
     * verifica scenariul HTTP: POST /api/ai/diagnose - rol VET are acces
     */
    @Test
    @DisplayName("POST /api/ai/diagnose - rol VET are acces")
    @WithMockUser(roles = "VET")
    void diagnose_VetRole_Returns200() throws Exception {
        AiDiagnosisRequest request = new AiDiagnosisRequest();
        request.setSpecies("dog");
        request.setSymptoms("vomiting, lethargy");

        AiDiagnosisResponse response = new AiDiagnosisResponse();
        response.setPrimaryDiagnosis("Gastroenteritis");
        response.setUrgencyLevel("Medium");

        when(aiDiagnosisService.diagnose(any(AiDiagnosisRequest.class))).thenReturn(response);

        mockMvc.perform(post("/api/ai/diagnose")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.primaryDiagnosis").value("Gastroenteritis"));
    }

    /**
     * verifica scenariul HTTP: POST /api/ai/diagnose - rol USER nu are acces
     */
    @Test
    @DisplayName("POST /api/ai/diagnose - rol USER nu are acces")
    @WithMockUser(roles = "USER")
    void diagnose_UserRole_ReturnsForbidden() throws Exception {
        mockMvc.perform(post("/api/ai/diagnose")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"species\":\"dog\",\"symptoms\":\"vomiting\"}"))
                .andExpect(status().isForbidden());
    }

    /**
     * verifica scenariul HTTP: GET /api/medical-records - utilizator autentificat poate consulta
     */
    @Test
    @DisplayName("GET /api/medical-records - utilizator autentificat poate citi")
    @WithMockUser(roles = "USER")
    void getMedicalRecords_AuthenticatedUser_Returns200() throws Exception {
        MedicalRecord record = new MedicalRecord();
        record.setId(1L);
        record.setAnimalId(10L);
        record.setDiagnosis("Routine check");

        when(medicalRecordService.getAllMedicalRecords()).thenReturn(List.of(record));

        mockMvc.perform(get("/api/medical-records"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    /**
     * verifica scenariul HTTP: POST /api/medical-records - rol USER nu poate crea fisa medicala
     */
    @Test
    @DisplayName("POST /api/medical-records - rol USER nu poate crea fisa medicala")
    @WithMockUser(roles = "USER")
    void createMedicalRecord_UserRole_ReturnsForbidden() throws Exception {
        mockMvc.perform(post("/api/medical-records")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"animalId\":10,\"vetId\":5,\"diagnosis\":\"Routine check\"}"))
                .andExpect(status().isForbidden());
    }

    /**
     * verifica scenariul HTTP: POST /api/medical-records - rol VET poate crea fisa medicala
     */
    @Test
    @DisplayName("POST /api/medical-records - rol VET poate crea fisa medicala")
    @WithMockUser(roles = "VET")
    void createMedicalRecord_VetRole_Returns201() throws Exception {
        MedicalRecord record = new MedicalRecord();
        record.setId(1L);
        record.setAnimalId(10L);
        record.setVetId(5);
        record.setDiagnosis("Routine check");

        when(medicalRecordService.createMedicalRecord(any(MedicalRecord.class))).thenReturn(record);

        mockMvc.perform(post("/api/medical-records")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(record)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.diagnosis").value("Routine check"));
    }
}
