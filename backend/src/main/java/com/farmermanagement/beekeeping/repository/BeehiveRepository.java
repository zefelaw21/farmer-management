package com.farmermanagement.beekeeping.repository;

import com.farmermanagement.beekeeping.entity.Beehive;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface BeehiveRepository extends JpaRepository<Beehive, UUID> {
    List<Beehive> findByFarmerId(UUID farmerId);
}
