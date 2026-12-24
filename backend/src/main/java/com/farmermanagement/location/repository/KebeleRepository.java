package com.farmermanagement.location.repository;

import com.farmermanagement.location.entity.Kebele;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface KebeleRepository extends JpaRepository<Kebele, UUID> {
    Optional<Kebele> findByKebeleCode(String kebeleCode);
    List<Kebele> findByWoredaId(UUID woredaId);
    Optional<Kebele> findByCurrentDaUserId(UUID daUserId);
}
