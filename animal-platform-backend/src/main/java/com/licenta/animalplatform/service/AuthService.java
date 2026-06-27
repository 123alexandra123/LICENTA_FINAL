package com.licenta.animalplatform.service;

import com.licenta.animalplatform.model.User;
import com.licenta.animalplatform.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Optional;

/**
 * se ocupa de autentificarea utilizatorilor si emiterea tokenurilor de acces
 */
@Service
public class AuthService {

    @Autowired
    private UserRepository userRepository;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    /**
     * valideaza datele primite si creeaza un cont nou daca e-mailul si username-ul nu sunt deja folosite
     *
     * @param user datele utilizatorului care trebuie inregistrat
     * @return mesajul care arata daca inregistrarea a reusit sau de ce a fost refuzata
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
     * verifica e-mailul si parola introduse la autentificare
     *
     * @param email adresa de e-mail introdusa de utilizator
     * @param password parola introdusa in formularul de login
     * @return utilizatorul gasit daca datele sunt corecte, altfel Optional gol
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
