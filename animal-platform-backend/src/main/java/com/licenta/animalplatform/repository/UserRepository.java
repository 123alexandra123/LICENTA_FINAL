package com.licenta.animalplatform.repository;

import com.licenta.animalplatform.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

/**
 * asigură accesul la conturi și căutarea utilizatorilor după datele lor unice
 */
@Repository
public interface UserRepository extends JpaRepository<User, Integer> {

    /**
     * caută contul asociat adresei de e-mail primite
     */
    Optional<User> findByEmail(String email);

    /**
     * caută contul asociat numelui de utilizator primit
     */
    Optional<User> findByUsername(String username);

    /**
     * caută utilizatorul căruia îi aparține tokenul de resetare
     */
    Optional<User> findByResetPasswordToken(String resetPasswordToken);

    /**
     * verifică dacă adresa de e-mail este deja folosită de un cont
     */
    boolean existsByEmail(String email);

    /**
     * verifică dacă numele de utilizator este deja folosit
     */
    boolean existsByUsername(String username);

    /**
     * întoarce utilizatorii care au rolul indicat
     */
    List<User> findByRole(String role);
}
