package com.farmermanagement.collateral.entity;

import com.farmermanagement.asset.entity.OtherAsset;
import com.farmermanagement.beekeeping.entity.Beehive;
import com.farmermanagement.farmer.entity.Farmer;
import com.farmermanagement.farmer.entity.FarmerHouse;
import com.farmermanagement.land.entity.LandPlot;
import com.farmermanagement.livestock.entity.Livestock;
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
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "collateral_assets")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CollateralAsset {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "farmer_id", nullable = false, foreignKey = @ForeignKey(name = "fk_collateral_assets_farmer"))
    private Farmer farmer;

    @Enumerated(EnumType.STRING)
    @Column(name = "asset_type", length = 30, nullable = false)
    private CollateralAssetType assetType;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "land_plot_id", unique = true, foreignKey = @ForeignKey(name = "fk_collateral_assets_land_plot"))
    private LandPlot landPlot;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "livestock_id", unique = true, foreignKey = @ForeignKey(name = "fk_collateral_assets_livestock"))
    private Livestock livestock;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "beehive_id", unique = true, foreignKey = @ForeignKey(name = "fk_collateral_assets_beehive"))
    private Beehive beehive;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "other_asset_id", unique = true, foreignKey = @ForeignKey(name = "fk_collateral_assets_other_asset"))
    private OtherAsset otherAsset;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "house_id", unique = true, foreignKey = @ForeignKey(name = "fk_collateral_assets_house"))
    private FarmerHouse house;

    @Column(name = "estimated_value", precision = 15, scale = 2)
    private BigDecimal estimatedValue;

    @Column(name = "current_value", precision = 15, scale = 2)
    private BigDecimal currentValue;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", length = 20, nullable = false)
    private CollateralStatus status;

    @Column(name = "photo_url", length = 500)
    private String photoUrl;

    @Column(name = "is_removed")
    private Boolean isRemoved;

    @Version
    @Column(name = "version")
    private Long version;

    @Column(name = "removal_reason", length = 500)
    private String removalReason;

    @Column(name = "removed_at")
    private LocalDateTime removedAt;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    void prePersist() {
        if (status == null) {
            status = CollateralStatus.FREE;
        }
        validateAssetReference();
    }

    @PreUpdate
    void preUpdate() {
        validateAssetReference();
    }

    private void validateAssetReference() {
        if (assetType == null) {
            throw new IllegalStateException("Collateral assetType must not be null");
        }
        int linkedCount = (landPlot != null ? 1 : 0)
                + (livestock != null ? 1 : 0)
                + (beehive != null ? 1 : 0)
                + (house != null ? 1 : 0)
                + (otherAsset != null ? 1 : 0);
        if (linkedCount != 1) {
            throw new IllegalStateException("CollateralAsset must reference exactly one underlying asset");
        }
        boolean matchesType = switch (assetType) {
            case LAND -> landPlot != null;
            case LIVESTOCK -> livestock != null;
            case BEEHIVE -> beehive != null;
            case HOUSE -> house != null;
            case OTHER -> otherAsset != null;
        };
        if (!matchesType) {
            throw new IllegalStateException("CollateralAsset assetType does not match the linked asset record");
        }
    }
}
