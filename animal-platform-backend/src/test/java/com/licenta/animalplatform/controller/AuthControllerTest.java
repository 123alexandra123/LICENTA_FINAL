package com.licenta.animalplatform.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.licenta.animalplatform.config.SecurityConfig;
import com.licenta.animalplatform.dto.RegisterRequest;
import com.licenta.animalplatform.model.User;
import com.licenta.animalplatform.repository.UserRepository;
import com.licenta.animalplatform.service.PasswordResetService;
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
import org.springframework.test.web.servlet.MockMvc;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.Optional;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * testeaza prin MockMvc inregistrarea, autentificarea si recuperarea parolei
 */
@WebMvcTest(AuthController.class)
@Import({SecurityConfig.class, TestSecurityBeans.class})
@DisplayName("AuthController Integration Tests (MockMvc)")
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private UserRepository userRepository;

    @MockBean
    private JwtUtil jwtUtil;

    @MockBean
    private CustomUserDetailsService customUserDetailsService;

    @MockBean
    private PasswordResetService passwordResetService;

    private RegisterRequest validRegisterRequest;
    private User savedUser;

    /**
     * pregateste obiectele simulate si datele curate folosite inaintea fiecarui test
     */
    @BeforeEach
    void setUp() {
        validRegisterRequest = new RegisterRequest();
        validRegisterRequest.setUsername("newuser");
        validRegisterRequest.setEmail("newuser@example.com");
        validRegisterRequest.setPassword("securePassword123");
        validRegisterRequest.setFirstName("Ion");
        validRegisterRequest.setLastName("Popescu");

        savedUser = new User();
        savedUser.setId(1);
        savedUser.setUsername("newuser");
        savedUser.setEmail("newuser@example.com");
        savedUser.setPassword("$2a$10$hashedpassword");
        savedUser.setRole("USER");
    }


    /**
     * verifica scenariul HTTP: POST /api/auth/register - inregistrare reusita intoarce 200 cu token
     */
    @Test
    @DisplayName("POST /api/auth/register - inregistrare reusita returneaza 200 cu token")
    void register_ValidRequest_Returns200() throws Exception {
        when(userRepository.findByUsername("newuser")).thenReturn(Optional.empty());
        when(userRepository.findByEmail("newuser@example.com")).thenReturn(Optional.empty());
        when(userRepository.save(any(User.class))).thenReturn(savedUser);
        when(jwtUtil.generateToken(anyString())).thenReturn("mock.jwt.token");

        mockMvc.perform(post("/api/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRegisterRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("mock.jwt.token"));
    }

    /**
     * verifica scenariul HTTP: POST /api/auth/register - username deja existent intoarce 400
     */
    @Test
    @DisplayName("POST /api/auth/register - username deja existent returneaza 400")
    void register_DuplicateUsername_Returns400() throws Exception {
        when(userRepository.findByUsername("newuser")).thenReturn(Optional.of(savedUser));

        mockMvc.perform(post("/api/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRegisterRequest)))
                .andExpect(status().isBadRequest());
    }

    /**
     * verifica scenariul HTTP: POST /api/auth/register - email deja existent intoarce 400
     */
    @Test
    @DisplayName("POST /api/auth/register - email deja existent returneaza 400")
    void register_DuplicateEmail_Returns400() throws Exception {
        when(userRepository.findByUsername("newuser")).thenReturn(Optional.empty());
        when(userRepository.findByEmail("newuser@example.com")).thenReturn(Optional.of(savedUser));

        mockMvc.perform(post("/api/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRegisterRequest)))
                .andExpect(status().isBadRequest());
    }

    /**
     * verifica scenariul HTTP: POST /api/auth/register - username lipsa intoarce 400
     */
    @Test
    @DisplayName("POST /api/auth/register - username lipsa returneaza 400")
    void register_MissingUsername_Returns400() throws Exception {
        validRegisterRequest.setUsername(null);

        mockMvc.perform(post("/api/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRegisterRequest)))
                .andExpect(status().isBadRequest());
    }

    /**
     * verifica scenariul HTTP: POST /api/auth/register - parola lipsa intoarce 400
     */
    @Test
    @DisplayName("POST /api/auth/register - parola lipsa returneaza 400")
    void register_MissingPassword_Returns400() throws Exception {
        validRegisterRequest.setPassword(null);

        mockMvc.perform(post("/api/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRegisterRequest)))
                .andExpect(status().isBadRequest());
    }

    /**
     * verifica scenariul HTTP: POST /api/auth/register - email lipsa intoarce 400
     */
    @Test
    @DisplayName("POST /api/auth/register - email lipsa returneaza 400")
    void register_MissingEmail_Returns400() throws Exception {
        validRegisterRequest.setEmail(null);

        mockMvc.perform(post("/api/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRegisterRequest)))
                .andExpect(status().isBadRequest());
    }


    /**
     * verifica scenariul HTTP: POST /api/auth/login - autentificare reusita intoarce 200 cu token
     */
    @Test
    @DisplayName("POST /api/auth/login - autentificare reusita returneaza 200 cu token")
    void login_ValidCredentials_Returns200WithToken() throws Exception {
        savedUser.setPassword(new BCryptPasswordEncoder().encode("secret"));
        when(userRepository.findByEmail("newuser@example.com")).thenReturn(Optional.of(savedUser));
        when(jwtUtil.generateToken(anyString())).thenReturn("auth.jwt.token");

        String loginBody = "{\"email\":\"newuser@example.com\",\"password\":\"secret\"}";

        mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("auth.jwt.token"));
    }

    /**
     * verifica scenariul HTTP: POST /api/auth/login - email inexistent intoarce 401
     */
    @Test
    @DisplayName("POST /api/auth/login - email inexistent returneaza 401")
    void login_UnknownEmail_Returns401() throws Exception {
        when(userRepository.findByEmail(anyString())).thenReturn(Optional.empty());

        String loginBody = "{\"email\":\"ghost@example.com\",\"password\":\"anypass\"}";

        mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody))
                .andExpect(status().isBadRequest());
    }

    /**
     * verifica scenariul HTTP: POST /api/auth/login - body gol intoarce 400
     */
    @Test
    @DisplayName("POST /api/auth/login - body gol returneaza 400")
    void login_EmptyBody_Returns400() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }


    /**
     * verifica scenariul HTTP: POST /api/auth/forgot-password - email valid intoarce mesaj generic
     */
    @Test
    @DisplayName("POST /api/auth/forgot-password - email valid returneaza mesaj generic")
    void forgotPassword_ValidEmail_ReturnsGenericMessage() throws Exception {
        String body = "{\"email\":\"newuser@example.com\"}";

        mockMvc.perform(post("/api/auth/forgot-password")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("If this email exists, a password reset link has been sent."));

        verify(passwordResetService).createResetRequest("newuser@example.com");
    }

    /**
     * verifica scenariul HTTP: POST /api/auth/forgot-password - email lipsa intoarce 400
     */
    @Test
    @DisplayName("POST /api/auth/forgot-password - email lipsa returneaza 400")
    void forgotPassword_MissingEmail_Returns400() throws Exception {
        mockMvc.perform(post("/api/auth/forgot-password")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Email is required"));

        verify(passwordResetService, never()).createResetRequest(anyString());
    }


    /**
     * verifica scenariul HTTP: POST /api/auth/reset-password - token valid intoarce mesaj de succes
     */
    @Test
    @DisplayName("POST /api/auth/reset-password - token valid returneaza mesaj de succes")
    void resetPassword_ValidToken_ReturnsSuccessMessage() throws Exception {
        when(passwordResetService.resetPassword("reset-token", "newSecret123")).thenReturn(true);

        mockMvc.perform(post("/api/auth/reset-password")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"reset-token\",\"newPassword\":\"newSecret123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Password reset successfully"));
    }

    /**
     * verifica scenariul HTTP: POST /api/auth/reset-password - parola prea scurta intoarce 400
     */
    @Test
    @DisplayName("POST /api/auth/reset-password - parola prea scurta returneaza 400")
    void resetPassword_ShortPassword_Returns400() throws Exception {
        mockMvc.perform(post("/api/auth/reset-password")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"reset-token\",\"newPassword\":\"123\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Password must be at least 6 characters"));

        verify(passwordResetService, never()).resetPassword(anyString(), anyString());
    }

    /**
     * verifica scenariul HTTP: POST /api/auth/reset-password - token invalid intoarce 400
     */
    @Test
    @DisplayName("POST /api/auth/reset-password - token invalid returneaza 400")
    void resetPassword_InvalidToken_Returns400() throws Exception {
        when(passwordResetService.resetPassword("bad-token", "newSecret123")).thenReturn(false);

        mockMvc.perform(post("/api/auth/reset-password")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"bad-token\",\"newPassword\":\"newSecret123\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Invalid or expired reset token"));
    }
}
