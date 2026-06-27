package com.licenta.animalplatform.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.licenta.animalplatform.dto.AiDiagnosisRequest;
import com.licenta.animalplatform.dto.AiDiagnosisResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Value;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;

/**
 * pregateste cererea pentru modelul medical si adapteaza raspunsul acestuia la formatul folosit de aplicatie
 */
@Service
public class AiDiagnosisService {
    private static final Logger logger = LoggerFactory.getLogger(AiDiagnosisService.class);

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;


    @Value("${ml.api.url:http://localhost:5000/api/predict}")
    private String mlApiUrl;

    @Value("${ml.api.timeout:10}")
    private int apiTimeoutSeconds;

    @Value("${ml.api.fallback:true}")
    private boolean useFallbackOnError;

    /**
     * construieste serviciul care comunica prin HTTP cu modelul AI local
     */
    public AiDiagnosisService() {
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
        this.objectMapper = new ObjectMapper();
    }

    /**
     * trimite simptomele catre serviciul de analiza si intoarce rezultatul intr-un format usor de afisat
     *
     * @param request datele medicale introduse pentru animal
     * @return diagnosticul orientativ primit de la model sau raspunsul de rezerva daca serviciul AI nu raspunde
     */
    public AiDiagnosisResponse diagnose(AiDiagnosisRequest request) {
        try {

            return callMlApi(request);
        } catch (Exception e) {
            logger.warn("ML API call failed: {}", e.getMessage());

            if (useFallbackOnError) {
                logger.info("Falling back to rule-based diagnosis");
                return fallbackDiagnosis(request);
            } else {
                throw new RuntimeException("ML API unavailable and fallback disabled", e);
            }
        }
    }

    /**
     * trimite datele catre serviciul modelului AI si transforma raspunsul primit
     *
     * @param request datele care trebuie trimise catre endpoint-ul Python al modelului
     * @return raspunsul modelului transformat in obiectul folosit de backend
     */
    private AiDiagnosisResponse callMlApi(AiDiagnosisRequest request) throws Exception {

        String requestBody = objectMapper.writeValueAsString(request);


        HttpRequest httpRequest = HttpRequest.newBuilder()
                .uri(URI.create(mlApiUrl))
                .timeout(Duration.ofSeconds(apiTimeoutSeconds))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                .build();


        HttpResponse<String> httpResponse = httpClient.send(
                httpRequest,
                HttpResponse.BodyHandlers.ofString()
        );


        if (httpResponse.statusCode() != 200) {
            throw new RuntimeException("ML API returned status " + httpResponse.statusCode()
                    + ": " + httpResponse.body());
        }


        AiDiagnosisResponse response = objectMapper.readValue(
                httpResponse.body(),
                AiDiagnosisResponse.class
        );

        return response;
    }

