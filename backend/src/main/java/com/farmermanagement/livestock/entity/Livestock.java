package com.farmermanagement.livestock.entity;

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
@Table(name = "livestock")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Livestock {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "farmer_id", nullable = false, foreignKey = @ForeignKey(name = "fk_livestock_farmer"))
    private Farmer farmer;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "livestock_type_id", nullable = false, foreignKey = @ForeignKey(name = "fk_livestock_type"))
    private LivestockType livestockType;

    @Column(name = "breed", length = 100)
    private String breed;

    @Column(name = "purpose", length = 80)
    private String purpose;

    @Column(name = "quantity", nullable = false)
    private Long quantity;

    @Column(name = "condition", length = 50)
    private String condition;

    @Column(name = "unit_value", precision = 15, scale = 2)
    private BigDecimal unitValue;

    @Column(name = "total_value", precision = 15, scale = 2)
    private BigDecimal totalValue;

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
