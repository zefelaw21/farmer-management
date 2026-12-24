package com.farmermanagement.land.repository;

import com.farmermanagement.land.entity.LandDocument;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface LandDocumentRepository extends JpaRepository<LandDocument, UUID> {
    List<LandDocument> findByLandPlotId(UUID landPlotId);
}
