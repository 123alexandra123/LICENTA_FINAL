package com.licenta.animalplatform.controller;

import com.licenta.animalplatform.dto.AiDiagnosisRequest;
import com.licenta.animalplatform.dto.AiDiagnosisResponse;
import com.licenta.animalplatform.service.AiDiagnosisService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * primește datele medicale introduse de veterinar și întoarce evaluarea orientativă produsă de modelul AI
 */
@RestController
@RequestMapping("/api/ai")
public class AiDiagnosisController {

    @Autowired
    private AiDiagnosisService aiDiagnosisService;

    /**
     * trimite simptomele către serviciul de analiză și întoarce rezultatul într-un format ușor de afișat
     */
    @PostMapping("/diagnose")
    public ResponseEntity<AiDiagnosisResponse> diagnose(@RequestBody AiDiagnosisRequest request) {
        AiDiagnosisResponse response = aiDiagnosisService.diagnose(request);
        return ResponseEntity.ok(response);
    }
}
