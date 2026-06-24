package com.licenta.animalplatform.service;

import com.licenta.animalplatform.model.User;
import com.licenta.animalplatform.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

/**
 * generează cererile de resetare, trimite linkul prin e-mail și schimbă parola după validarea tokenului
 */
@Service
public class PasswordResetService {

    private final UserRepository userRepository;
    private final JavaMailSender mailSender;
    private final PasswordEncoder passwordEncoder;
    private final String fromEmail;
    private final String frontendResetUrl;

    /**
     * construiește o instanță de PasswordResetService și inițializează datele de care aceasta are nevoie
     */
    public PasswordResetService(
            UserRepository userRepository,
            JavaMailSender mailSender,
            PasswordEncoder passwordEncoder,
            @Value("${spring.mail.username}") String fromEmail,
            @Value("${app.password-reset.frontend-url:http://localhost:4200/reset-password}") String frontendResetUrl
    ) {
        this.userRepository = userRepository;
        this.mailSender = mailSender;
        this.passwordEncoder = passwordEncoder;
        this.fromEmail = fromEmail;
        this.frontendResetUrl = frontendResetUrl;
    }

    /**
     * creează tokenul temporar și pregătește trimiterea instrucțiunilor de resetare
     */
    public void createResetRequest(String email) {
        Optional<User> userOpt = userRepository.findByEmail(email);
        if (userOpt.isEmpty()) {
            return;
        }

        User user = userOpt.get();
        String token = UUID.randomUUID().toString();
        user.setResetPasswordToken(token);
        user.setResetPasswordTokenExpiry(LocalDateTime.now().plusMinutes(30));
        userRepository.save(user);

        sendResetEmail(user.getEmail(), token, user.getFirstName());
    }

    /**
     * validează tokenul de recuperare și salvează parola nouă
     */
    public boolean resetPassword(String token, String newPassword) {
        Optional<User> userOpt = userRepository.findByResetPasswordToken(token);
        if (userOpt.isEmpty()) {
            return false;
        }

        User user = userOpt.get();
        LocalDateTime tokenExpiry = user.getResetPasswordTokenExpiry();
        if (tokenExpiry == null || tokenExpiry.isBefore(LocalDateTime.now())) {
            return false;
        }

        user.setPassword(passwordEncoder.encode(newPassword));
        user.setResetPasswordToken(null);
        user.setResetPasswordTokenExpiry(null);
        userRepository.save(user);
        return true;
    }

    /**
     * trimite utilizatorului linkul personalizat pentru alegerea unei parole noi
     */
    private void sendResetEmail(String email, String token, String firstName) {
        String resetLink = frontendResetUrl + "?token=" + token;
        String displayName = (firstName == null || firstName.isBlank()) ? "there" : firstName;

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromEmail);
        message.setTo(email);
        message.setSubject("[AnimalCare] Reset your password");
        message.setText(
                "Hello " + displayName + ",\n\n"
                        + "We received a request to reset your password.\n"
                        + "Use this link to set a new password (valid for 30 minutes):\n\n"
                        + resetLink + "\n\n"
                        + "If you did not request this, you can safely ignore this email.\n\n"
                        + "AnimalCare Team"
        );

        mailSender.send(message);
    }
}
