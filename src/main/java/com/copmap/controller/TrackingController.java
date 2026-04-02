package com.copmap.controller;

import com.copmap.dto.LocationRequest;
import com.copmap.model.Role;
import com.copmap.model.User;
import com.copmap.repository.UserRepository;
import com.copmap.service.TrackingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/tracking")
@RequiredArgsConstructor
public class TrackingController {

    private final TrackingService trackingService;
    private final UserRepository userRepository;

    @PostMapping("/location")
    public ResponseEntity<Void> sendLocation(@Valid @RequestBody LocationRequest request) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String email = authentication.getName();

        log.info("Location update received from user: {}", email);

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (user.getRole() != Role.FIELD_OFFICER) {
            throw new RuntimeException("Only FIELD_OFFICER can send location updates");
        }

        trackingService.updateLocation(user, request);
        return ResponseEntity.accepted().build();
    }

    @GetMapping("/patrols/{id}/live")
    public ResponseEntity<java.util.List<com.copmap.dto.LocationDto>> getLiveLocations(@PathVariable Long id) {
        return ResponseEntity.ok(trackingService.getPatrolLiveLocations(id));
    }
}
