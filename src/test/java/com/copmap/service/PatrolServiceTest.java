package com.copmap.service;

import com.copmap.dto.PatrolRequest;
import com.copmap.dto.PatrolResponse;
import com.copmap.model.Patrol;
import com.copmap.model.PatrolStatus;
import com.copmap.repository.PatrolAssignmentRepository;
import com.copmap.repository.PatrolRepository;
import com.copmap.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class PatrolServiceTest {

    @Mock
    private PatrolRepository patrolRepository;

    @Mock
    private PatrolAssignmentRepository assignmentRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private PatrolService patrolService;

    private Patrol patrol;

    @BeforeEach
    void setUp() {
        patrol = Patrol.builder()
                .id(1L)
                .title("Night Shift Alpha")
                .area("Downtown Sector 4")
                .status(PatrolStatus.PLANNED)
                .build();
    }

    @Test
    void testCreatePatrol() {
        PatrolRequest request = new PatrolRequest();
        request.setTitle("Night Shift Alpha");
        request.setArea("Downtown Sector 4");

        when(patrolRepository.save(any(Patrol.class))).thenReturn(patrol);
        when(assignmentRepository.findByPatrolId(1L)).thenReturn(Collections.emptyList());

        PatrolResponse response = patrolService.createPatrol(request);

        assertNotNull(response);
        assertEquals("Night Shift Alpha", response.getTitle());
        assertEquals("Downtown Sector 4", response.getArea());
        assertEquals(PatrolStatus.PLANNED, response.getStatus());

        verify(patrolRepository, times(1)).save(any(Patrol.class));
    }

    @Test
    void testStartPatrol() {
        when(patrolRepository.findById(1L)).thenReturn(Optional.of(patrol));
        when(patrolRepository.save(any(Patrol.class))).thenReturn(patrol);
        when(assignmentRepository.findByPatrolId(1L)).thenReturn(Collections.emptyList());

        PatrolResponse response = patrolService.startPatrol(1L);

        assertNotNull(response);
        assertEquals(PatrolStatus.ACTIVE, response.getStatus());
        assertNotNull(response.getStartTime());

        verify(patrolRepository, times(1)).save(patrol);
    }
}
