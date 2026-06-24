package com.licenta.animalplatform.service;

import com.licenta.animalplatform.model.User;
import com.licenta.animalplatform.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * conține operațiile de administrare a conturilor și conversia lor în forme sigure pentru răspunsurile API
 */
@Service
public class UserService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    /**
     * întoarce conturile vizibile utilizatorului autentificat
     */
    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    /**
     * caută un utilizator după identificator, respectând regulile de acces
     */
    public Optional<User> getUserById(Integer id) {
        return userRepository.findById(id);
    }

    /**
     * caută și întoarce contul cu numele de utilizator indicat
     */
    public Optional<User> getUserByUsername(String username) {
        return userRepository.findByUsername(username);
    }

    /**
     * caută și întoarce contul asociat adresei de e-mail indicate
     */
    public Optional<User> getUserByEmail(String email) {
        return userRepository.findByEmail(email);
    }

    /**
     * întoarce utilizatorii care au rolul indicat
     */
    public List<User> findByRole(String role) {
        return userRepository.findByRole(role);
    }

    /**
     * întoarce toate înregistrările disponibile
     */
    public List<User> findAll() {
        return userRepository.findAll();
    }

    /**
     * caută înregistrarea după identificator
     */
    public Optional<User> findById(Integer id) {
        return userRepository.findById(id);
    }

    /**
     * salvează modificările făcute de utilizator asupra propriului profil
     */
    @Transactional
    public User updateProfile(Integer userId, User updatedUser) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found with id: " + userId));


        if (updatedUser.getUsername() != null && !updatedUser.getUsername().isBlank()) {
            String newUsername = updatedUser.getUsername().trim();
            if (!newUsername.equals(user.getUsername())) {
                Optional<User> existingUser = userRepository.findByUsername(newUsername);
                if (existingUser.isPresent() && !existingUser.get().getId().equals(userId)) {
                    throw new RuntimeException("Username already exists");
                }
                user.setUsername(newUsername);
            }
        }
        if (updatedUser.getFirstName() != null) {
            user.setFirstName(updatedUser.getFirstName());
        }
        if (updatedUser.getLastName() != null) {
            user.setLastName(updatedUser.getLastName());
        }
        if (updatedUser.getEmail() != null && !updatedUser.getEmail().equals(user.getEmail())) {
            if (userRepository.existsByEmail(updatedUser.getEmail())) {
                throw new RuntimeException("Email already exists");
            }
            user.setEmail(updatedUser.getEmail());
        }
        if (updatedUser.getPhone() != null) {
            user.setPhone(updatedUser.getPhone());
        }
        if (updatedUser.getAddress() != null) {
            user.setAddress(updatedUser.getAddress());
        }
        if (updatedUser.getCity() != null) {
            user.setCity(updatedUser.getCity());
        }
        if (updatedUser.getCountry() != null) {
            user.setCountry(updatedUser.getCountry());
        }
        if (updatedUser.getAvatar() != null) {
            user.setAvatar(updatedUser.getAvatar());
        }

        return userRepository.save(user);
    }

    /**
     * verifică parola curentă și o înlocuiește cu cea nouă
     */
    @Transactional
    public void updatePassword(Integer userId, String oldPassword, String newPassword) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found with id: " + userId));


        if (!passwordEncoder.matches(oldPassword, user.getPassword())) {
            throw new RuntimeException("Old password is incorrect");
        }


        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);
    }

    /**
     * salvează în profil noua adresă a fotografiei utilizatorului
     */
    @Transactional
    public User updateAvatar(Integer userId, String avatarUrl) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found with id: " + userId));

        user.setAvatar(avatarUrl);
        return userRepository.save(user);
    }

    /**
     * șterge contul indicat și datele care depind de acesta
     */
    @Transactional
    public void deleteUser(Integer id) {
        if (!userRepository.existsById(id)) {
            throw new RuntimeException("User not found with id: " + id);
        }
        userRepository.deleteById(id);
    }
}
