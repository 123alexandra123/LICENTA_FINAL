package com.licenta.animalplatform.service;

import com.licenta.animalplatform.model.User;
import com.licenta.animalplatform.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

/**
 * centralizeaza identificarea utilizatorului curent si verificarile de acces bazate pe rol
 */
@Service
public class AuthenticatedUserService {

    private final UserRepository userRepository;

    /**
     * construieste serviciul care cauta utilizatorul autentificat in baza de date
     *
     * @param userRepository repository-ul folosit pentru cautarea contului dupa e-mail sau username
     */
    public AuthenticatedUserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    /**
     * identifica si intoarce utilizatorul autentificat in cererea curenta
     *
     * @return utilizatorul autentificat gasit in baza de date
     */
    public User getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getName())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication required");
        }

        String principal = authentication.getName();
        return userRepository.findByEmail(principal)
                .or(() -> userRepository.findByUsername(principal))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authenticated user not found"));
    }

    /**
     * verifica daca utilizatorul are drepturi de administrator
     *
     * @param user utilizatorul pentru care se verifica rolul
     * @return true daca utilizatorul are rol de administrator, altfel false
     */
    public boolean isAdmin(User user) {
        return "ADMIN".equalsIgnoreCase(user.getRole());
    }

    /**
     * opreste operatia daca utilizatorul primit nu are rol de administrator
     *
     * @param user utilizatorul care trebuie sa aiba drepturi de administrator
     */
    public void requireAdmin(User user) {
        if (!isAdmin(user)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Admin access required");
        }
    }

    /**
     * permite continuarea numai proprietarului contului sau unui administrator
     *
     * @param requestedUserId identificatorul contului asupra caruia se incearca operatia
     */
    public void requireSelfOrAdmin(Integer requestedUserId) {
        User currentUser = getCurrentUser();
        if (!isAdmin(currentUser) && !currentUser.getId().equals(requestedUserId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied");
        }
    }
}
