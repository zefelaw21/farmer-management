package com.farmermanagement.collateral.entity;

import com.farmermanagement.asset.entity.OtherAsset;
import com.farmermanagement.beekeeping.entity.Beehive;
import com.farmermanagement.farmer.entity.Farmer;
import com.farmermanagement.farmer.entity.FarmerHouse;
import com.farmermanagement.land.entity.LandPlot;
import com.farmermanagement.livestock.entity.Livestock;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CollateralAssetValidationTest {

    @Test
    void acceptsMatchingSingleUnderlyingAsset() {
        CollateralAsset asset = CollateralAsset.builder()
                .farmer(Farmer.builder().build())
                .assetType(CollateralAssetType.LAND)
                .landPlot(LandPlot.builder().build())
                .build();

        assertDoesNotThrow(asset::prePersist);
        assertEquals(CollateralStatus.FREE, asset.getStatus());
    }

    @Test
    void rejectsMultipleUnderlyingAssets() {
        CollateralAsset asset = CollateralAsset.builder()
                .farmer(Farmer.builder().build())
                .assetType(CollateralAssetType.LAND)
                .landPlot(LandPlot.builder().build())
                .livestock(Livestock.builder().build())
                .build();

        assertThrows(IllegalStateException.class, asset::prePersist);
    }

    @Test
    void acceptsHouseAsSingleUnderlyingAsset() {
        CollateralAsset asset = CollateralAsset.builder()
                .farmer(Farmer.builder().build())
                .assetType(CollateralAssetType.HOUSE)
                .house(FarmerHouse.builder().houseType("Iron Roof").build())
                .build();

        assertDoesNotThrow(asset::prePersist);
        assertEquals(CollateralStatus.FREE, asset.getStatus());
    }

    @Test
    void rejectsMismatchedAssetTypeAndReference() {
        CollateralAsset asset = CollateralAsset.builder()
                .farmer(Farmer.builder().build())
                .assetType(CollateralAssetType.BEEHIVE)
                .otherAsset(OtherAsset.builder().build())
                .build();

        assertThrows(IllegalStateException.class, asset::preUpdate);
    }
}
