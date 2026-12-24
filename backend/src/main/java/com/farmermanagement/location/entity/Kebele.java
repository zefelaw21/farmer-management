package com.farmermanagement.location.entity;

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
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "kebeles")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Kebele {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @Column(name = "name", length = 120, nullable = false)
    private String name;

    @Column(name = "kebele_code", length = 50, nullable = false, unique = true)
    private String kebeleCode;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "woreda_id", nullable = false, foreignKey = @ForeignKey(name = "fk_kebeles_woreda"))
    private Woreda woreda;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "current_da_user_id", foreignKey = @ForeignKey(name = "fk_kebeles_current_da_user"))
    private User currentDaUser;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
}
