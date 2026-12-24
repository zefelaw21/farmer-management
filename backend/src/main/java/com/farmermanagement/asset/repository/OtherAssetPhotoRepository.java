package com.farmermanagement.asset.repository;

import com.farmermanagement.asset.entity.OtherAssetPhoto;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface OtherAssetPhotoRepository extends JpaRepository<OtherAssetPhoto, UUID> {
    List<OtherAssetPhoto> findByOtherAssetId(UUID otherAssetId);
}
