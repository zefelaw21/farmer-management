package com.farmermanagement.livestock.entity;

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
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "livestock_events")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LivestockEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "livestock_id", nullable = false, foreignKey = @ForeignKey(name = "fk_livestock_events_livestock"))
    private Livestock livestock;

    @Column(name = "event_type", length = 50, nullable = false)
    private String eventType;

    @Column(name = "quantity", nullable = false)
    private Long quantity;

    @Column(name = "event_date", nullable = false)
    private LocalDate eventDate;

    @Column(name = "unit_value", precision = 15, scale = 2)
    private BigDecimal unitValue;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "recorded_by", foreignKey = @ForeignKey(name = "fk_livestock_events_recorded_by"))
    private User recordedBy;
}
