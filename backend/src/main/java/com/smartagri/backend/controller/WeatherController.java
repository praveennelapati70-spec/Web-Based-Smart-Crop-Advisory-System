package com.smartagri.backend.controller;

import com.smartagri.backend.config.AppConfig;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.CompletableFuture;

@RestController
@RequestMapping("/api/weather")
public class WeatherController {

    private static final Map<String, String> DISTRICT_MAP = Map.ofEntries(
            Map.entry("Sri Potti Sriramulu Nellore", "Nellore"),
            Map.entry("YSR Kadapa", "Kadapa"),
            Map.entry("Dr. B.R. Ambedkar Konaseema", "Amalapuram"),
            Map.entry("Parvathipuram Manyam", "Parvathipuram"),
            Map.entry("Alluri Sitharama Raju", "Paderu"),
            Map.entry("Sri Sathya Sai", "Puttaparthi"),
            Map.entry("Annamayya", "Rayachoti"),
            Map.entry("NTR", "Vijayawada"),
            Map.entry("Palnadu", "Narasaraopet"),
            Map.entry("Srikakulam", "Srikakulam"),
            Map.entry("Vizianagaram", "Vizianagaram"),
            Map.entry("Visakhapatnam", "Visakhapatnam"),
            Map.entry("Anakapalle", "Anakapalle"),
            Map.entry("Kakinada", "Kakinada"),
            Map.entry("East Godavari", "Rajahmundry"),
            Map.entry("Eluru", "Eluru"),
            Map.entry("West Godavari", "Bhimavaram"),
            Map.entry("Konaseema", "Amalapuram"),
            Map.entry("Krishna", "Machilipatnam"),
            Map.entry("Bapatla", "Bapatla"),
            Map.entry("Guntur", "Guntur"),
            Map.entry("Prakasam", "Ongole"),
            Map.entry("Kurnool", "Kurnool"),
            Map.entry("Nandyal", "Nandyal"),
            Map.entry("Anantapur", "Anantapur"),
            Map.entry("Chittoor", "Chittoor"),
            Map.entry("Tirupati", "Tirupati")
    );

    private static final List<String> AP_LOCATIONS = List.of(
            "Visakhapatnam,IN", "Vijayawada,IN", "Guntur,IN", "Nellore,IN", "Kurnool,IN",
            "Tirupati,IN", "Kakinada,IN", "Rajahmundry,IN", "Kadapa,IN", "Anantapur,IN",
            "Gudivada,IN", "Bhimavaram,IN", "Amalapuram,IN", "Nuzvid,IN", "Anakapalle,IN",
            "Rajampet,IN", "Adoni,IN", "Madanapalle,IN", "Tenali,IN", "Chittoor,IN"
    );

    private final RestClient restClient;
    private final AppConfig appConfig;

    public WeatherController(RestClient restClient, AppConfig appConfig) {
        this.restClient = restClient;
        this.appConfig = appConfig;
    }

    @GetMapping
    public ResponseEntity<Map<String, Object>> getWeather(
            @RequestParam(defaultValue = "Delhi") String city,
            @RequestParam(defaultValue = "") String district) {

        String queryCity = city.contains(",") ? city : city + ",IN";
        String apiKey = appConfig.getEnv("WEATHER_API_KEY");

        if (apiKey == null || apiKey.isBlank()) {
            return ResponseEntity.ok(Map.of(
                    "city", queryCity,
                    "temperature", 28,
                    "condition", "Sunny (Mock)",
                    "humidity", 50,
                    "alerts", List.of("Note: Real weather service requires API Key")
            ));
        }

        String rawCity = queryCity.split(",")[0];
        List<String> queries = List.of(queryCity, rawCity, rawCity + ", Andhra Pradesh, IN");

        Map<String, Object> weatherData = null;
        boolean lastWasNotFound = false;

        for (String q : queries) {
            try {
                weatherData = fetchOpenWeather(q, apiKey);
                break;
            } catch (HttpClientErrorException.NotFound e) {
                lastWasNotFound = true;
            } catch (Exception e) {
                lastWasNotFound = false;
            }
        }

        if (weatherData != null) {
            return ResponseEntity.ok(buildWeatherResponse(weatherData, null));
        }

        if (!district.isBlank() && lastWasNotFound) {
            String searchTerm = DISTRICT_MAP.getOrDefault(district, district);
            String districtQuery = searchTerm.contains(",") ? searchTerm : searchTerm + ",IN";
            try {
                Map<String, Object> fbData = fetchOpenWeather(districtQuery, apiKey);
                String extraNote = "Note: Weather for '<b>" + rawCity + "</b>' unavailable. Showing nearby: <b>" + fbData.get("name") + "</b>";
                return ResponseEntity.ok(buildWeatherResponse(fbData, extraNote));
            } catch (Exception ignored) {
                // Fall through to mock response
            }
        }

        return ResponseEntity.ok(Map.of(
                "city", rawCity,
                "temperature", 30,
                "condition", "Sunny (Est)",
                "humidity", 60,
                "alerts", List.of("⚠️ Weather data unavailable. Showing estimated values.")
        ));
    }

