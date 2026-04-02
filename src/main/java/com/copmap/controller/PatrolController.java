package com.copmap.controller;

import com.copmap.dto.AssignOfficerRequest;
import com.copmap.dto.PatrolRequest;
import com.copmap.dto.PatrolResponse;
import com.copmap.service.PatrolService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/patrols")
@RequiredArgsConstructor
public class PatrolController {

    private final PatrolService patrolService;

    @PostMapping
    public ResponseEntity<PatrolResponse> createPatrol(@Valid @RequestBody PatrolRequest request) {
        // Typically secured by role logic (e.g. only STATION_OFFICER creates)
        return new ResponseEntity<>(patrolService.createPatrol(request), HttpStatus.CREATED);
    }

    @GetMapping
    public ResponseEntity<List<PatrolResponse>> getAllPatrols() {
        return ResponseEntity.ok(patrolService.getAllPatrols());
    }

    @GetMapping("/{id}")
    public ResponseEntity<PatrolResponse> getPatrol(@PathVariable Long id) {
        return ResponseEntity.ok(patrolService.getPatrol(id));
    }

    @PostMapping("/{id}/assign")
    public ResponseEntity<PatrolResponse> assignOfficers(@PathVariable Long id, @Valid @RequestBody AssignOfficerRequest request) {
        return ResponseEntity.ok(patrolService.assignOfficers(id, request));
    }

    @PostMapping("/{id}/start")
    public ResponseEntity<PatrolResponse> startPatrol(@PathVariable Long id) {
        return ResponseEntity.ok(patrolService.startPatrol(id));
    }


    @PostMapping("/{id}/end")
    public ResponseEntity<PatrolResponse> endPatrol(@PathVariable Long id) {
        return ResponseEntity.ok(patrolService.endPatrol(id));
    }
}
