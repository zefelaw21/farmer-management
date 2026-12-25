package com.farmermanagement.farmer.repository;

import com.farmermanagement.farmer.entity.Farmer;
import com.farmermanagement.farmer.entity.FarmerStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FarmerRepository extends JpaRepository<Farmer, UUID> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT f FROM Farmer f WHERE f.id = :id")
    Optional<Farmer> findByIdForUpdate(@Param("id") UUID id);

    List<Farmer> findByCurrentKebeleIdAndStatus(UUID kebeleId, FarmerStatus status);
    List<Farmer> findByStatus(FarmerStatus status);
}
