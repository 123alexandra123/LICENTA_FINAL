package com.licenta.animalplatform.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;

/**
 * face legatura dintre interfata aplicatiei si serviciul separat care raspunde la intrebari veterinare
 */
@RestController
@RequestMapping("/api/ai")
public class VetChatController {
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(30))
            .build();
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Value("${vet.chat.api.url:http://localhost:5001/api/vet-chat}")
    private String vetChatApiUrl;

    /**
     * trimite conversatia catre serviciul Python al asistentului veterinar si intoarce raspunsul primit
     *
     * @param requestBody datele conversatiei trimise din frontend, inclusiv mesajele si informatiile animalului
     * @return raspunsul JSON intors de serviciul veterinar sau eroare daca serviciul nu este disponibil
     */
    @PostMapping("/vet-chat")
    public ResponseEntity<String> vetChat(@RequestBody Map<String, Object> requestBody) {
        try {
            String body = objectMapper.writeValueAsString(requestBody);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(vetChatApiUrl))
                    .timeout(Duration.ofSeconds(600))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();

            HttpResponse<String> response = httpClient.send(
                    request, HttpResponse.BodyHandlers.ofString());

            return ResponseEntity.status(response.statusCode())
                    .header("Content-Type", "application/json")
                    .body(response.body());

        } catch (Exception e) {
            String safeMsg = e.getMessage() == null ? "timeout" : e.getMessage().replace("\"", "'");
            return ResponseEntity.status(503)
                    .header("Content-Type", "application/json")
                    .body("{\"error\": \"Serviciul AI nu este disponibil: " + safeMsg + "\"}");
        }
    }

    /**
     * verifica disponibilitatea serviciului Python de chat veterinar
     *
     * @return raspunsul de health al serviciului veterinar sau eroare daca acesta nu raspunde
     */
    @GetMapping("/vet-chat/health")
    public ResponseEntity<String> health() {
        try {
            String healthUrl = vetChatApiUrl.replace("/api/vet-chat", "/health");
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(healthUrl))
                    .timeout(Duration.ofSeconds(5))
                    .GET()
                    .build();

            HttpResponse<String> response = httpClient.send(
                    request, HttpResponse.BodyHandlers.ofString());

            return ResponseEntity.status(response.statusCode())
                    .header("Content-Type", "application/json")
                    .body(response.body());

        } catch (Exception e) {
            return ResponseEntity.status(503)
                    .header("Content-Type", "application/json")
                    .body("{\"status\": \"unavailable\", \"error\": \"Python API offline\"}");
        }
    }
}
