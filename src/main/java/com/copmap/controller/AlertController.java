package com.copmap.controller;

import com.copmap.model.Alert;
import com.copmap.service.AlertService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/alerts")
@RequiredArgsConstructor
public class AlertController {

    private final AlertService alertService;

    @GetMapping("/{patrolId}")
    public ResponseEntity<List<Alert>> getAlertsForPatrol(@PathVariable Long patrolId) {
        return ResponseEntity.ok(alertService.getAlertsForPatrol(patrolId));
    }
}