    /**
     * construieste un raspuns prudent atunci cand serviciul modelului nu poate fi contactat
     *
     * @param request datele medicale folosite pentru aplicarea regulilor simple de rezerva
     * @return un diagnostic orientativ generat local, fara apel catre modelul AI
     */
    private AiDiagnosisResponse fallbackDiagnosis(AiDiagnosisRequest request) {
        String symptoms = request.getSymptoms().toLowerCase();
        String species = request.getSpecies();
        Double temperature = request.getTemperature();


        boolean hasGI = symptoms.contains("vomit") || symptoms.contains("diarrhea")
                || symptoms.contains("varsaturi") || symptoms.contains("diaree");
        boolean hasFever = symptoms.contains("fever") || symptoms.contains("febr")
                || (temperature != null && temperature > 39.5);
        boolean hasBloodStool = symptoms.contains("blood in stool") || symptoms.contains("bloody")
                || symptoms.contains("sangerari") || symptoms.contains("sange");
        boolean hasRespiratory = symptoms.contains("cough") || symptoms.contains("tuse")
                || symptoms.contains("sneez") || symptoms.contains("nasal");

        if ((hasGI || hasBloodStool) && !hasRespiratory) {
            return new AiDiagnosisResponse(
                "Gastrointestinal Infection",
                82.0,
                Arrays.asList("Parvovirus", "Gastroenteritis", "Hemorrhagic Gastroenteritis", "Parasites"),
                Arrays.asList(
                    "Emergency IV fluid therapy for dehydration",
                    "Anti-nausea medication (Maropitant)",
                    "Antibiotic therapy if bacterial infection suspected",
                    "Deworming treatment",
                    "Bland diet after recovery (boiled chicken + rice)"
                ),
                "High",
                hasBloodStool
                    ? "Blood in stool is a serious sign — immediate veterinary consultation required. Rule out Parvovirus (URGENT)."
                    : "GI symptoms present. Monitor hydration closely. If blood in stool appears, seek emergency care immediately."
            );
        } else if (hasFever && !hasGI && hasRespiratory) {
            return new AiDiagnosisResponse(
                "Upper Respiratory Infection",
                80.0,
                Arrays.asList("URI", "Pneumonia", "Kennel Cough", "Influenza"),
                Arrays.asList(
                    "Antibiotic treatment (Amoxicillin 10mg/kg)",
                    "Supportive care with fluids",
                    "Rest in warm environment",
                    "Monitor temperature daily"
                ),
                "Medium",
                "Common in shelter animals. Monitor closely for 48 hours. If symptoms worsen, consider hospitalization."
            );
        } else if (hasFever) {
            return new AiDiagnosisResponse(
                "Systemic Infection / Fever of Unknown Origin",
                70.0,
                Arrays.asList("Viral Infection", "Bacterial Infection", "Leptospirosis", "Distemper"),
                Arrays.asList(
                    "Blood work (CBC and chemistry panel)",
                    "Antipyretic medication under vet supervision",
                    "IV fluid therapy",
                    "Monitor temperature every 4 hours"
                ),
                "Medium",
                "Fever requires veterinary evaluation. Run diagnostics to identify underlying cause."
            );
        } else if (hasGI) {
            return new AiDiagnosisResponse(
                "Gastrointestinal Upset",
                82.0,
                Arrays.asList("Gastroenteritis", "Food intolerance", "Parasites"),
                Arrays.asList(
                    "Fasting for 12-24 hours",
                    "Gradual reintroduction of bland diet",
                    "Antiemetic medication if needed",
                    "Deworming treatment",
                    "Probiotics"
                ),
                "Low",
                "Common condition. Usually resolves with dietary management. Monitor hydration status."
            );
        } else if (symptoms.contains("limp") || symptoms.contains("leg") || symptoms.contains("pain")) {
            return new AiDiagnosisResponse(
                "Musculoskeletal Injury",
                78.5,
                Arrays.asList("Sprain", "Fracture", "Arthritis", "Ligament injury"),
                Arrays.asList(
                    "X-ray imaging recommended",
                    "Rest and limited activity",
                    "Anti-inflammatory medication (Carprofen)",
                    "Cold compress first 48h, then heat therapy"
                ),
                "Medium",
                "Physical examination and imaging required for accurate diagnosis. May need orthopedic consultation."
            );
        } else if (symptoms.contains("scratch") || symptoms.contains("itch") || symptoms.contains("skin")) {
            return new AiDiagnosisResponse(
                "Dermatitis / Skin Allergy",
                85.0,
                Arrays.asList("Allergic dermatitis", "Flea allergy", "Contact dermatitis", "Fungal infection"),
                Arrays.asList(
                    "Topical corticosteroid cream",
                    "Antihistamine (Diphenhydramine)",
                    "Flea treatment",
                    "Hypoallergenic diet trial",
                    "Medicated shampoo"
                ),
                "Low",
                "Very common condition. Identify and eliminate allergen source. May require long-term management."
            );
        } else if (symptoms.contains("cough") || symptoms.contains("sneeze")) {
            return new AiDiagnosisResponse(
                "Kennel Cough",
                90.0,
                Arrays.asList("Kennel cough (Bordetella)", "Canine influenza", "Tracheobronchitis"),
                Arrays.asList(
                    "Cough suppressant",
                    "Isolation from other animals",
                    "Humidity therapy",
                    "Antibiotics if bacterial component suspected",
                    "Rest and reduced activity"
                ),
                "Low",
                "Highly contagious but usually self-limiting. Isolate from other animals for 2 weeks."
            );
        } else {

            return new AiDiagnosisResponse(
                "Requires Physical Examination",
                65.0,
                Arrays.asList("Multiple possible conditions", "Insufficient data for accurate diagnosis"),
                Arrays.asList(
                    "Complete physical examination",
                    "Blood work (CBC and chemistry panel)",
                    "Urinalysis",
                    "Consider imaging studies"
                ),
                "Medium",
                "Symptoms are non-specific. Comprehensive veterinary examination recommended for accurate diagnosis."
            );
        }
    }
}
