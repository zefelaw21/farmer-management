package com.farmermanagement.farmer.repository;

import com.farmermanagement.farmer.entity.FarmerIdentifier;
import com.farmermanagement.farmer.entity.FarmerIdentifierStatus;
import com.farmermanagement.location.entity.Kebele;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FarmerIdentifierRepository extends JpaRepository<FarmerIdentifier, UUID> {
    Optional<FarmerIdentifier> findByFarmerCode(String farmerCode);
    Optional<FarmerIdentifier> findByFarmerIdAndIsCurrentTrue(UUID farmerId);
    List<FarmerIdentifier> findByFarmerIdOrderByIssuedAtDesc(UUID farmerId);
    List<FarmerIdentifier> findByKebeleIdAndStatus(UUID kebeleId, FarmerIdentifierStatus status);

    @Query("SELECT COALESCE(MAX(fi.sequenceNumber), 0) FROM FarmerIdentifier fi WHERE fi.kebele.id = :kebeleId")
    Long findMaxSequenceNumberByKebeleId(@Param("kebeleId") UUID kebeleId);
}
