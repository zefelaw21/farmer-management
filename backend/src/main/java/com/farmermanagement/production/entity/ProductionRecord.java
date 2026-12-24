package com.farmermanagement.production.entity;

import com.farmermanagement.beekeeping.entity.Beehive;
import com.farmermanagement.farmer.entity.Farmer;
import com.farmermanagement.land.entity.LandPlot;
import com.farmermanagement.livestock.entity.Livestock;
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
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "production_records")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProductionRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "farmer_id", nullable = false, foreignKey = @ForeignKey(name = "fk_production_records_farmer"))
    private Farmer farmer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "land_plot_id", foreignKey = @ForeignKey(name = "fk_production_records_land_plot"))
    private LandPlot landPlot;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "livestock_id", foreignKey = @ForeignKey(name = "fk_production_records_livestock"))
    private Livestock livestock;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "beehive_id", foreignKey = @ForeignKey(name = "fk_production_records_beehive"))
    private Beehive beehive;

    @Column(name = "product_name", length = 120, nullable = false)
    private String productName;

    @Column(name = "production_type", length = 80)
    private String productionType;

    @Column(name = "quantity", precision = 15, scale = 2, nullable = false)
    private BigDecimal quantity;

    @Column(name = "unit", length = 30, nullable = false)
    private String unit;

    @Column(name = "production_date", nullable = false)
    private LocalDate productionDate;

    @Column(name = "season", length = 50)
    private String season;

    @Column(name = "total_cost", precision = 15, scale = 2)
    private BigDecimal totalCost;

    @Column(name = "total_revenue", precision = 15, scale = 2)
    private BigDecimal totalRevenue;

    @Column(name = "profit", precision = 15, scale = 2)
    private BigDecimal profit;

    @Column(name = "photo_url", length = 500)
    private String photoUrl;

    @Column(name = "is_removed")
    private Boolean isRemoved;

    @Column(name = "removal_reason", length = 500)
    private String removalReason;

    @Column(name = "removed_at")
    private LocalDateTime removedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "recorded_by", foreignKey = @ForeignKey(name = "fk_production_records_recorded_by"))
    private User recordedBy;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
}
