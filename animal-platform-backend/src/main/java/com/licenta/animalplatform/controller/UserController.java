package com.licenta.animalplatform.controller;

import com.licenta.animalplatform.dto.LoginResponse;
import com.licenta.animalplatform.dto.RegisterRequest;
import com.licenta.animalplatform.dto.UserAdminDto;
import com.licenta.animalplatform.dto.UserPublicDto;
import com.licenta.animalplatform.model.User;
import com.licenta.animalplatform.repository.UserRepository;
import com.licenta.animalplatform.service.UserService;
import com.licenta.animalplatform.util.JwtUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * gestioneaza profilurile utilizatorilor, conturile de veterinar si operatiile administrative asupra conturilor
 */
@RestController
@RequestMapping("/api/users")
public class UserController {
    private static final Logger log = LoggerFactory.getLogger(UserController.class);

    @Autowired
    private UserService userService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JwtUtil jwtUtil;

    @Value("${app.upload-dir:${user.dir}/uploads}")
    private String uploadBaseDir;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    /**
     * intoarce conturile vizibile utilizatorului autentificat si ascunde parolele inainte de raspuns
     *
     * @return lista utilizatorilor fara datele sensibile de autentificare
     */
    @GetMapping
    public ResponseEntity<List<User>> getAllUsers() {
        List<User> users = userService.getAllUsers();

        users.forEach(user -> user.setPassword(null));
        return ResponseEntity.ok(users);
    }

