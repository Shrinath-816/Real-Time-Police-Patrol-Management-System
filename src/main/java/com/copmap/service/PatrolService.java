package com.copmap.service;

import com.copmap.dto.AssignOfficerRequest;
import com.copmap.dto.PatrolRequest;
import com.copmap.dto.PatrolResponse;
import com.copmap.model.Patrol;
import com.copmap.model.PatrolAssignment;
import com.copmap.model.PatrolStatus;
import com.copmap.model.Role;
import com.copmap.model.User;
import com.copmap.repository.PatrolAssignmentRepository;
import com.copmap.repository.PatrolRepository;
import com.copmap.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PatrolService {

    private final PatrolRepository patrolRepository;
    private final PatrolAssignmentRepository assignmentRepository;
    private final UserRepository userRepository;

    @Transactional
    public PatrolResponse createPatrol(PatrolRequest request) {
        Patrol patrol = Patrol.builder()
                .title(request.getTitle())
                .area(request.getArea())
                .status(PatrolStatus.PLANNED)
                .startTime(null)
                .endTime(null)
                .build();
        patrol = patrolRepository.save(patrol);
        return mapToResponse(patrol);
    }

    @Transactional
    public PatrolResponse assignOfficers(Long patrolId, AssignOfficerRequest request) {
        Patrol patrol = patrolRepository.findById(patrolId)
                .orElseThrow(() -> new IllegalArgumentException("Patrol not found with ID: " + patrolId));
        System.out.println("Incoming IDs: " + request.getOfficerIds());
        System.out.println("All users in DB: " + userRepository.findAll());
        if (patrol.getStatus() != PatrolStatus.PLANNED) {
            throw new IllegalStateException(
                    "Officers can only be assigned to patrols in PLANNED status. Current status: "
                            + patrol.getStatus());
        }

        for (Long officerId : request.getOfficerIds()) {
            User officer = userRepository.findById(officerId)
                    .orElseThrow(() -> new IllegalArgumentException("Officer not found with ID: " + officerId));

            if (officer.getRole() != Role.FIELD_OFFICER) {
                throw new IllegalArgumentException("User with ID " + officerId + " must have FIELD_OFFICER role.");
            }

            if (assignmentRepository.existsByPatrolIdAndOfficerId(patrolId, officerId)) {
                throw new IllegalStateException(
                        "Officer with ID " + officerId + " is already assigned to patrol " + patrolId);
            }

            PatrolAssignment assignment = PatrolAssignment.builder()
                    .patrol(patrol)
                    .officer(officer)
                    .assignedAt(LocalDateTime.now())
                    .build();
            assignmentRepository.save(assignment);
        }
        return getPatrol(patrolId);
    }

    @Transactional
    public PatrolResponse startPatrol(Long id) {
        Patrol patrol = patrolRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Patrol not found with ID: " + id));

        if (patrol.getStatus() == PatrolStatus.ACTIVE) {
            throw new IllegalStateException("Patrol is already ACTIVE.");
        }
        if (patrol.getStatus() == PatrolStatus.COMPLETED) {
            throw new IllegalStateException("Patrol is already COMPLETED and cannot be started.");
        }

        List<PatrolAssignment> assignments = assignmentRepository.findByPatrolId(id);
        if (assignments.isEmpty()) {
            throw new IllegalStateException("Cannot start patrol. At least one FIELD_OFFICER must be assigned.");
        }

        patrol.setStatus(PatrolStatus.ACTIVE);
        patrol.setStartTime(LocalDateTime.now());
        patrolRepository.save(patrol);
        return getPatrol(id);
    }

    @Transactional
    public PatrolResponse endPatrol(Long id) {
        Patrol patrol = patrolRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Patrol not found with ID: " + id));

        if (patrol.getStatus() != PatrolStatus.ACTIVE) {
            throw new IllegalStateException(
                    "Patrol can only be ended if its status is ACTIVE. Current status: " + patrol.getStatus());
        }

        patrol.setStatus(PatrolStatus.COMPLETED);
        patrol.setEndTime(LocalDateTime.now());
        patrolRepository.save(patrol);
        return getPatrol(id);
    }

    @Transactional(readOnly = true)
    public PatrolResponse getPatrol(Long id) {
        Patrol patrol = patrolRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Patrol not found with ID: " + id));
        return mapToResponse(patrol);
    }

    @Transactional(readOnly = true)
    public List<PatrolResponse> getAllPatrols() {
        return patrolRepository.findAll().stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    private PatrolResponse mapToResponse(Patrol patrol) {
        List<PatrolResponse.OfficerDto> officers = assignmentRepository.findByPatrolId(patrol.getId())
                .stream()
                .map(assignment -> {
                    User o = assignment.getOfficer();
                    return new PatrolResponse.OfficerDto(o.getId(), o.getName(), o.getEmail());
                })
                .collect(Collectors.toList());

        return PatrolResponse.builder()
                .id(patrol.getId())
                .title(patrol.getTitle())
                .area(patrol.getArea())
                .status(patrol.getStatus())
                .startTime(patrol.getStartTime())
                .endTime(patrol.getEndTime())
                .assignedOfficers(officers)
                .build();
    }
}
