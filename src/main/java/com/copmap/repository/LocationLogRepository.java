package com.copmap.repository;

import com.copmap.model.LocationLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface LocationLogRepository extends JpaRepository<LocationLog, Long> {
    List<LocationLog> findByPatrolIdOrderByTimestampDesc(Long patrolId);
}
