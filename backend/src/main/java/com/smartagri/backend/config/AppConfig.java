package com.smartagri.backend.config;

import jakarta.annotation.PostConstruct;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;

/**
 * Application-wide configuration for CORS, HTTP RestClient, and .env variable loading.
 */
@Configuration
public class AppConfig implements WebMvcConfigurer {

    private final Map<String, String> envVars = new HashMap<>();

    @PostConstruct
    public void loadDotEnv() {
        for (String candidate : new String[]{".env", "backend/.env"}) {
            Path path = Paths.get(candidate);
            if (Files.isRegularFile(path)) {
                try {
                    for (String line : Files.readAllLines(path)) {
                        String trimmed = line.trim();
                        if (trimmed.isEmpty() || trimmed.startsWith("#") || !trimmed.contains("=")) {
                            continue;
                        }
                        int idx = trimmed.indexOf('=');
                        String key = trimmed.substring(0, idx).trim();
                        String value = trimmed.substring(idx + 1).trim();
                        envVars.putIfAbsent(key, value);
                    }
                    break;
                } catch (IOException ignored) {
                    // Fall back to system environment variables
                }
            }
        }
    }

    public String getEnv(String key) {
        String sys = System.getenv(key);
        return (sys != null && !sys.isBlank()) ? sys : envVars.get(key);
    }

    @Bean
    public RestClient restClient() {
        return RestClient.create();
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**")
                .allowedOrigins("*")
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                .allowedHeaders("*");
    }
}
