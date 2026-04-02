package com.copmap.service;

import com.copmap.dto.AuthRequest;
import com.copmap.dto.AuthResponse;
import com.copmap.model.User;
import com.copmap.repository.UserRepository;
import com.copmap.security.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final AuthenticationManager authenticationManager;

    public AuthResponse login(AuthRequest request) {
        // Find user for debug logging
        log.info("All users from DB: {}", userRepository.findAll());
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new RuntimeException("User not found"));


        // TEMPORARY DEBUG SUPPORT
        log.debug("Raw password received: {}", request.getPassword());
        log.debug("Encoded password from DB: {}", user.getPassword());
        boolean match = passwordEncoder.matches(request.getPassword(), user.getPassword());
        log.debug("BCrypt match result: {}", match);

        if (!match) {
            log.error("Password does not match BCrypt hash for user: {}", request.getEmail());
        }

        // Correct usage: Pass plain password, let AuthenticationProvider handle encoding check
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.getEmail(),
                        request.getPassword()
                )
        );

        String token = jwtUtil.generateToken(user.getEmail(), user.getRole().name(), user.getId());
        return new AuthResponse(token, user.getId(), user.getEmail(), user.getRole().name());
    }

    public AuthResponse register(AuthRequest request, com.copmap.model.Role role) {
        User user = User.builder()
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .role(role)
                .build();
        userRepository.save(user);

        String token = jwtUtil.generateToken(user.getEmail(), user.getRole().name(), user.getId());
        return new AuthResponse(token, user.getId(), user.getEmail(), user.getRole().name());
    }
}
