package com.farmermanagement.collateral.entity;

import com.farmermanagement.user.entity.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "collateral_value_history")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CollateralValueHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "collateral_asset_id", nullable = false, foreignKey = @ForeignKey(name = "fk_collateral_value_history_asset"))
    private CollateralAsset collateralAsset;

    @Column(name = "old_value", precision = 15, scale = 2)
    private BigDecimal oldValue;

    @Column(name = "new_value", precision = 15, scale = 2, nullable = false)
    private BigDecimal newValue;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "changed_by", foreignKey = @ForeignKey(name = "fk_collateral_value_history_changed_by"))
    private User changedBy;

    @Column(name = "change_date", nullable = false)
    private LocalDateTime changeDate;

    @Column(name = "reason", columnDefinition = "TEXT")
    private String reason;

    @PrePersist
    void prePersist() {
        if (changeDate == null) {
            changeDate = LocalDateTime.now();
        }
    }
}
