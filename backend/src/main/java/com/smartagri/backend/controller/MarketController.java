package com.smartagri.backend.controller;

import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;

import java.text.NumberFormat;
import java.util.*;

@RestController
@RequestMapping("/api")
public class MarketController {

    private static final String GOV_API_URL =
            "https://api.data.gov.in/resource/3938e80b-28ce-42d8-b9e8-b8fa0a802172?api-key=579b464db66ec23bdd000001cdd3946e44ce4aad7209ff7b23ac571b&format=json&limit=500";

    private final RestClient restClient;

    public MarketController(RestClient restClient) {
        this.restClient = restClient;
    }

    @GetMapping("/market-prices")
    public ResponseEntity<List<Map<String, Object>>> getMarketPrices() {
        try {
            Map<String, Object> response = restClient.get()
                    .uri(GOV_API_URL)
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {});

            if (response != null && response.get("records") instanceof List<?> rawRecords) {
                NumberFormat formatter = NumberFormat.getIntegerInstance(Locale.US);
                List<Map<String, Object>> prices = new ArrayList<>();

                for (Object obj : rawRecords) {
                    if (!(obj instanceof Map<?, ?> item)) {
                        continue;
                    }
                    double qty = toDouble(item.get("qty_mts_"));
                    double amount = toDouble(item.get("amount_rs_"));
                    double priceVal = qty > 0 ? (amount / qty) : 0;

                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("crop", item.get("commodity"));
                    row.put("location", item.get("district"));
                    row.put("price", "₹" + formatter.format(Math.round(priceVal)) + " / MT");
                    row.put("season", item.get("season"));
                    row.put("trend", "stable");
                    prices.add(row);
                }
                return ResponseEntity.ok(prices);
            }
        } catch (Exception ignored) {
            // Fall through to fallback prices
        }

        return ResponseEntity.ok(List.of(
                Map.of("crop", "Rice", "location", "AP", "price", "₹2,100 / qtl", "trend", "up"),
                Map.of("crop", "Maize", "location", "AP", "price", "₹1,960 / qtl", "trend", "stable")
        ));
    }

    private double toDouble(Object val) {
        if (val instanceof Number n) {
            return n.doubleValue();
        }
        if (val != null) {
            try {
                return Double.parseDouble(val.toString());
            } catch (NumberFormatException ignored) {
                return 0;
            }
        }
        return 0;
    }
}
