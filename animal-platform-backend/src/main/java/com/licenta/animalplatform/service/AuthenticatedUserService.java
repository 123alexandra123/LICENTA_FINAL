package com.licenta.animalplatform.service;

import com.licenta.animalplatform.model.User;
import com.licenta.animalplatform.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

/**
 * centralizează identificarea utilizatorului curent și verificările de acces bazate pe rol
 */
@Service
public class AuthenticatedUserService {

    private final UserRepository userRepository;

    /**
     * construiește o instanță de AuthenticatedUserService și inițializează datele de care aceasta are nevoie
     */
    public AuthenticatedUserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    /**
     * identifică și întoarce utilizatorul autentificat în cererea curentă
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
     * verifică dacă utilizatorul are drepturi de administrator
     */
    public boolean isAdmin(User user) {
        return "ADMIN".equalsIgnoreCase(user.getRole());
    }

    /**
     * oprește operația dacă utilizatorul primit nu are rol de administrator
     */
    public void requireAdmin(User user) {
        if (!isAdmin(user)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Admin access required");
        }
    }

    /**
     * permite continuarea numai proprietarului contului sau unui administrator
     */
    public void requireSelfOrAdmin(Integer requestedUserId) {
        User currentUser = getCurrentUser();
        if (!isAdmin(currentUser) && !currentUser.getId().equals(requestedUserId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied");
        }
    }
}
