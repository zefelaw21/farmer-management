package com.farmermanagement.livestock.repository;

import com.farmermanagement.livestock.entity.LivestockEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface LivestockEventRepository extends JpaRepository<LivestockEvent, UUID> {
    List<LivestockEvent> findByLivestockId(UUID livestockId);
}
