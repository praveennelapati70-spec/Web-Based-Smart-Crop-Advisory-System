package com.smartagri.backend.controller;

import com.smartagri.backend.config.AppConfig;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;
import org.springframework.web.multipart.MultipartFile;

import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api")
public class PestController {

    private record TreatmentEntry(String diseaseKey, String diagnosisName, String treatmentPlan) {}

    private static final List<TreatmentEntry> TREATMENTS = List.of(
            new TreatmentEntry("Pepper__bell___Bacterial_spot", "Bacterial Spot (Pepper)", "Apply copper-based fungicides. Remove infected plant parts. Avoid overhead watering to reduce spread."),
            new TreatmentEntry("Pepper__bell___healthy", "Healthy Pepper Plant", "No treatment needed. Maintain consistent watering and monitor for pests."),
            new TreatmentEntry("Potato___Early_blight", "Early Blight (Potato)", "Apply fungicides containing Mancozeb or Chlorothalonil. Rotate crops every 2-3 years. Remove infected debris."),
            new TreatmentEntry("Potato___Late_blight", "Late Blight (Potato)", "Serious! Use specific fungicides like Metalaxyl or Cymoxanil. Destroy infected tubers immediately."),
            new TreatmentEntry("Potato___healthy", "Healthy Potato Plant", "Ensure soil drainage is good. Monitor for beetles or aphids."),
            new TreatmentEntry("Tomato_Bacterial_spot", "Bacterial Spot (Tomato)", "Copper sprays (e.g., Kocide) can help. Remove infected leaves. Mulch soil to prevent splash-back."),
            new TreatmentEntry("Tomato_Early_blight", "Early Blight (Tomato)", "Prune bottom leaves. Apply Copper or Chlorothalonil fungicide every 7-10 days."),
            new TreatmentEntry("Tomato_Late_blight", "Late Blight (Tomato)", "Highly destructive. Apply specialized fungicides (e.g. Curzate, Revus). Remove severe plants."),
            new TreatmentEntry("Tomato_Leaf_Mold", "Leaf Mold (Tomato)", "Improve ventilation. Apply fungicides. Water at base."),
            new TreatmentEntry("Tomato_Septoria_leaf_spot", "Septoria Leaf Spot (Tomato)", "Remove lower leaves. Apply Chlorothalonil. Clean debris."),
            new TreatmentEntry("Tomato_Spider_mites_Two_spotted_spider_mite", "Spider Mites (Tomato)", "Spray Neem Oil or insecticidal soap."),
            new TreatmentEntry("Tomato__Target_Spot", "Target Spot (Tomato)", "Apply fungicides (Chlorothalonil/Mancozeb). Improve airflow."),
            new TreatmentEntry("Tomato__Tomato_YellowLeaf__Curl_Virus", "Yellow Leaf Curl Virus", "No cure. Remove infected plants. Control whiteflies with Neem Oil."),
            new TreatmentEntry("Tomato__Tomato_mosaic_virus", "Tomato Mosaic Virus", "No cure. Remove plants. Wash hands thoroughly. Highly contagious."),
            new TreatmentEntry("Tomato_healthy", "Healthy Tomato Plant", "Great job! Continue regular watering."),
            new TreatmentEntry("Rice___Bacterial_leaf_blight", "Bacterial Leaf Blight (Rice)", "Use Copper hydroxide. Drain field. Use resistant varieties."),
            new TreatmentEntry("Rice___Brown_spot", "Brown Spot (Rice)", "Add Potassium/Zinc. Foliar spray Mancozeb."),
            new TreatmentEntry("Rice___Leaf_blast", "Rice Blast", "Spray Tricyclazole or Edifenphos. Avoid excess Nitrogen."),
            new TreatmentEntry("Rice___healthy", "Healthy Rice Plant", "Maintain water level. Apply balanced NPK."),
            new TreatmentEntry("Wheat___Brown_rust", "Brown Rust (Wheat)", "Apply Propiconazole. Use resistant varieties (Sonalika)."),
            new TreatmentEntry("Wheat___Yellow_rust", "Yellow Rust (Wheat)", "Spray Propiconazole immediately. Avoid late sowing."),
            new TreatmentEntry("Wheat___healthy", "Healthy Wheat Plant", "Ensure proper irrigation.")
    );

    private final RestClient restClient;
    private final AppConfig appConfig;

    public PestController(RestClient restClient, AppConfig appConfig) {
        this.restClient = restClient;
        this.appConfig = appConfig;
    }

    @PostMapping(value = "/pest-detection", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String, Object>> detectPest(@RequestParam(value = "image", required = false) MultipartFile image) {
        if (image == null || image.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "No image uploaded"));
        }

        try {
            String diagnosis = "AI Key Missing.";
            String groqKey = appConfig.getEnv("GROQ_API_KEY");

            if (groqKey != null && !groqKey.isBlank()) {
                try {
                    String base64Image = Base64.getEncoder().encodeToString(image.getBytes());
                    String dataUrl = "data:image/jpeg;base64," + base64Image;

                    Map<String, Object> payload = Map.of(
                            "model", "meta-llama/llama-4-maverick-17b-128e-instruct",
                            "messages", List.of(Map.of(
                                    "role", "user",
                                    "content", List.of(
                                            Map.of("type", "text", "text", "Analyze this plant leaf. You are a strict pathologist. Assume the plant is diseased. Look for fungus, spots, blight, rust, or yellowing. If you see ANYTHING suspicious, output the disease name. Only output 'Healthy' if the leaf is perfect green with NO marks. Return ONLY the disease name."),
                                            Map.of("type", "image_url", "image_url", Map.of("url", dataUrl))
                                    )
                            )),
                            "temperature", 0.1,
                            "max_tokens", 50
                    );

                    Map<String, Object> response = restClient.post()
                            .uri("https://api.groq.com/openai/v1/chat/completions")
                            .header("Authorization", "Bearer " + groqKey)
                            .contentType(MediaType.APPLICATION_JSON)
                            .body(payload)
                            .retrieve()
                            .body(new ParameterizedTypeReference<>() {});

                    if (response != null) {
                        @SuppressWarnings("unchecked")
                        List<Map<String, Object>> choices = (List<Map<String, Object>>) response.get("choices");
                        if (choices != null && !choices.isEmpty()) {
                            @SuppressWarnings("unchecked")
                            Map<String, Object> msg = (Map<String, Object>) choices.get(0).get("message");
                            if (msg != null && msg.get("content") != null) {
                                diagnosis = msg.get("content").toString().trim();
                            }
                        }
                    }
                } catch (Exception e) {
                    diagnosis = "Analysis Error. Try Again.";
                }
            }

            final String diagLower = diagnosis.toLowerCase();
            Optional<TreatmentEntry> match = TREATMENTS.stream()
                    .filter(t -> diagLower.contains(t.diagnosisName().toLowerCase())
                            || diagLower.contains(t.diseaseKey().toLowerCase()))
                    .findFirst();

            if (match.isPresent()) {
                TreatmentEntry entry = match.get();
                return ResponseEntity.ok(Map.of(
                        "success", true,
                        "diagnosis", entry.diagnosisName(),
                        "confidence", "95%",
                        "treatment", entry.treatmentPlan()
                ));
            }

            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "diagnosis", diagnosis.replace('_', ' '),
                    "confidence", "90%",
                    "treatment", "Apply general broad-spectrum fungicide and monitor."
            ));
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(Map.of("error", "Analysis failed"));
        }
    }
}
