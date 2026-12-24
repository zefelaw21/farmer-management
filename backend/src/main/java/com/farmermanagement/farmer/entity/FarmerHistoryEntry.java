package com.farmermanagement.farmer.entity;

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
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "farmer_property_history")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FarmerHistoryEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "farmer_id", nullable = false, foreignKey = @ForeignKey(name = "fk_farmer_history_farmer"))
    private Farmer farmer;

    @Column(name = "category", length = 50, nullable = false)
    private String category;

    @Column(name = "entity_id")
    private UUID entityId;

    @Column(name = "item_label", length = 250, nullable = false)
    private String itemLabel;

    @Column(name = "event_type", length = 60, nullable = false)
    private String eventType;

    @Column(name = "reason", columnDefinition = "TEXT")
    private String reason;

    @Column(name = "event_date")
    private LocalDate eventDate;

    @Column(name = "old_summary", length = 500)
    private String oldSummary;

    @Column(name = "new_summary", length = 500)
    private String newSummary;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "recorded_by", foreignKey = @ForeignKey(name = "fk_farmer_history_user"))
    private User recordedBy;

    @CreationTimestamp
    @Column(name = "recorded_at", updatable = false)
    private LocalDateTime recordedAt;
}
