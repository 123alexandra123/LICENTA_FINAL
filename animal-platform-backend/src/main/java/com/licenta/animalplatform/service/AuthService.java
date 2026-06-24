package com.licenta.animalplatform.service;

import com.licenta.animalplatform.model.User;
import com.licenta.animalplatform.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Optional;

/**
 * se ocupă de autentificarea utilizatorilor și emiterea tokenurilor de acces
 */
@Service
public class AuthService {

    @Autowired
    private UserRepository userRepository;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    /**
     * validează datele primite și creează un cont nou
     */
    public String register(User user) {
        if (userRepository.existsByEmail(user.getEmail())) {
            return "Email already in use.";
        }
        if (userRepository.existsByUsername(user.getUsername())) {
            return "Username already taken.";
        }

        user.setPassword(passwordEncoder.encode(user.getPassword()));
        userRepository.save(user);
        return "User registered successfully!";
    }

    /**
     * verifică datele de autentificare și întoarce tokenul necesar cererilor ulterioare
     */
    public Optional<User> login(String email, String password) {
        Optional<User> existingUser = userRepository.findByEmail(email);
        if (existingUser.isPresent()) {
            if (passwordEncoder.matches(password, existingUser.get().getPassword())) {
                return existingUser;
            }
        }
        return Optional.empty();
    }
}
