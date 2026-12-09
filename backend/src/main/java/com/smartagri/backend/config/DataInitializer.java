package com.smartagri.backend.config;

import com.smartagri.backend.model.User;
import com.smartagri.backend.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Seeds default demo accounts on startup if they do not already exist.
 */
@Configuration
public class DataInitializer {

    @Bean
    public CommandLineRunner seedUsers(UserRepository userRepository) {
        return args -> {
            if (userRepository.findByUsername("farmer").isEmpty()) {
                userRepository.save(new User("farmer", "12345", "farmer@test.com"));
            }
            if (userRepository.findByUsername("admin").isEmpty()) {
                userRepository.save(new User("admin", "admin", "admin@test.com"));
            }
        };
    }
}
