package com.farmermanagement.land.entity;

import com.farmermanagement.farmer.entity.Farmer;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "land_plots")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LandPlot {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "farmer_id", nullable = false, foreignKey = @ForeignKey(name = "fk_land_plots_farmer"))
    private Farmer farmer;

    @Column(name = "land_name", length = 120)
    private String landName;

    @Column(name = "area_size", precision = 15, scale = 2, nullable = false)
    private BigDecimal areaSize;

    @Column(name = "area_unit", length = 30, nullable = false)
    private String areaUnit;

    @Column(name = "latitude", precision = 10, scale = 7)
    private BigDecimal latitude;

    @Column(name = "longitude", precision = 10, scale = 7)
    private BigDecimal longitude;

    @Column(name = "location_description", columnDefinition = "TEXT")
    private String locationDescription;

    @Column(name = "ownership_type", length = 50)
    private String ownershipType;

    @Column(name = "current_status", length = 50)
    private String currentStatus;

    @Column(name = "photo_url", length = 500)
    private String photoUrl;

    @Column(name = "is_removed")
    private Boolean isRemoved;

    @Column(name = "removal_reason", length = 500)
    private String removalReason;

    @Column(name = "removed_at")
    private LocalDateTime removedAt;

    @CreationTimestamp
    @Column(name = "registered_at", updatable = false)
    private LocalDateTime registeredAt;
}
