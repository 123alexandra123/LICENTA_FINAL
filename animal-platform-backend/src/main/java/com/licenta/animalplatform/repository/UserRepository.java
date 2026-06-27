package com.licenta.animalplatform.repository;

import com.licenta.animalplatform.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

/**
 * asigura accesul la conturi si cautarea utilizatorilor dupa datele lor unice
 */
@Repository
public interface UserRepository extends JpaRepository<User, Integer> {

    /**
     * cauta contul asociat adresei de e-mail primite
     *
     * @param email adresa de e-mail dupa care se cauta utilizatorul
     * @return utilizatorul gasit, impachetat in Optional, sau Optional gol daca nu exista
     */
    Optional<User> findByEmail(String email);

    /**
     * cauta contul asociat numelui de utilizator primit
     *
     * @param username numele de utilizator dupa care se cauta contul
     * @return utilizatorul gasit, impachetat in Optional, sau Optional gol daca nu exista
     */
    Optional<User> findByUsername(String username);

    /**
     * cauta utilizatorul caruia ii apartine tokenul de resetare
     *
     * @param resetPasswordToken tokenul generat pentru resetarea parolei
     * @return utilizatorul asociat tokenului, sau Optional gol daca tokenul nu exista
     */
    Optional<User> findByResetPasswordToken(String resetPasswordToken);

    /**
     * verifica daca adresa de e-mail este deja folosita de un cont
     *
     * @param email adresa de e-mail verificata
     * @return true daca exista deja un cont cu aceasta adresa, altfel false
     */
    boolean existsByEmail(String email);

    /**
     * verifica daca numele de utilizator este deja folosit
     *
     * @param username numele de utilizator verificat
     * @return true daca numele este deja folosit, altfel false
     */
    boolean existsByUsername(String username);

    /**
     * intoarce utilizatorii care au rolul indicat
     *
     * @param role rolul dupa care se filtreaza conturile
     * @return lista utilizatorilor care au rolul primit
     */
    List<User> findByRole(String role);
}
