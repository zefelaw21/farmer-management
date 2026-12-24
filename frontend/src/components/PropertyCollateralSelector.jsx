import { getPropertyKey } from '../utils/collateralUtils';
import { ImageThumb } from './ImageField';
import { StatusBadge } from './CommonUi';

export function PropertyCollateralSelector({ properties, selectedValues, onToggle, onValueChange }) {
  if (!properties || properties.length === 0) {
    return (
      <div style={{ fontSize: 13, color: 'var(--text-muted)' }}>
        No farmer property assets found (land, livestock, beehives, houses, or other assets).
      </div>
    );
  }

  return (
    <div style={{ display: 'grid', gap: 8, maxHeight: 240, overflowY: 'auto', paddingRight: 2 }}>
      {properties.map((item) => {
        const key = getPropertyKey(item);
        const isLocked = item.status === 'LOCKED';
        const isSelected = !isLocked && Object.prototype.hasOwnProperty.call(selectedValues, key);
        const displayVal = item.currentValue ?? item.estimatedValue;

        return (
          <div
            key={key}
            style={{
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'space-between',
              gap: 10,
              flexWrap: 'wrap',
              padding: '8px 10px',
              borderRadius: 10,
              border: '1px solid var(--border-color)',
              background: isSelected ? 'var(--brand-50)' : 'var(--bg-subtle)',
              opacity: isLocked ? 0.72 : 1,
            }}
          >
            <label style={{ display: 'flex', alignItems: 'center', gap: 9, flex: '1 1 220px', minWidth: 0, cursor: isLocked ? 'not-allowed' : 'pointer' }}>
              <input
                type="checkbox"
                disabled={isLocked}
                checked={isSelected}
                onChange={() => onToggle(item)}
              />
              {item.photoUrl && <ImageThumb src={item.photoUrl} alt={item.label || item.assetType} size={32} />}
              <div style={{ minWidth: 0 }}>
                <div style={{ display: 'flex', alignItems: 'center', gap: 6, flexWrap: 'wrap' }}>
                  <StatusBadge value={item.assetType} />
                  <strong style={{ fontSize: 13 }}>{item.label}</strong>
                </div>
                <div style={{ fontSize: 12, color: 'var(--text-secondary)', marginTop: 2 }}>
                  Est. Value: {displayVal != null ? `${Number(displayVal).toLocaleString()} ETB` : 'Not set — enter value when selected'}
                </div>
              </div>
            </label>

            <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
              {isSelected && (
                <input
                  type="number"
                  step="0.01"
                  min="0.01"
                  className="form-input"
                  style={{ width: 125, padding: '5px 8px', fontSize: 12.5 }}
                  placeholder="Value (ETB)"
                  aria-label={`Collateral value for ${item.label}`}
                  value={selectedValues[key] ?? ''}
                  onChange={(e) => onValueChange(key, e.target.value)}
                  required
                />
              )}
              <StatusBadge value={item.status} />
            </div>
          </div>
        );
      })}
    </div>
  );
}
