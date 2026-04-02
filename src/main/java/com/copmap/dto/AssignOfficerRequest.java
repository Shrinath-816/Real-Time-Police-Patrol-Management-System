package com.copmap.dto;

import jakarta.validation.constraints.NotEmpty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AssignOfficerRequest {

    @NotEmpty(message = "At least one officer ID must be provided")
    private List<Long> officerIds;
}
