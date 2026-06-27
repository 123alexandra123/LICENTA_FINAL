package com.licenta.animalplatform.service;

import com.licenta.animalplatform.model.User;
import com.licenta.animalplatform.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/**
 * verifica inregistrarea si autentificarea fara a porni intregul context Spring
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("AuthService Unit Tests")
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private AuthService authService;

    private User testUser;

    /**
     * pregateste obiectele simulate si datele curate folosite inaintea fiecarui test
     */
    @BeforeEach
    void setUp() {
        testUser = new User();
        testUser.setUsername("testuser");
        testUser.setEmail("test@example.com");
        testUser.setPassword("plainPassword123");
    }


    /**
     * verifica metoda {@code register} atunci cand utilizatorul este nou si inregistrarea reuseste
     */
    @Test
    @DisplayName("Register - succes utilizator nou")
    void register_NewUser_ReturnsSuccessMessage() {
        when(userRepository.existsByEmail(anyString())).thenReturn(false);
        when(userRepository.existsByUsername(anyString())).thenReturn(false);
        when(userRepository.save(any(User.class))).thenReturn(testUser);

        String result = authService.register(testUser);

        assertThat(result).isEqualTo("User registered successfully!");
        verify(userRepository, times(1)).save(any(User.class));
    }

    /**
     * verifica metoda {@code register} atunci cand adresa este deja folosita si este intors mesajul potrivit
     */
    @Test
    @DisplayName("Register - email deja folosit")
    void register_DuplicateEmail_ReturnsEmailInUseMessage() {
        when(userRepository.existsByEmail(testUser.getEmail())).thenReturn(true);

        String result = authService.register(testUser);

        assertThat(result).isEqualTo("Email already in use.");
        verify(userRepository, never()).save(any(User.class));
    }

    /**
     * verifica metoda {@code register} atunci cand numele este deja folosit si este intors mesajul potrivit
     */
    @Test
    @DisplayName("Register - username deja luat")
    void register_DuplicateUsername_ReturnsUsernameTakenMessage() {
        when(userRepository.existsByEmail(anyString())).thenReturn(false);
        when(userRepository.existsByUsername(testUser.getUsername())).thenReturn(true);

        String result = authService.register(testUser);

        assertThat(result).isEqualTo("Username already taken.");
        verify(userRepository, never()).save(any(User.class));
    }

    /**
     * verifica metoda {@code register} atunci cand contul este salvat numai dupa criptarea parolei
     */
    @Test
    @DisplayName("Register - parola este encriptata inainte de salvare")
    void register_SavedUser_PasswordIsHashed() {
        String plainPassword = "plainPassword123";
        testUser.setPassword(plainPassword);

        when(userRepository.existsByEmail(anyString())).thenReturn(false);
        when(userRepository.existsByUsername(anyString())).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        authService.register(testUser);

        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
        assertThat(testUser.getPassword()).isNotEqualTo(plainPassword);
        assertThat(encoder.matches(plainPassword, testUser.getPassword())).isTrue();
    }

    /**
     * verifica metoda {@code register} atunci cand adresa de e-mail este verificata inaintea numelui de utilizator
     */
    @Test
    @DisplayName("Register - email verificat inaintea username-ului")
    void register_EmailCheckedBeforeUsername() {
        when(userRepository.existsByEmail(anyString())).thenReturn(true);

        authService.register(testUser);

        verify(userRepository, times(1)).existsByEmail(testUser.getEmail());
        verify(userRepository, never()).existsByUsername(anyString());
    }


    /**
     * verifica metoda {@code login} atunci cand datele de autentificare sunt corecte si utilizatorul este intors
     */
    @Test
    @DisplayName("Login - credentiale corecte returneaza utilizatorul")
    void login_ValidCredentials_ReturnsUser() {
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
        String hashedPassword = encoder.encode("correctPassword");
        testUser.setPassword(hashedPassword);

        when(userRepository.findByEmail(testUser.getEmail())).thenReturn(Optional.of(testUser));

        Optional<User> result = authService.login(testUser.getEmail(), "correctPassword");

        assertThat(result).isPresent();
        assertThat(result.get().getEmail()).isEqualTo(testUser.getEmail());
    }

    /**
     * verifica metoda {@code login} atunci cand parola este gresita
     */
    @Test
    @DisplayName("Login - parola gresita returneaza empty")
    void login_WrongPassword_ReturnsEmpty() {
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
        testUser.setPassword(encoder.encode("correctPassword"));

        when(userRepository.findByEmail(testUser.getEmail())).thenReturn(Optional.of(testUser));

        Optional<User> result = authService.login(testUser.getEmail(), "wrongPassword");

        assertThat(result).isEmpty();
    }

    /**
     * verifica metoda {@code login} atunci cand adresa de e-mail nu este gasita
     */
    @Test
    @DisplayName("Login - email inexistent returneaza empty")
    void login_EmailNotFound_ReturnsEmpty() {
        when(userRepository.findByEmail("nonexistent@example.com")).thenReturn(Optional.empty());

        Optional<User> result = authService.login("nonexistent@example.com", "anyPassword");

        assertThat(result).isEmpty();
    }

    /**
     * verifica metoda {@code login} atunci cand autentificarea nu modifica baza de date
     */
    @Test
    @DisplayName("Login - nu se salveaza nimic in baza de date")
    void login_NoDatabaseSave() {
        when(userRepository.findByEmail(anyString())).thenReturn(Optional.empty());

        authService.login("test@example.com", "password");

        verify(userRepository, never()).save(any(User.class));
    }

    /**
     * verifica metoda {@code login} atunci cand compararea parolei BCrypt functioneaza
     */
    @Test
    @DisplayName("Login - BCrypt matching functioneaza corect")
    void login_BCryptMatchingWorks() {
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
        String rawPassword = "mySecretPassword";
        testUser.setPassword(encoder.encode(rawPassword));

        when(userRepository.findByEmail(testUser.getEmail())).thenReturn(Optional.of(testUser));

        Optional<User> result = authService.login(testUser.getEmail(), rawPassword);

        assertThat(result).isPresent();
        assertThat(encoder.matches(rawPassword, result.get().getPassword())).isTrue();
    }
}
