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
 * contine operatiile de administrare a conturilor si conversia lor in forme sigure pentru raspunsurile API
 */
@Service
public class UserService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    /**
     * intoarce toate conturile salvate in aplicatie
     *
     * @return lista completa a utilizatorilor
     */
    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    /**
     * cauta un utilizator dupa identificator
     *
     * @param id identificatorul utilizatorului cautat
     * @return utilizatorul gasit, impachetat in Optional, sau Optional gol daca nu exista
     */
    public Optional<User> getUserById(Integer id) {
        return userRepository.findById(id);
    }

    /**
     * cauta si intoarce contul cu numele de utilizator indicat
     *
     * @param username numele de utilizator cautat
     * @return contul gasit, impachetat in Optional, sau Optional gol daca nu exista
     */
    public Optional<User> getUserByUsername(String username) {
        return userRepository.findByUsername(username);
    }

    /**
     * cauta si intoarce contul asociat adresei de e-mail indicate
     *
     * @param email adresa de e-mail cautata
     * @return contul gasit, impachetat in Optional, sau Optional gol daca nu exista
     */
    public Optional<User> getUserByEmail(String email) {
        return userRepository.findByEmail(email);
    }

    /**
     * intoarce utilizatorii care au rolul indicat
     *
     * @param role rolul dupa care se filtreaza conturile
     * @return lista utilizatorilor care au rolul primit
     */
    public List<User> findByRole(String role) {
        return userRepository.findByRole(role);
    }

    /**
     * intoarce toate inregistrarile disponibile
     *
     * @return lista completa a utilizatorilor
     */
    public List<User> findAll() {
        return userRepository.findAll();
    }

    /**
     * cauta inregistrarea dupa identificator
     *
     * @param id identificatorul utilizatorului cautat
     * @return utilizatorul gasit, impachetat in Optional, sau Optional gol daca nu exista
     */
    public Optional<User> findById(Integer id) {
        return userRepository.findById(id);
    }

    /**
     * salveaza modificarile facute de utilizator asupra propriului profil
     *
     * @param userId identificatorul utilizatorului care isi actualizeaza profilul
     * @param updatedUser noile date trimise din formularul de profil
     * @return utilizatorul actualizat si salvat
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
     * verifica parola curenta si o inlocuieste cu cea noua
     *
     * @param userId identificatorul utilizatorului care isi schimba parola
     * @param oldPassword parola curenta introdusa pentru verificare
     * @param newPassword parola noua care va fi salvata criptat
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
     * salveaza in profil noua adresa a fotografiei utilizatorului
     *
     * @param userId identificatorul utilizatorului pentru care se schimba avatarul
     * @param avatarUrl adresa publica a imaginii salvate
     * @return utilizatorul actualizat cu noul avatar
     */
    @Transactional
    public User updateAvatar(Integer userId, String avatarUrl) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found with id: " + userId));

        user.setAvatar(avatarUrl);
        return userRepository.save(user);
    }

    /**
     * sterge contul indicat din baza de date
     *
     * @param id identificatorul utilizatorului care trebuie sters
     */
    @Transactional
    public void deleteUser(Integer id) {
        if (!userRepository.existsById(id)) {
            throw new RuntimeException("User not found with id: " + id);
        }
        userRepository.deleteById(id);
    }
}
