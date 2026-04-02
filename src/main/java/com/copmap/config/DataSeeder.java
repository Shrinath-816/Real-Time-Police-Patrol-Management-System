package com.copmap.config;

import com.copmap.model.Role;
import com.copmap.model.User;
import com.copmap.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) throws Exception {
        seedUserIfNotExists("amit", "amit@copmap.com", "password123", Role.FIELD_OFFICER);
        seedUserIfNotExists("ravi", "ravi@copmap.com", "password123", Role.FIELD_OFFICER);
        seedUserIfNotExists("raj", "raj@copmap.com", "password123", Role.STATION_OFFICER);

        log.info("Users in DB: {}", userRepository.findAll());
    }

    private void seedUserIfNotExists(String name, String email, String password, Role role) {
        if (userRepository.findByEmail(email).isEmpty()) {
            User user = User.builder()
                    .name(name)
                    .email(email)
                    .password(passwordEncoder.encode(password))
                    .role(role)
                    .build();
            userRepository.save(user);
        }
    }
}