    /**
     * cauta un utilizator dupa identificator si limiteaza informatiile intoarse daca profilul nu apartine solicitantului
     *
     * @param id identificatorul utilizatorului cautat
     * @return profilul complet pentru proprietar sau administrator, profil public pentru ceilalti utilizatori, ori eroare daca nu exista
     */
    @GetMapping("/{id}")
    public ResponseEntity<?> getUserById(@PathVariable Integer id) {
        Optional<User> user = userService.getUserById(id);
        if (user.isPresent()) {
            User userData = user.get();
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            Optional<User> requesterOpt = authentication == null
                    ? Optional.empty()
                    : userRepository.findByEmail(authentication.getName());

            boolean canSeeFullProfile = requesterOpt
                    .map(requester -> requester.getId().equals(userData.getId()) || "ADMIN".equalsIgnoreCase(requester.getRole()))
                    .orElse(false);

            if (!canSeeFullProfile) {
                return ResponseEntity.ok(new UserPublicDto(userData));
            }

            userData.setPassword(null);
            userData.setResetPasswordToken(null);
            userData.setResetPasswordTokenExpiry(null);
            return ResponseEntity.ok(userData);
        }
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Map.of("error", "User not found with id: " + id));
    }

    /**
     * identifica si intoarce utilizatorul autentificat in cererea curenta
     *
     * @return datele utilizatorului autentificat, sau eroare daca cererea nu are un cont valid
     */
    @GetMapping("/me")
    public ResponseEntity<?> getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !authentication.isAuthenticated() || authentication.getName().equals("anonymousUser")) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "User not authenticated"));
        }

        String email = authentication.getName();
        Optional<User> user = userRepository.findByEmail(email);

        if (user.isPresent()) {
            User userData = user.get();
            userData.setPassword(null);
            return ResponseEntity.ok(userData);
        }

        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Map.of("error", "User not found"));
    }

    /**
     * salveaza modificarile facute de utilizator asupra propriului profil
     *
     * @param updatedUser noile date de profil trimise din formular
     * @return utilizatorul actualizat si un token nou, sau mesaj de eroare daca actualizarea nu reuseste
     */
    @PutMapping("/profile")
    public ResponseEntity<?> updateProfile(@RequestBody User updatedUser) {
        try {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            String email = authentication.getName();

            Optional<User> userOpt = userRepository.findByEmail(email);
            if (userOpt.isEmpty()) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(Map.of("error", "User not found"));
            }

            User user = userService.updateProfile(userOpt.get().getId(), updatedUser);
            user.setPassword(null);
            String token = jwtUtil.generateToken(user.getEmail());
            return ResponseEntity.ok(new LoginResponse(token, user));
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", e.getMessage()));
        }
    }

    /**
     * verifica parola curenta si o inlocuieste cu cea noua pentru utilizatorul autentificat
     *
     * @param passwordData datele trimise din formular, cu parola veche si parola noua
     * @return mesaj de confirmare daca parola a fost schimbata, sau mesaj de eroare daca datele sunt gresite
     */
    @PutMapping("/password")
    public ResponseEntity<?> updatePassword(@RequestBody Map<String, String> passwordData) {
        try {
            String oldPassword = passwordData.get("oldPassword");
            String newPassword = passwordData.get("newPassword");

            if (oldPassword == null || newPassword == null) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(Map.of("error", "Old password and new password are required"));
            }

            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            String email = authentication.getName();

            Optional<User> userOpt = userRepository.findByEmail(email);
            if (userOpt.isEmpty()) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(Map.of("error", "User not found"));
            }

            userService.updatePassword(userOpt.get().getId(), oldPassword, newPassword);
            return ResponseEntity.ok(Map.of("message", "Password updated successfully"));
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", e.getMessage()));
        }
    }

    /**
     * valideaza si salveaza fotografia de profil a utilizatorului curent
     *
     * @param file imaginea aleasa de utilizator pentru avatar
     * @return adresa avatarului salvat si datele actualizate ale utilizatorului, sau mesaj de eroare daca fisierul nu este valid
     */
    @PostMapping("/avatar")
    public ResponseEntity<?> uploadAvatar(@RequestParam("file") MultipartFile file) {
        try {
            if (file.isEmpty()) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(Map.of("error", "File is required"));
            }


            String contentType = file.getContentType();
            if (contentType == null || !contentType.startsWith("image/")) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(Map.of("error", "Only image files are allowed"));
            }


            if (file.getSize() > 5 * 1024 * 1024) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(Map.of("error", "File size must be less than 5MB"));
            }

            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            String email = authentication.getName();

            Optional<User> userOpt = userRepository.findByEmail(email);
            if (userOpt.isEmpty()) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(Map.of("error", "User not found"));
            }

            User currentUser = userOpt.get();


            String uploadDir = uploadBaseDir + "/avatars/";
            File directory = new File(uploadDir);
            if (!directory.exists()) {
                boolean created = directory.mkdirs();
                if (!created) {
                    return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                            .body(Map.of("error", "Could not create upload directory"));
                }
            }


            String originalFilename = file.getOriginalFilename();
            String extension = originalFilename != null && originalFilename.contains(".")
                ? originalFilename.substring(originalFilename.lastIndexOf("."))
                : ".jpg";
            String filename = "avatar_" + currentUser.getId() + "_" + System.currentTimeMillis() + extension;
            String filePath = uploadDir + filename;


            File dest = new File(filePath);
            file.transferTo(dest);
            log.info("User avatar uploaded successfully");


            String avatarUrl = "/uploads/avatars/" + filename;
            User user = userService.updateAvatar(currentUser.getId(), avatarUrl);
            user.setPassword(null);

            Map<String, Object> response = new HashMap<>();
            response.put("message", "Avatar updated successfully");
            response.put("avatarUrl", user.getAvatar());
            response.put("user", user);

            return ResponseEntity.ok(response);
        } catch (IOException e) {
            log.warn("User avatar upload failed: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to upload file: " + e.getMessage()));
        } catch (RuntimeException e) {
            log.warn("User avatar update failed: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", e.getMessage()));
        }
    }

    /**
     * sterge fotografia de profil si elimina referinta ei din cont
     *
     * @return mesaj de confirmare si utilizatorul actualizat, sau mesaj de eroare daca operatia nu reuseste
     */
    @DeleteMapping("/avatar")
    public ResponseEntity<?> deleteAvatar() {
        try {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            String email = authentication.getName();

            Optional<User> userOpt = userRepository.findByEmail(email);
            if (userOpt.isEmpty()) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(Map.of("error", "User not found"));
            }

            User user = userService.updateAvatar(userOpt.get().getId(), null);
            user.setPassword(null);

            return ResponseEntity.ok(Map.of(
                "message", "Avatar deleted successfully",
                "user", user
            ));
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", e.getMessage()));
        }
    }

    /**
     * sterge contul de medic veterinar indicat, doar daca cererea vine de la un administrator
     *
     * @param id identificatorul contului de medic veterinar care trebuie sters
     * @return mesaj de confirmare daca stergerea reuseste, sau mesaj de eroare pentru acces invalid ori cont inexistent
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteUser(@PathVariable Integer id) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated() || "anonymousUser".equals(authentication.getName())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "User not authenticated"));
        }

        Optional<User> requesterOpt = userRepository.findByEmail(authentication.getName());
        if (requesterOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", "Authenticated user not found"));
        }

        User requester = requesterOpt.get();
        if (!"ADMIN".equalsIgnoreCase(requester.getRole())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "Only admins can delete veterinarian accounts"));
        }

        Optional<User> targetOpt = userRepository.findById(id);
        if (targetOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", "User not found"));
        }

        User target = targetOpt.get();
        if (!"VET".equalsIgnoreCase(target.getRole())) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", "This endpoint can delete only veterinarian accounts"));
        }

        try {
            userService.deleteUser(id);
            return ResponseEntity.ok(Map.of("message", "Veterinarian account deleted successfully"));
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", e.getMessage()));
        }
    }

    /**
     * intoarce profilurile publice ale utilizatorilor care au rolul cerut
     *
     * @param role rolul dupa care se filtreaza utilizatorii
     * @return lista profilurilor publice pentru utilizatorii cu rolul indicat
     */
    @GetMapping("/role/{role}")
    public ResponseEntity<List<UserPublicDto>> getUsersByRole(@PathVariable String role) {
        List<UserPublicDto> users = userService.findByRole(role).stream()
                .map(UserPublicDto::new)
                .toList();
        return ResponseEntity.ok(users);
    }

    /**
     * intoarce administratorului detaliile necesare pentru gestionarea medicilor veterinari
     *
     * @return lista conturilor de medic veterinar, cu datele necesare administrarii
     */
    @GetMapping("/vets/details")
    public ResponseEntity<List<UserAdminDto>> getVetDetailsForAdmin() {
        List<UserAdminDto> vets = userService.findByRole("VET").stream()
                .map(UserAdminDto::new)
                .toList();
        return ResponseEntity.ok(vets);
    }

    /**
     * creeaza un cont de medic veterinar din sectiunea de administrare
     *
     * @param request datele completate de administrator pentru noul cont de medic veterinar
     * @return contul de medic veterinar creat, sau mesaj de eroare daca datele nu sunt valide ori utilizatorul nu este administrator
     */
    @PostMapping("/vets")
    public ResponseEntity<?> createVetAccount(@RequestBody RegisterRequest request) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated() || "anonymousUser".equals(authentication.getName())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "User not authenticated"));
        }

        Optional<User> creatorOpt = userRepository.findByEmail(authentication.getName());
        if (creatorOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", "Authenticated user not found"));
        }

        User creator = creatorOpt.get();
        if (!"ADMIN".equalsIgnoreCase(creator.getRole())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "Only admins can create veterinarian accounts"));
        }

        if (request.getUsername() == null || request.getUsername().isBlank()
                || request.getEmail() == null || request.getEmail().isBlank()
                || request.getPassword() == null || request.getPassword().isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Username, email and password are required"));
        }

        String username = request.getUsername().trim();
        String email = request.getEmail().trim();

        if (userRepository.findByUsername(username).isPresent()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Username already exists"));
        }

        if (userRepository.findByEmail(email).isPresent()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Email already exists"));
        }

        User vet = new User();
        vet.setUsername(username);
        vet.setEmail(email);
        vet.setPassword(passwordEncoder.encode(request.getPassword()));
        vet.setRole("VET");
        vet.setCreatedAt(LocalDateTime.now());
        vet.setFirstName(request.getFirstName());
        vet.setLastName(request.getLastName());
        vet.setPhone(request.getPhone());
        vet.setAddress(request.getAddress());
        vet.setCity(request.getCity());
        vet.setCountry(request.getCountry());
        vet.setAvatar("/Dog-Face-icon.png");

        userRepository.save(vet);
        vet.setPassword(null);

        return ResponseEntity.status(HttpStatus.CREATED).body(vet);
    }
}
