package com.farmermanagement.land.repository;

import com.farmermanagement.land.entity.LandPlot;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface LandPlotRepository extends JpaRepository<LandPlot, UUID> {
    List<LandPlot> findByFarmerId(UUID farmerId);
}
