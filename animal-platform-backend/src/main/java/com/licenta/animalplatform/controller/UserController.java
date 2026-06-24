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
 * gestionează profilurile utilizatorilor, conturile de veterinar și operațiile administrative asupra conturilor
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
     * întoarce conturile vizibile utilizatorului autentificat
     */
    @GetMapping
    public ResponseEntity<List<User>> getAllUsers() {
        List<User> users = userService.getAllUsers();

        users.forEach(user -> user.setPassword(null));
        return ResponseEntity.ok(users);
    }

    /**
     * caută un utilizator după identificator, respectând regulile de acces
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
     * identifică și întoarce utilizatorul autentificat în cererea curentă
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
     * salvează modificările făcute de utilizator asupra propriului profil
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
     * verifică parola curentă și o înlocuiește cu cea nouă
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
     * validează și salvează fotografia de profil a utilizatorului curent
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
     * șterge fotografia de profil și elimină referința ei din cont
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
     * șterge contul indicat și datele care depind de acesta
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
     * întoarce profilurile publice ale utilizatorilor care au rolul cerut
     */
    @GetMapping("/role/{role}")
    public ResponseEntity<List<UserPublicDto>> getUsersByRole(@PathVariable String role) {
        List<UserPublicDto> users = userService.findByRole(role).stream()
                .map(UserPublicDto::new)
                .toList();
        return ResponseEntity.ok(users);
    }

    /**
     * întoarce administratorului detaliile necesare pentru gestionarea medicilor veterinari
     */
    @GetMapping("/vets/details")
    public ResponseEntity<List<UserAdminDto>> getVetDetailsForAdmin() {
        List<UserAdminDto> vets = userService.findByRole("VET").stream()
                .map(UserAdminDto::new)
                .toList();
        return ResponseEntity.ok(vets);
    }

    /**
     * creează un cont de medic veterinar din secțiunea de administrare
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
