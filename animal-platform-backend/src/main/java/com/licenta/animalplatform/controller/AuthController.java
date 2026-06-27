package com.licenta.animalplatform.controller;

import com.licenta.animalplatform.dto.ForgotPasswordRequest;
import com.licenta.animalplatform.dto.LoginRequest;
import com.licenta.animalplatform.dto.LoginResponse;
import com.licenta.animalplatform.dto.RegisterRequest;
import com.licenta.animalplatform.dto.ResetPasswordRequest;
import com.licenta.animalplatform.model.User;
import com.licenta.animalplatform.repository.UserRepository;
import com.licenta.animalplatform.service.PasswordResetService;
import com.licenta.animalplatform.util.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * gestioneaza inregistrarea, autentificarea si recuperarea accesului la cont
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private PasswordResetService passwordResetService;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    /**
     * valideaza datele primite din formular si creeaza un cont nou de utilizator
     *
     * @param request datele completate la inregistrare, precum nume, e-mail, parola si informatii de profil
     * @return raspuns cu tokenul jwt si utilizatorul creat, sau mesaj de eroare daca datele nu sunt valide
     */
    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody RegisterRequest request) {
        if (request.getUsername() == null || request.getUsername().isBlank()
                || request.getEmail() == null || request.getEmail().isBlank()
                || request.getPassword() == null || request.getPassword().isBlank()) {
            return ResponseEntity.badRequest().body("Username, email and password are required");
        }

        String username = request.getUsername().trim();
        String email = request.getEmail().trim();

        if (userRepository.findByUsername(username).isPresent()) {
            return ResponseEntity.badRequest().body("Username already exists");
        }

        if (userRepository.findByEmail(email).isPresent()) {
            return ResponseEntity.badRequest().body("Email already exists");
        }

        User user = new User();
        user.setUsername(username);
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(request.getPassword()));

        user.setRole("USER");
        user.setCreatedAt(LocalDateTime.now());
        user.setFirstName(request.getFirstName());
        user.setLastName(request.getLastName());
        user.setPhone(request.getPhone());
        user.setAddress(request.getAddress());
        user.setCity(request.getCity());
        user.setCountry(request.getCountry());
        user.setAvatar("/Dog-Face-icon.png");

        userRepository.save(user);

        String token = jwtUtil.generateToken(user.getEmail());
        user.setPassword(null);

        return ResponseEntity.ok(new LoginResponse(token, user));
    }

    /**
     * verifica datele de autentificare si intoarce tokenul necesar cererilor ulterioare
     *
     * @param request e-mailul si parola introduse in formularul de login
     * @return raspuns cu tokenul jwt si datele utilizatorului, sau mesaj de eroare daca autentificarea esueaza
     */
    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest request) {
        User user = userRepository.findByEmail(request.getEmail()).orElse(null);

        if (user == null) {
            return ResponseEntity.badRequest().body("Invalid email or password");
        }

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            return ResponseEntity.badRequest().body("Invalid email or password");
        }

        String token = jwtUtil.generateToken(user.getEmail());
        user.setPassword(null);

        return ResponseEntity.ok(new LoginResponse(token, user));
    }

    /**
     * confirma ca serviciul de autentificare este disponibil
     *
     * @return mesaj simplu care arata ca backend-ul raspunde
     */
    @GetMapping("/health")
    public ResponseEntity<String> healthCheck() {
        return ResponseEntity.ok("Backend is running!");
    }

    /**
     * initiaza recuperarea parolei pentru adresa de e-mail primita
     *
     * @param request adresa de e-mail pentru care se cere trimiterea linkului de resetare
     * @return mesaj generic de confirmare, fara a dezvalui daca adresa exista in sistem
     */
    @PostMapping("/forgot-password")
    public ResponseEntity<?> forgotPassword(@RequestBody ForgotPasswordRequest request) {
        if (request.getEmail() == null || request.getEmail().isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Email is required"));
        }

        passwordResetService.createResetRequest(request.getEmail().trim());

        return ResponseEntity.ok(Map.of(
                "message",
                "If this email exists, a password reset link has been sent."
        ));
    }

    /**
     * valideaza tokenul de recuperare si salveaza parola noua
     *
     * @param request tokenul de resetare si parola noua aleasa de utilizator
     * @return mesaj de confirmare daca parola a fost schimbata, sau mesaj de eroare daca tokenul nu este valid
     */
    @PostMapping("/reset-password")
    public ResponseEntity<?> resetPassword(@RequestBody ResetPasswordRequest request) {
        if (request.getToken() == null || request.getToken().isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Token is required"));
        }

        if (request.getNewPassword() == null || request.getNewPassword().isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "New password is required"));
        }

        if (request.getNewPassword().length() < 6) {
            return ResponseEntity.badRequest().body(Map.of("error", "Password must be at least 6 characters"));
        }

        boolean reset = passwordResetService.resetPassword(
                request.getToken().trim(),
                request.getNewPassword()
        );

        if (!reset) {
            return ResponseEntity.badRequest().body(Map.of("error", "Invalid or expired reset token"));
        }

        return ResponseEntity.ok(Map.of("message", "Password reset successfully"));
    }
}
