package com.ecommerce.config;

import com.ecommerce.entity.Role;
import com.ecommerce.entity.User;
import com.ecommerce.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Seeds a default admin account on startup so you have a way to hit /api/admin/**
 * endpoints without manually editing the database.
 *
 * Login: admin@ecommerce.com / Admin@123
 * CHANGE THIS PASSWORD before deploying anywhere real.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        if (userRepository.existsByEmail("admin@ecommerce.com")) {
            return;
        }

        User admin = User.builder()
                .fullName("Store Admin")
                .email("admin@ecommerce.com")
                .password(passwordEncoder.encode("Admin@123"))
                .role(Role.ADMIN)
                .build();

        userRepository.save(admin);
        log.info("Seeded default admin account -> admin@ecommerce.com / Admin@123 (change this password!)");
    }
}
