package com.farmermanagement.transfer.repository;

import com.farmermanagement.transfer.entity.FarmerTransfer;
import com.farmermanagement.transfer.entity.TransferStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FarmerTransferRepository extends JpaRepository<FarmerTransfer, UUID> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT t FROM FarmerTransfer t WHERE t.id = :id")
    Optional<FarmerTransfer> findByIdForUpdate(@Param("id") UUID id);

    List<FarmerTransfer> findByFarmerIdOrderByRequestDateDesc(UUID farmerId);
    List<FarmerTransfer> findByNewKebeleIdAndStatus(UUID newKebeleId, TransferStatus status);
    List<FarmerTransfer> findByOldKebeleIdAndStatus(UUID oldKebeleId, TransferStatus status);
    boolean existsByFarmerIdAndStatus(UUID farmerId, TransferStatus status);
}
