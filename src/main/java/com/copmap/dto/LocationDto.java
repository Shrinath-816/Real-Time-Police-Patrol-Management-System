package com.copmap.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LocationDto {
    private Long officerId;
    private Long patrolId;
    private Double latitude;
    private Double longitude;
    private LocalDateTime timestamp;
}
