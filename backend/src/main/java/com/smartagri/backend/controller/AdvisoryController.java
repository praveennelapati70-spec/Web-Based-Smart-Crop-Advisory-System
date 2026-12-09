package com.smartagri.backend.controller;

import com.smartagri.backend.model.AdvisoryLog;
import com.smartagri.backend.model.Feedback;
import com.smartagri.backend.repository.AdvisoryLogRepository;
import com.smartagri.backend.repository.FeedbackRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class AdvisoryController {

    private final AdvisoryLogRepository advisoryLogRepository;
    private final FeedbackRepository feedbackRepository;

    public AdvisoryController(AdvisoryLogRepository advisoryLogRepository, FeedbackRepository feedbackRepository) {
        this.advisoryLogRepository = advisoryLogRepository;
        this.feedbackRepository = feedbackRepository;
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "API running");
    }

    @PostMapping("/crop-advisory")
    public ResponseEntity<Map<String, Object>> cropAdvisory(@RequestBody Map<String, String> body) {
        String location = body.getOrDefault("location", "");
        String season = body.getOrDefault("season", "");
        String soilType = body.getOrDefault("soil_type", "");

        String s = season.toLowerCase();
        String st = soilType.toLowerCase();

        Map<String, Object> high = tier("Maize", "Standard NPK (120:60:40)", "₹16,500 / MT");
        Map<String, Object> medium = tier("Sorghum", "NPK (80:40:40)", "₹28,000 / MT");
        Map<String, Object> low = tier("Cotton", "DAP + Potash", "₹6,400 / Qtl");

        if (st.contains("clay") || st.contains("black")) {
            high = tier("Cotton", "DAP + Potash + Zinc", "₹6,800 / Qtl");
            medium = tier("Soybean", "SSP + Urea", "₹4,300 / Qtl");
            low = tier("Chickpea", "DAP + Sulphur", "₹5,335 / Qtl");
            if ("winter".equals(s)) {
                high = tier("Wheat", "Super Phosphate + Urea", "₹2,125 / Qtl");
                medium = tier("Chickpea", "DAP", "₹5,335 / Qtl");
            } else if ("summer".equals(s)) {
                high = tier("Black Gram", "DAP", "₹6,600 / Qtl");
            }
        } else if (st.contains("sandy") || st.contains("red")) {
            high = tier("Groundnut", "Gypsum + SSP", "₹6,377 / Qtl");
            medium = tier("Millets", "FYM", "₹3,578 / Qtl");
            low = tier("Castor", "NPK", "₹5,800 / Qtl");
            if ("rainy".equals(s)) {
                high = tier("Peanut / Groundnut", "DAP + Gypsum", "₹6,377 / Qtl");
            } else if ("summer".equals(s)) {
                high = tier("Watermelon", "NPK", "₹8,000 / MT");
            }
        } else if (st.contains("loam") || st.contains("alluvial")) {
            high = tier("Paddy (Rice)", "Urea + DAP + Zinc", "₹2,203 / Qtl");
            medium = tier("Sugarcane", "Urea + DAP", "₹315 / Qtl");
            low = tier("Banana", "Potash", "₹12,000 / MT");
            if ("winter".equals(s)) {
                high = tier("Potato", "NPK (10:10:10)", "₹12,000 / MT");
                medium = tier("Maize", "NPK + Zinc", "₹2,100 / Qtl");
            } else if ("summer".equals(s)) {
                high = tier("Rice", "Urea + Zinc Sulfate", "₹2,203 / Qtl");
            }
        }

        advisoryLogRepository.save(new AdvisoryLog(
                location, season, soilType,
                (String) high.get("crop"),
                (String) high.get("fertilizer")
        ));

        Map<String, Object> recommendation = new LinkedHashMap<>();
        recommendation.put("high", high);
        recommendation.put("medium", medium);
        recommendation.put("low", low);

        return ResponseEntity.ok(Map.of(
                "success", true,
                "recommendation", recommendation
        ));
    }

    @PostMapping("/feedback")
    public ResponseEntity<Map<String, Object>> submitFeedback(@RequestBody Map<String, Object> body) {
        String message = body.get("message") != null ? body.get("message").toString() : "";
        Integer rating = body.get("rating") instanceof Number n ? n.intValue() : null;
        feedbackRepository.save(new Feedback(message, rating));
        return ResponseEntity.ok(Map.of("success", true));
    }

    private Map<String, Object> tier(String crop, String fertilizer, String price) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("crop", crop);
        map.put("fertilizer", fertilizer);
        map.put("price", price);
        return map;
    }
}
