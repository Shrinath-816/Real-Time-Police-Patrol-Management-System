package com.copmap.repository;

import com.copmap.model.Patrol;
import com.copmap.model.PatrolStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PatrolRepository extends JpaRepository<Patrol, Long> {
    List<Patrol> findByStatus(PatrolStatus status);
}
