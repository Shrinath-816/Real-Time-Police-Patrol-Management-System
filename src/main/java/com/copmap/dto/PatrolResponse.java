package com.copmap.dto;

import com.copmap.model.PatrolStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PatrolResponse {
    private Long id;
    private String title;
    private String area;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private PatrolStatus status;
    private List<OfficerDto> assignedOfficers;

    @Data
    @AllArgsConstructor
    public static class OfficerDto {
        private Long id;
        private String name;
        private String email;
    }
}
