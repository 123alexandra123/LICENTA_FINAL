package com.licenta.animalplatform.util;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * verifica generarea, citirea si validarea tokenurilor JWT
 */
@DisplayName("JwtUtil Unit Tests")
class JwtUtilTest {

    private JwtUtil jwtUtil;

    /**
     * pregateste obiectele simulate si datele curate folosite inaintea fiecarui test
     */
    @BeforeEach
    void setUp() {
        jwtUtil = new JwtUtil();
        ReflectionTestUtils.setField(jwtUtil, "secret", "mySecretKeyForJWT2024AnimalPlatformApplicationSecureKey123456789");
        ReflectionTestUtils.setField(jwtUtil, "expirationTime", 86400000L);
    }


    /**
     * verifica metoda {@code generateToken} atunci cand tokenul generat nu este nul
     */
    @Test
    @DisplayName("generateToken - genereaza token non-null si non-gol")
    void generateToken_ReturnsNonNullToken() {
        String token = jwtUtil.generateToken("testuser");

        assertThat(token).isNotNull();
        assertThat(token).isNotEmpty();
    }

    /**
     * verifica metoda {@code generateToken} atunci cand tokenul respecta forma JWT
     */
    @Test
    @DisplayName("generateToken - tokenul are format JWT (3 parti separate de punct)")
    void generateToken_HasJwtFormat() {
        String token = jwtUtil.generateToken("testuser");

        String[] parts = token.split("\\.");
        assertThat(parts).hasSize(3);
    }

    /**
     * verifica metoda {@code generateToken} atunci cand utilizatori diferiti primesc tokenuri diferite
     */
    @Test
    @DisplayName("generateToken - utilizatori diferiti genereaza tokene diferite")
    void generateToken_DifferentUsers_DifferentTokens() {
        String token1 = jwtUtil.generateToken("user1");
        String token2 = jwtUtil.generateToken("user2");

        assertThat(token1).isNotEqualTo(token2);
    }

    /**
     * verifica metoda {@code generateToken} atunci cand tokenul contine cele trei segmente JWT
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
     * verifica metoda {@code extractUsername} atunci cand este extras utilizatorul corect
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
     * verifica metoda {@code extractUsername} atunci cand identitatea din token este o adresa de e-mail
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
     * verifica metoda {@code extractUsername} atunci cand tokenul este invalid
     */
    @Test
    @DisplayName("extractUsername - token invalid arunca exceptie")
    void extractUsername_InvalidToken_ThrowsException() {
        assertThatThrownBy(() -> jwtUtil.extractUsername("invalid.token.value"))
                .isInstanceOf(Exception.class);
    }

    /**
     * verifica metoda {@code extractUsername} atunci cand tokenul este nul
     */
    @Test
    @DisplayName("extractUsername - token null arunca exceptie")
    void extractUsername_NullToken_ThrowsException() {
        assertThatThrownBy(() -> jwtUtil.extractUsername(null))
                .isInstanceOf(Exception.class);
    }


    /**
     * verifica metoda {@code validateToken} atunci cand tokenul valid apartine utilizatorului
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
     * verifica metoda {@code validateToken} atunci cand tokenul apartine altui utilizator
     */
    @Test
    @DisplayName("validateToken - token valid pentru alt utilizator returneaza false")
    void validateToken_TokenForDifferentUser_ReturnsFalse() {
        String token = jwtUtil.generateToken("user1");

        Boolean isValid = jwtUtil.validateToken(token, "user2");

        assertThat(isValid).isFalse();
    }

    /**
     * verifica metoda {@code validateToken} atunci cand tokenul a fost modificat dupa emitere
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
     * verifica metoda {@code roundTrip} atunci cand identitatea ramane aceeasi dupa generare si citire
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
     * verifica metoda {@code roundTrip} atunci cand tokenul nou generat trece validarea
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
