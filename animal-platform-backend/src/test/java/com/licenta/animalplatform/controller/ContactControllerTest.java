package com.licenta.animalplatform.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.licenta.animalplatform.config.SecurityConfig;
import com.licenta.animalplatform.security.CustomUserDetailsService;
import com.licenta.animalplatform.service.ContactDeliveryException;
import com.licenta.animalplatform.service.ContactService;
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

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * testeaza raspunsurile endpoint-ului de contact la livrarea reusita sau esuata a mesajului
 */
@WebMvcTest(ContactController.class)
@Import({SecurityConfig.class, TestSecurityBeans.class})
@DisplayName("ContactController Integration Tests (MockMvc)")
class ContactControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private ContactService contactService;

    @MockBean
    private JwtUtil jwtUtil;

    @MockBean
    private CustomUserDetailsService customUserDetailsService;

    /**
     * verifica scenariul HTTP: POST /api/contact - succes intoarce 200
     */
    @Test
    @DisplayName("POST /api/contact - succes returneaza 200")
    @WithMockUser
    void sendContactMessage_Success_Returns200() throws Exception {
        doNothing().when(contactService).sendContactMessage(any());

        mockMvc.perform(post("/api/contact")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRequestBody()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Contact message sent successfully"));
    }

    /**
     * verifica scenariul HTTP: POST /api/contact - daca mailul principal esueaza intoarce 503 cu mesaj clar
     */
    @Test
    @DisplayName("POST /api/contact - daca mailul principal pica returneaza 503 cu mesaj clar")
    @WithMockUser
    void sendContactMessage_MailFailure_Returns503() throws Exception {
        doThrow(new ContactDeliveryException("Failed to deliver contact message", new RuntimeException("smtp down")))
                .when(contactService)
                .sendContactMessage(any());

        mockMvc.perform(post("/api/contact")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRequestBody()))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.error")
                        .value("We couldn't send your message by email right now. Please try again later."));
    }

    /**
     * construieste corpul valid folosit de scenariile endpoint-ului de contact
     *
     * @return corpul JSON trimis catre endpoint-ul de contact in testele de succes si eroare
     */
    private String validRequestBody() throws Exception {
        return objectMapper.writeValueAsString(new ContactPayload(
                "Simona",
                "simona@example.com",
                "Need help",
                "I would like more information about adoption."
        ));
    }

    /**
     * pastreaza datele trimise formularului de contact in scenariile de test
     *
     * @param name numele completat in formularul de contact
     * @param email adresa de e-mail completata in formular
     * @param subject subiectul mesajului trimis prin formular
     * @param message continutul mesajului trimis prin formular
     */
    private record ContactPayload(String name, String email, String subject, String message) {
    }
}
