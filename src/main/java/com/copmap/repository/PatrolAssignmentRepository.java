package com.copmap.repository;

import com.copmap.model.PatrolAssignment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PatrolAssignmentRepository extends JpaRepository<PatrolAssignment, Long> {
    List<PatrolAssignment> findByPatrolId(Long patrolId);
    List<PatrolAssignment> findByOfficerId(Long officerId);
    boolean existsByPatrolIdAndOfficerId(Long patrolId, Long officerId);
}
