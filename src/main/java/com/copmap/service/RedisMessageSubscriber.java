package com.copmap.service;

import com.copmap.dto.LocationDto;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;

@Slf4j
@Service
@RequiredArgsConstructor
public class RedisMessageSubscriber implements MessageListener {

    private final ObjectMapper objectMapper;
    private final SimpMessagingTemplate messagingTemplate;

    @Override
    public void onMessage(Message message, byte[] pattern) {
        try {
            String body = new String(message.getBody(), StandardCharsets.UTF_8);
            LocationDto locationDto = objectMapper.readValue(body, LocationDto.class);
            
            String topic = "/topic/patrols/" + locationDto.getPatrolId();
            messagingTemplate.convertAndSend(topic, locationDto);
            
            log.info("Broadcasted location to WS topic: {} -> {}", topic, locationDto);
            
        } catch (Exception e) {
            log.error("Failed to process Redis message", e);
        }
    }
}
