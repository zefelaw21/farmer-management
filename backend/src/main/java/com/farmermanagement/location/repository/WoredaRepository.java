package com.farmermanagement.location.repository;

import com.farmermanagement.location.entity.Woreda;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface WoredaRepository extends JpaRepository<Woreda, UUID> {
    List<Woreda> findByZoneId(UUID zoneId);
}
