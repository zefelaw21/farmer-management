package com.farmermanagement.transfer.repository;

import com.farmermanagement.transfer.entity.FarmerTransfer;
import com.farmermanagement.transfer.entity.TransferStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface FarmerTransferRepository extends JpaRepository<FarmerTransfer, UUID> {
    List<FarmerTransfer> findByFarmerIdOrderByRequestDateDesc(UUID farmerId);
    List<FarmerTransfer> findByNewKebeleIdAndStatus(UUID newKebeleId, TransferStatus status);
    List<FarmerTransfer> findByOldKebeleIdAndStatus(UUID oldKebeleId, TransferStatus status);
    boolean existsByFarmerIdAndStatus(UUID farmerId, TransferStatus status);
}
