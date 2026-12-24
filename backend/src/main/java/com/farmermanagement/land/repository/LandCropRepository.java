package com.farmermanagement.land.repository;

import com.farmermanagement.land.entity.LandCrop;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface LandCropRepository extends JpaRepository<LandCrop, UUID> {
    List<LandCrop> findByLandPlotId(UUID landPlotId);
}
