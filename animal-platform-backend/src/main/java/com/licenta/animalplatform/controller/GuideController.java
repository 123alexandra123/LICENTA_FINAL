package com.licenta.animalplatform.controller;

import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Set;

/**
 * permite descarcarea in siguranta a ghidurilor disponibile in aplicatie
 */
@RestController
@RequestMapping("/api/guides")
public class GuideController {
    private static final Set<String> ALLOWED_GUIDES = Set.of(
            "guide_veterinary_lab_tests.pdf",
            "guide_exercise_and_raising.pdf",
            "guide_nutrition_planning.pdf",
            "guide_training.pdf"
    );

    /**
     * incarca ghidul cerut si il livreaza ca fisier descarcabil doar daca se afla in lista permisa
     *
     * @param filename numele fisierului PDF cerut din frontend
     * @return resursa PDF pentru descarcare, sau not found daca fisierul nu este permis ori nu exista
     */
    @GetMapping("/{filename:.+}")
    public ResponseEntity<Resource> downloadGuide(@PathVariable String filename) {
        if (!ALLOWED_GUIDES.contains(filename)) {
            return ResponseEntity.notFound().build();
        }

        Resource guide = new ClassPathResource("guides/" + filename);
        if (!guide.exists()) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .body(guide);
    }
}
