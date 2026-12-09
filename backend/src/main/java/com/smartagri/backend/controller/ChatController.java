package com.smartagri.backend.controller;

import com.smartagri.backend.config.AppConfig;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class ChatController {

    private final RestClient restClient;
    private final AppConfig appConfig;

    public ChatController(RestClient restClient, AppConfig appConfig) {
        this.restClient = restClient;
        this.appConfig = appConfig;
    }

    @PostMapping("/chat")
    public ResponseEntity<Map<String, String>> chat(@RequestBody Map<String, String> body) {
        String message = body.getOrDefault("message", "");
        String language = body.getOrDefault("language", "en");

        String systemPrompt = "te".equals(language)
                ? "You are an expert Agriculture Assistant helping farmers in Andhra Pradesh. You MUST reply in TELUGU language (Telugu script) only. Do not use Hindi or English. Be helpful and concise."
                : "You are an expert Agriculture Assistant. Provide helpful, concise advice on farming, crops, pests, and sustainability.";

        String groqKey = appConfig.getEnv("GROQ_API_KEY");
        if (groqKey != null && !groqKey.isBlank()) {
            String reply = callChatApi("https://api.groq.com/openai/v1/chat/completions", groqKey, "llama-3.3-70b-versatile", systemPrompt, message);
            if (reply != null) {
                return ResponseEntity.ok(Map.of("reply", reply));
            }
        }

        String openAiKey = appConfig.getEnv("OPENAI_API_KEY");
        if (openAiKey != null && openAiKey.length() > 20 && !openAiKey.contains("YOUR_OPENAI_API_KEY")) {
            String reply = callChatApi("https://api.openai.com/v1/chat/completions", openAiKey, "gpt-3.5-turbo", systemPrompt, message);
            if (reply != null) {
                return ResponseEntity.ok(Map.of("reply", reply));
            }
        }

        return ResponseEntity.ok(Map.of("reply", keywordFallback(message.toLowerCase())));
    }

    private String callChatApi(String url, String apiKey, String model, String systemPrompt, String userMessage) {
        try {
            Map<String, Object> payload = Map.of(
                    "model", model,
                    "messages", List.of(
                            Map.of("role", "system", "content", systemPrompt),
                            Map.of("role", "user", "content", userMessage)
                    )
            );

            Map<String, Object> response = restClient.post()
                    .uri(url)
                    .header("Authorization", "Bearer " + apiKey)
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
                        return msg.get("content").toString();
                    }
                }
            }
        } catch (Exception ignored) {
            // Fall through to next provider or keyword fallback
        }
        return null;
    }

    private String keywordFallback(String msg) {
        if (msg.contains("hello") || msg.contains("hi")) {
            return "Hello Farmer! How can I help you today?";
        }
        if (msg.contains("organic") || msg.contains("sustainable")) {
            return "Sustainable farming limits chemicals. Try **Crop Rotation** to maintain soil health and use **Compost** instead of synthetic fertilizers.";
        }
        if (msg.contains("hydroponics")) {
            return "Hydroponics is growing plants without soil. It saves water and grows faster! Key vegetables: Lettuce, Spinach, Tomato.";
        }
        if (msg.contains("rice") || msg.contains("paddy")) {
            return "Rice needs standing water. Ensure proper irrigation and monitor for Stem Borer pest.";
        }
        if (msg.contains("tomato")) {
            return "Tomatoes love sun! Support them with stakes. Watch out for Leaf Blight in rainy seasons.";
        }
        if (msg.contains("fertilizer") || msg.contains("npk")) {
            return "NPK stands for Nitrogen, Phosphorus, and Potassium. Leafy crops need N, Roots need P, and Fruits need K.";
        }
        if (msg.contains("drone") || msg.contains("tech")) {
            return "Modern Agriculture uses Drones for monitoring fields and precision spraying to reduce chemical usage.";
        }
        if (msg.contains("water") || msg.contains("irrigation")) {
            return "Water Management:\n- Drip Irrigation saves 50% water.\n- Mulching reduces evaporation.\n- Water early morning to prevent fungus.";
        }
        return "I'm sorry, I didn't understand that. \n\n**Try asking about:**\n- Specific Crops (Rice, Tomato)\n- Organic Farming\n- Pests & Diseases\n- Weather alerts";
    }
}
