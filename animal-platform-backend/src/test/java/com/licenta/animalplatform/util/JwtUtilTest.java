package com.licenta.animalplatform.util;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * verifică generarea, citirea și validarea tokenurilor JWT
 */
@DisplayName("JwtUtil Unit Tests")
class JwtUtilTest {

    private JwtUtil jwtUtil;

    /**
     * pregătește obiectele simulate și datele curate folosite înaintea fiecărui test
     */
    @BeforeEach
    void setUp() {
        jwtUtil = new JwtUtil();
        ReflectionTestUtils.setField(jwtUtil, "secret", "mySecretKeyForJWT2024AnimalPlatformApplicationSecureKey123456789");
        ReflectionTestUtils.setField(jwtUtil, "expirationTime", 86400000L);
    }


    /**
     * verifică metoda {@code generateToken} atunci când tokenul generat nu este nul
     */
    @Test
    @DisplayName("generateToken - genereaza token non-null si non-gol")
    void generateToken_ReturnsNonNullToken() {
        String token = jwtUtil.generateToken("testuser");

        assertThat(token).isNotNull();
        assertThat(token).isNotEmpty();
    }

    /**
     * verifică metoda {@code generateToken} atunci când tokenul respectă forma JWT
     */
    @Test
    @DisplayName("generateToken - tokenul are format JWT (3 parti separate de punct)")
    void generateToken_HasJwtFormat() {
        String token = jwtUtil.generateToken("testuser");

        String[] parts = token.split("\\.");
        assertThat(parts).hasSize(3);
    }

    /**
     * verifică metoda {@code generateToken} atunci când utilizatori diferiți primesc tokenuri diferite
     */
    @Test
    @DisplayName("generateToken - utilizatori diferiti genereaza tokene diferite")
    void generateToken_DifferentUsers_DifferentTokens() {
        String token1 = jwtUtil.generateToken("user1");
        String token2 = jwtUtil.generateToken("user2");

        assertThat(token1).isNotEqualTo(token2);
    }

    /**
     * verifică metoda {@code generateToken} atunci când tokenul conține cele trei segmente JWT
     */
    @Test
    @DisplayName("generateToken - tokenul contine header, payload si semnatura")
    void generateToken_ContainsThreeParts() {
        String token = jwtUtil.generateToken("sameuser");

        String[] parts = token.split("\\.");
        assertThat(parts[0]).isNotEmpty();
        assertThat(parts[1]).isNotEmpty();
        assertThat(parts[2]).isNotEmpty();
    }


    /**
     * verifică metoda {@code extractUsername} atunci când este extras utilizatorul corect
     */
    @Test
    @DisplayName("extractUsername - extrage username-ul corect din token")
    void extractUsername_ReturnsCorrectUsername() {
        String username = "johndoe";
        String token = jwtUtil.generateToken(username);

        String extracted = jwtUtil.extractUsername(token);

        assertThat(extracted).isEqualTo(username);
    }

    /**
     * verifică metoda {@code extractUsername} atunci când identitatea din token este o adresă de e-mail
     */
    @Test
    @DisplayName("extractUsername - functioneaza cu adresa email ca username")
    void extractUsername_WithEmailAsUsername() {
        String email = "user@example.com";
        String token = jwtUtil.generateToken(email);

        String extracted = jwtUtil.extractUsername(token);

        assertThat(extracted).isEqualTo(email);
    }

    /**
     * verifică metoda {@code extractUsername} atunci când tokenul este invalid
     */
    @Test
    @DisplayName("extractUsername - token invalid arunca exceptie")
    void extractUsername_InvalidToken_ThrowsException() {
        assertThatThrownBy(() -> jwtUtil.extractUsername("invalid.token.value"))
                .isInstanceOf(Exception.class);
    }

    /**
     * verifică metoda {@code extractUsername} atunci când tokenul este nul
     */
    @Test
    @DisplayName("extractUsername - token null arunca exceptie")
    void extractUsername_NullToken_ThrowsException() {
        assertThatThrownBy(() -> jwtUtil.extractUsername(null))
                .isInstanceOf(Exception.class);
    }


    /**
     * verifică metoda {@code validateToken} atunci când tokenul valid aparține utilizatorului
     */
    @Test
    @DisplayName("validateToken - token valid pentru utilizatorul corect returneaza true")
    void validateToken_ValidTokenForCorrectUser_ReturnsTrue() {
        String username = "validuser";
        String token = jwtUtil.generateToken(username);

        Boolean isValid = jwtUtil.validateToken(token, username);

        assertThat(isValid).isTrue();
    }

    /**
     * verifică metoda {@code validateToken} atunci când tokenul aparține altui utilizator
     */
    @Test
    @DisplayName("validateToken - token valid pentru alt utilizator returneaza false")
    void validateToken_TokenForDifferentUser_ReturnsFalse() {
        String token = jwtUtil.generateToken("user1");

        Boolean isValid = jwtUtil.validateToken(token, "user2");

        assertThat(isValid).isFalse();
    }

    /**
     * verifică metoda {@code validateToken} atunci când tokenul a fost modificat după emitere
     */
    @Test
    @DisplayName("validateToken - token tampered returneaza false sau arunca exceptie")
    void validateToken_TamperedToken_ThrowsOrReturnsFalse() {
        String token = jwtUtil.generateToken("user1");
        String tamperedToken = token.substring(0, token.length() - 5) + "XXXXX";

        try {
            Boolean result = jwtUtil.validateToken(tamperedToken, "user1");
            assertThat(result).isFalse();
        } catch (Exception e) {
            assertThat(e).isInstanceOf(Exception.class);
        }
    }


    /**
     * verifică metoda {@code roundTrip} atunci când identitatea rămâne aceeași după generare și citire
     */
    @Test
    @DisplayName("round-trip - genereaza token si extrage acelasi username")
    void roundTrip_GenerateAndExtract_SameUsername() {
        String original = "roundtripuser";
        String token = jwtUtil.generateToken(original);
        String extracted = jwtUtil.extractUsername(token);

        assertThat(extracted).isEqualTo(original);
    }

    /**
     * verifică metoda {@code roundTrip} atunci când tokenul nou generat trece validarea
     */
    @Test
    @DisplayName("round-trip - token valid confirmat de validateToken")
    void roundTrip_GenerateAndValidate_ReturnsTrue() {
        String username = "roundtripvalidation";
        String token = jwtUtil.generateToken(username);

        Boolean valid = jwtUtil.validateToken(token, username);

        assertThat(valid).isTrue();
    }
}
