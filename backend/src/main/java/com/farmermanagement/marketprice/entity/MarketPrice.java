package com.farmermanagement.marketprice.entity;

import com.farmermanagement.location.entity.Region;
import com.farmermanagement.location.entity.Woreda;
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
import org.hibernate.annotations.UpdateTimestamp;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "market_prices")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MarketPrice {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @Column(name = "item_name", length = 120, nullable = false)
    private String itemName;

    @Column(name = "category", length = 80)
    private String category;

    @Column(name = "unit", length = 30, nullable = false)
    private String unit;

    @Column(name = "price", precision = 15, scale = 2, nullable = false)
    private BigDecimal price;

    @Column(name = "currency", length = 10, nullable = false, columnDefinition = "VARCHAR(10) DEFAULT 'ETB'")
    private String currency;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "region_id", foreignKey = @ForeignKey(name = "fk_market_prices_region"))
    private Region region;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "woreda_id", foreignKey = @ForeignKey(name = "fk_market_prices_woreda"))
    private Woreda woreda;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "updated_by", foreignKey = @ForeignKey(name = "fk_market_prices_updated_by"))
    private User updatedBy;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    void prePersist() {
        if (currency == null || currency.isBlank()) {
            currency = "ETB";
        }
    }
}
