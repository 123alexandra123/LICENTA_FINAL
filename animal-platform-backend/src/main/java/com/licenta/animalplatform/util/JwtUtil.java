package com.licenta.animalplatform.util;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

/**
 * genereaza si valideaza tokenurile JWT folosite pentru autentificarea cererilor
 */
@Component
public class JwtUtil {

    @Value("${app.jwt.secret:change-this-secret-in-environment-please-keep-it-long}")
    private String secret;

    @Value("${app.jwt.expiration-ms:86400000}")
    private long expirationTime;

    /**
     * construieste cheia criptografica folosita la semnarea si verificarea tokenurilor jwt
     *
     * @return cheia obtinuta din secretul configurat pentru aplicatie
     */
    private Key getSigningKey() {
        return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * genereaza un token jwt semnat pentru utilizatorul autentificat
     *
     * @param username numele utilizatorului pentru care se creeaza tokenul
     * @return tokenul jwt folosit ulterior pentru autentificarea cererilor catre backend
     */
    public String generateToken(String username) {
        Map<String, Object> claims = new HashMap<>();
        return Jwts.builder()
                .setClaims(claims)
                .setSubject(username)
                .setIssuedAt(new Date(System.currentTimeMillis()))
                .setExpiration(new Date(System.currentTimeMillis() + expirationTime))
                .signWith(getSigningKey(), SignatureAlgorithm.HS256)
                .compact();
    }

    /**
     * extrage numele utilizatorului salvat in interiorul tokenului jwt
     *
     * @param token tokenul jwt primit de la client
     * @return numele utilizatorului pentru care a fost generat tokenul
     */
    public String extractUsername(String token) {
        return extractAllClaims(token).getSubject();
    }

    /**
     * citeste informatiile din token doar dupa ce semnatura lui a fost verificata
     *
     * @param token tokenul jwt care trebuie citit si verificat
     * @return informatiile interne ale tokenului, precum utilizatorul si data expirarii
     */
    private Claims extractAllClaims(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(getSigningKey())
                .build()
                .parseClaimsJws(token)
                .getBody();
    }

    /**
     * verifica daca tokenul apartine utilizatorului indicat si este inca valabil
     *
     * @param token tokenul jwt trimis de client
     * @param username numele utilizatorului cu care se compara tokenul
     * @return true daca tokenul apartine utilizatorului si nu a expirat, altfel false
     */
    public Boolean validateToken(String token, String username) {
        final String extractedUsername = extractUsername(token);
        return (extractedUsername.equals(username) && !isTokenExpired(token));
    }

    /**
     * verifica daca data de expirare din token este mai veche decat momentul curent
     *
     * @param token tokenul jwt pentru care se verifica expirarea
     * @return true daca tokenul a expirat, altfel false
     */
    private Boolean isTokenExpired(String token) {
        return extractAllClaims(token).getExpiration().before(new Date());
    }
}
