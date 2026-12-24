package com.farmermanagement.transfer.dto;

import com.farmermanagement.transfer.entity.TransferStatus;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;
import java.util.UUID;

public final class TransferDtos {

    private TransferDtos() {
    }

    public record RequestTransferRequest(
            @NotNull UUID farmerId,
            @NotNull UUID newKebeleId,
            String reason
    ) {
    }

    public record TransferResponse(
            UUID id,
            UUID farmerId,
            UUID oldKebeleId,
            UUID newKebeleId,
            UUID oldDaId,
            UUID newDaId,
            UUID requestedBy,
            UUID approvedBy,
            LocalDateTime requestDate,
            LocalDateTime approvalDate,
            TransferStatus status,
            String reason,
            String newFarmerCode
    ) {
    }
}