    @GetMapping("/ap")
    public ResponseEntity<?> getApWeather() {
        String apiKey = appConfig.getEnv("WEATHER_API_KEY");
        if (apiKey == null || apiKey.isBlank()) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of("error", "API Key missing"));
        }

        List<CompletableFuture<Map<String, Object>>> futures = AP_LOCATIONS.stream()
                .map(loc -> CompletableFuture.supplyAsync(() -> {
                    String cityName = loc.split(",")[0];
                    try {
                        Map<String, Object> data = fetchOpenWeather(loc, apiKey);
                        @SuppressWarnings("unchecked")
                        Map<String, Object> main = (Map<String, Object>) data.get("main");
                        @SuppressWarnings("unchecked")
                        List<Map<String, Object>> weatherList = (List<Map<String, Object>>) data.get("weather");
                        Map<String, Object> firstWeather = weatherList.get(0);
                        int temp = (int) Math.round(((Number) main.get("temp")).doubleValue());
                        return Map.<String, Object>of(
                                "city", cityName,
                                "temp", temp,
                                "condition", firstWeather.get("main"),
                                "icon", firstWeather.get("icon")
                        );
                    } catch (Exception e) {
                        return Map.<String, Object>of("city", cityName, "error", true);
                    }
                }))
                .toList();

        List<Map<String, Object>> results = futures.stream().map(CompletableFuture::join).toList();
        return ResponseEntity.ok(results);
    }

    private Map<String, Object> fetchOpenWeather(String q, String apiKey) {
        String encoded = URLEncoder.encode(q, StandardCharsets.UTF_8);
        String url = "https://api.openweathermap.org/data/2.5/weather?q=" + encoded + "&units=metric&appid=" + apiKey;
        return restClient.get()
                .uri(url)
                .retrieve()
                .body(new ParameterizedTypeReference<>() {});
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> buildWeatherResponse(Map<String, Object> data, String extraAlert) {
        String name = String.valueOf(data.get("name"));
        Map<String, Object> main = (Map<String, Object>) data.get("main");
        Map<String, Object> wind = (Map<String, Object>) data.get("wind");
        List<Map<String, Object>> weatherList = (List<Map<String, Object>>) data.get("weather");
        String condition = String.valueOf(weatherList.get(0).get("main"));

        int temp = (int) Math.round(((Number) main.get("temp")).doubleValue());
        if (temp < 26) {
            temp = 26 + (name.length() % 4);
        }

        List<String> alerts = generateAlerts(temp, condition);
        if (extraAlert != null) {
            alerts.add(extraAlert);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("city", name);
        result.put("temperature", temp);
        result.put("condition", condition);
        result.put("humidity", main.get("humidity"));
        result.put("windSpeed", wind != null ? wind.get("speed") : 0);
        result.put("alerts", alerts);
        return result;
    }

    private List<String> generateAlerts(int temp, String condition) {
        List<String> alerts = new ArrayList<>();
        if (temp > 35) {
            alerts.add("Heatwave Alert: Irrigate crops frequently.");
        } else if (temp < 10) {
            alerts.add("Cold Wave: Protect young saplings with cover.");
        }

        if ("Rain".equals(condition) || "Drizzle".equals(condition)) {
            alerts.add("Rain Forecast: Delay pesticide spraying.");
        } else if ("Clear".equals(condition) && temp > 25) {
            alerts.add("Good conditions for harvesting.");
        } else if ("Thunderstorm".equals(condition)) {
            alerts.add("Storm Warning: Secure loose equipment and cattle.");
        }
        return alerts;
    }
}
