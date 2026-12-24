package com.farmermanagement.marketprice.entity;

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
import org.hibernate.annotations.CreationTimestamp;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "price_suggestions")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PriceSuggestion {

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

    @Column(name = "suggested_price", precision = 15, scale = 2, nullable = false)
    private BigDecimal suggestedPrice;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "suggested_by", foreignKey = @ForeignKey(name = "fk_price_suggestions_suggested_by"))
    private User suggestedBy;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "kebele_id", foreignKey = @ForeignKey(name = "fk_price_suggestions_kebele"))
    private Kebele kebele;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", length = 30, nullable = false)
    private PriceSuggestionStatus status;

    @Column(name = "admin_comment", columnDefinition = "TEXT")
    private String adminComment;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reviewed_by", foreignKey = @ForeignKey(name = "fk_price_suggestions_reviewed_by"))
    private User reviewedBy;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "reviewed_at")
    private LocalDateTime reviewedAt;

    @PrePersist
    void prePersist() {
        if (status == null) {
            status = PriceSuggestionStatus.PENDING;
        }
    }
}
