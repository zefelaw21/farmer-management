package com.farmermanagement.beekeeping.repository;

import com.farmermanagement.beekeeping.entity.BeehiveEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface BeehiveEventRepository extends JpaRepository<BeehiveEvent, UUID> {
    List<BeehiveEvent> findByBeehiveId(UUID beehiveId);
}
