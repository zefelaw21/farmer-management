package com.farmermanagement.farmer.entity;

import com.farmermanagement.location.entity.Kebele;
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
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(
        name = "farmer_identifiers",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_farmer_identifiers_kebele_sequence",
                columnNames = {"kebele_id", "sequence_number"}
        )
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FarmerIdentifier {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "farmer_id", nullable = false, foreignKey = @ForeignKey(name = "fk_farmer_identifiers_farmer"))
    private Farmer farmer;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "kebele_id", nullable = false, foreignKey = @ForeignKey(name = "fk_farmer_identifiers_kebele"))
    private Kebele kebele;

    @Column(name = "sequence_number", nullable = false)
    private Long sequenceNumber;

    @Column(name = "farmer_code", length = 150, nullable = false, unique = true)
    private String farmerCode;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", length = 30, nullable = false)
    private FarmerIdentifierStatus status;

    @Column(name = "issued_at", nullable = false)
    private LocalDateTime issuedAt;

    @Column(name = "ended_at")
    private LocalDateTime endedAt;

    @Column(name = "is_current", nullable = false)
    private Boolean isCurrent;

    @PrePersist
    void prePersist() {
        if (status == null) {
            status = FarmerIdentifierStatus.ACTIVE;
        }
        if (isCurrent == null) {
            isCurrent = Boolean.TRUE;
        }
        if (issuedAt == null) {
            issuedAt = LocalDateTime.now();
        }
    }
}
