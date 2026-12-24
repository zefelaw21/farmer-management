package com.farmermanagement.location.repository;

import com.farmermanagement.location.entity.DaAssignment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DaAssignmentRepository extends JpaRepository<DaAssignment, UUID> {
    Optional<DaAssignment> findByKebeleIdAndIsCurrentTrue(UUID kebeleId);
    Optional<DaAssignment> findByDaUserIdAndIsCurrentTrue(UUID daUserId);
    List<DaAssignment> findByKebeleIdOrderByStartDateDesc(UUID kebeleId);
}
