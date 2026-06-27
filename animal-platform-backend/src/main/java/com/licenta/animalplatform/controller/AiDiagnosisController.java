package com.licenta.animalplatform.controller;

import com.licenta.animalplatform.dto.AiDiagnosisRequest;
import com.licenta.animalplatform.dto.AiDiagnosisResponse;
import com.licenta.animalplatform.service.AiDiagnosisService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * primeste datele medicale introduse de veterinar si intoarce evaluarea orientativa produsa de modelul AI
 */
@RestController
@RequestMapping("/api/ai")
public class AiDiagnosisController {

    @Autowired
    private AiDiagnosisService aiDiagnosisService;

    /**
     * trimite simptomele catre serviciul de analiza si intoarce rezultatul intr-un format usor de afisat
     *
     * @param request datele medicale introduse pentru animal, precum specie, varsta si simptome
     * @return rezultatul analizei AI, cu diagnostic orientativ, severitate si recomandari
     */
    @PostMapping("/diagnose")
    public ResponseEntity<AiDiagnosisResponse> diagnose(@RequestBody AiDiagnosisRequest request) {
        AiDiagnosisResponse response = aiDiagnosisService.diagnose(request);
        return ResponseEntity.ok(response);
    }
}
