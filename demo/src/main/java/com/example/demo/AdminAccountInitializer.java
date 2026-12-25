package com.example.demo;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class AdminAccountInitializer {

    @Bean
    public CommandLineRunner createAdmin(
            AppUserRepository repository,
            PasswordEncoder passwordEncoder,
            @Value("${ADMIN_USERNAME:}") String username,
            @Value("${ADMIN_PASSWORD:}") String password) {

        return args -> {

            if (username.isBlank() || password.isBlank()) {
                System.out.println("Admin credentials not configured.");
                return;
            }

            if (!repository.existsByUsername(username)) {

                AppUser admin = new AppUser(
                        username,
                        passwordEncoder.encode(password),
                        "ADMIN"
                );

                repository.save(admin);

                System.out.println("Admin account created successfully.");
            }
        };
    }
}