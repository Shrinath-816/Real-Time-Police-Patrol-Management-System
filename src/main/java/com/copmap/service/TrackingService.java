package com.copmap.service;

import com.copmap.dto.LocationDto;
import com.copmap.dto.LocationRequest;
import com.copmap.model.LocationLog;
import com.copmap.model.Patrol;
import com.copmap.model.PatrolStatus;
import com.copmap.model.User;
import com.copmap.repository.LocationLogRepository;
import com.copmap.repository.PatrolAssignmentRepository;
import com.copmap.repository.PatrolRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.listener.ChannelTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class TrackingService {

    private final LocationLogRepository locationLogRepository;
    private final PatrolRepository patrolRepository;
    private final PatrolAssignmentRepository assignmentRepository;
    private final RedisTemplate<String, Object> redisTemplate;
    private final RedisMessageListenerContainer redisMessageListenerContainer;
    private final RedisMessageSubscriber redisMessageSubscriber;
    private final ObjectMapper objectMapper;

    private static final String REDIS_CHANNEL = "patrol-locations";

    @PostConstruct
    public void init() {
        redisMessageListenerContainer.addMessageListener(redisMessageSubscriber, new ChannelTopic(REDIS_CHANNEL));
    }

    public void updateLocation(User officer, LocationRequest request) {
        Patrol patrol = patrolRepository.findById(request.getPatrolId())
                .orElseThrow(() -> new IllegalArgumentException("Patrol not found"));

        if (patrol.getStatus() != PatrolStatus.ACTIVE) {
            throw new IllegalStateException("Cannot update location. Patrol is not ACTIVE.");
        }

        if (!assignmentRepository.existsByPatrolIdAndOfficerId(patrol.getId(), officer.getId())) {
            throw new RuntimeException("Officer is not assigned to this patrol.");
        }

        log.info("Updating location for officer {} in patrol {}", officer.getId(), patrol.getId());

        LocalDateTime now = LocalDateTime.now();

        LocationLog logEntity = LocationLog.builder()
                .officer(officer)
                .patrol(patrol)
                .latitude(request.getLatitude())
                .longitude(request.getLongitude())
                .timestamp(now)
                .build();
        locationLogRepository.save(logEntity);

        LocationDto locationDto = LocationDto.builder()
                .officerId(officer.getId())
                .patrolId(patrol.getId())
                .latitude(request.getLatitude())
                .longitude(request.getLongitude())
                .timestamp(now)
                .build();

        String redisKey = "patrol:" + patrol.getId() + ":officer:" + officer.getId();
        redisTemplate.opsForValue().set(redisKey, locationDto, 5, TimeUnit.MINUTES);

        try {
            String message = objectMapper.writeValueAsString(locationDto);
            redisTemplate.convertAndSend(REDIS_CHANNEL, message);
        } catch (Exception e) {
            log.error("Failed to publish to redis", e);
        }
    }

    public LocationDto getLatestLocation(Long patrolId, Long officerId) {
        String redisKey = "patrol:" + patrolId + ":officer:" + officerId;
        Object locationObj = redisTemplate.opsForValue().get(redisKey);
        if (locationObj != null) {
            return objectMapper.convertValue(locationObj, LocationDto.class);
        }
        log.warn("No location found in Redis for patrol {} officer {}", patrolId, officerId);
        return null;
    }

    public java.util.List<LocationDto> getPatrolLiveLocations(Long patrolId) {
        return assignmentRepository.findByPatrolId(patrolId).stream()
                .map(assignment -> getLatestLocation(patrolId, assignment.getOfficer().getId()))
                .filter(java.util.Objects::nonNull)
                .collect(java.util.stream.Collectors.toList());
    }
}
