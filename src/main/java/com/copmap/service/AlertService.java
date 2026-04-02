package com.copmap.service;

import com.copmap.dto.LocationDto;
import com.copmap.model.Alert;
import com.copmap.model.AlertType;
import com.copmap.model.Patrol;
import com.copmap.model.PatrolAssignment;
import com.copmap.model.PatrolStatus;
import com.copmap.model.User;
import com.copmap.repository.AlertRepository;
import com.copmap.repository.PatrolAssignmentRepository;
import com.copmap.repository.PatrolRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class AlertService {

    private final PatrolRepository patrolRepository;
    private final PatrolAssignmentRepository assignmentRepository;
    private final AlertRepository alertRepository;
    private final SimpMessagingTemplate messagingTemplate;
    private final RedisTemplate<String, Object> redisTemplate;
    private final ObjectMapper objectMapper;

    private static final int INACTIVITY_THRESHOLD_MINUTES = 2;
    private static final int ALERT_COOLDOWN_MINUTES = 5;

    @Scheduled(fixedRate = 60000) // every 1 minute
    public void checkOfficerActivity() {
        log.info("Checking patrol activity...");
        List<Patrol> activePatrols = patrolRepository.findByStatus(PatrolStatus.ACTIVE);

        for (Patrol patrol : activePatrols) {
            /* 
             * TRADE-OFF: Fetching assignments from DB per active patrol.
             * To completely eliminate this DB call, we could optionally maintain a Redis SET 
             * (patrol:{patrolId}:officers) dynamically updated during officer assignment.
             */
            List<User> officers = assignmentRepository.findByPatrolId(patrol.getId())
                    .stream()
                    .map(PatrolAssignment::getOfficer)
                    .collect(Collectors.toList());

            if (officers.isEmpty()) {
                continue;
            }

            // Batch fetch Redis keys for all officers in this patrol
            List<String> redisKeys = officers.stream()
                    .map(officer -> "patrol:" + patrol.getId() + ":officer:" + officer.getId())
                    .collect(Collectors.toList());

            List<Object> rawLocations = redisTemplate.opsForValue().multiGet(redisKeys);
            int locationCount = 0;

            for (int i = 0; i < officers.size(); i++) {
                User officer = officers.get(i);
                Object locObj = rawLocations != null ? rawLocations.get(i) : null;

                if (locObj != null) {
                    locationCount++;
                    LocationDto latestLocation = objectMapper.convertValue(locObj, LocationDto.class);
                    long minutesSinceLastUpdate = ChronoUnit.MINUTES.between(latestLocation.getTimestamp(), LocalDateTime.now());

                    if (minutesSinceLastUpdate > INACTIVITY_THRESHOLD_MINUTES) {
                        handleInactivity(patrol, officer, minutesSinceLastUpdate);
                    }
                } else {
                    // No location ever received for this active patrol
                    handleInactivity(patrol, officer, INACTIVITY_THRESHOLD_MINUTES);
                }
            }
            log.debug("Fetched {} locations from Redis for patrol {}", locationCount, patrol.getId());
        }
    }

    private void handleInactivity(Patrol patrol, User officer, long inactiveMinutes) {
        String alertKey = "alert:inactivity:patrol:" + patrol.getId() + ":officer:" + officer.getId();
        
        // Prevent duplicate alerts (spamming) by checking Redis
        if (Boolean.TRUE.equals(redisTemplate.hasKey(alertKey))) {
            return;
        }

        log.warn("Inactivity detected for officer {} in patrol {}", officer.getId(), patrol.getId());

        String message = "No location update for more than " + inactiveMinutes + " minutes";
        
        Alert alert = Alert.builder()
                .patrol(patrol)
                .officer(officer)
                .type(AlertType.INACTIVITY)
                .message(message)
                .createdAt(LocalDateTime.now())
                .build();
        
        alertRepository.save(alert);
        
        // Store last alert timestamp/lock in Redis to avoid DB check and prevent spam for 5 minutes
        redisTemplate.opsForValue().set(alertKey, "alerted", ALERT_COOLDOWN_MINUTES, TimeUnit.MINUTES);
        
        messagingTemplate.convertAndSend("/topic/patrols/" + patrol.getId() + "/alerts", alert);
    }
    
    public List<Alert> getAlertsForPatrol(Long patrolId) {
        return alertRepository.findByPatrolIdOrderByCreatedAtDesc(patrolId);
    }
}
