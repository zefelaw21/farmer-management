package com.farmermanagement.transfer.entity;

import com.farmermanagement.farmer.entity.Farmer;
import com.farmermanagement.location.entity.Kebele;
import com.farmermanagement.user.entity.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "farmer_transfers")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FarmerTransfer {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "farmer_id", nullable = false, foreignKey = @ForeignKey(name = "fk_farmer_transfers_farmer"))
    private Farmer farmer;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "old_kebele_id", nullable = false, foreignKey = @ForeignKey(name = "fk_farmer_transfers_old_kebele"))
    private Kebele oldKebele;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "new_kebele_id", nullable = false, foreignKey = @ForeignKey(name = "fk_farmer_transfers_new_kebele"))
    private Kebele newKebele;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "old_da_id", foreignKey = @ForeignKey(name = "fk_farmer_transfers_old_da"))
    private User oldDa;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "new_da_id", foreignKey = @ForeignKey(name = "fk_farmer_transfers_new_da"))
    private User newDa;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "requested_by", foreignKey = @ForeignKey(name = "fk_farmer_transfers_requested_by"))
    private User requestedBy;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "approved_by", foreignKey = @ForeignKey(name = "fk_farmer_transfers_approved_by"))
    private User approvedBy;

    @Column(name = "request_date", nullable = false)
    private LocalDateTime requestDate;

    @Column(name = "approval_date")
    private LocalDateTime approvalDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", length = 30, nullable = false)
    private TransferStatus status;

    @Column(name = "reason", columnDefinition = "TEXT")
    private String reason;

    @PrePersist
    void prePersist() {
        if (status == null) {
            status = TransferStatus.PENDING;
        }
        if (requestDate == null) {
            requestDate = LocalDateTime.now();
        }
    }
}
