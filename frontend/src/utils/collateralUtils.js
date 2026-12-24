export function getPropertyKey(item) {
  return item.collateralAssetId || `${item.assetType}:${item.sourceAssetId}`;
}

export function buildCollateralLocks(properties, selectedValues) {
  return (properties || [])
    .filter((item) => item.status !== 'LOCKED' && Object.prototype.hasOwnProperty.call(selectedValues, getPropertyKey(item)))
    .map((item) => {
      const key = getPropertyKey(item);
      const rawVal = selectedValues[key];
      const numericVal = rawVal !== '' && rawVal != null ? Number(rawVal) : null;
      if (item.collateralAssetId) {
        return {
          collateralAssetId: item.collateralAssetId,
          ...(numericVal && numericVal > 0 ? { lockedValue: numericVal } : {}),
        };
      }
      return {
        assetType: item.assetType,
        sourceAssetId: item.sourceAssetId,
        ...(numericVal && numericVal > 0 ? { lockedValue: numericVal } : {}),
      };
    });
}
