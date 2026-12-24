import { useMemo, useState } from 'react';
import { collateralApi, livestockApi } from '../services/api';
import { useLanguage, useOffline, useToast } from '../hooks/useApp';
import { ErrorAlert, FilterBar, FormField, StatusBadge } from './CommonUi';
import { DataTable } from './DataTable';
import { Modal } from './Modal';
import { SearchableSelect } from './SearchableSelect';
import { matchesQuery } from '../utils/filterUtils';

const TODAY = () => new Date().toISOString().slice(0, 10);

export function LandCropsModal({ state, onClose, onRefresh }) {
  const { queueOrSend } = useOffline();
  const toast = useToast();
  const [form, setForm] = useState({ cropName: '', season: 'Meher 2026', startDate: '', endDate: '' });
  const [error, setError] = useState(null);

  if (!state.open || !state.plot) return null;

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError(null);
    try {
      const res = await queueOrSend({
        operationType: 'CREATE',
        entityName: 'land_crops',
        endpoint: `/api/land-plots/${state.plot.id}/crops`,
        payload: {
          cropName: form.cropName,
          season: form.season || null,
          startDate: form.startDate || null,
          endDate: form.endDate || null,
        },
        summary: `Add crop ${form.cropName} to ${state.plot.landName || 'plot'}`,
        allowOffline: state.canEdit,
      });
      if (!res.queuedOffline) {
        toast.success('Crop added to land plot.');
        await onRefresh(state.plot);
      }
      setForm({ cropName: '', season: 'Meher 2026', startDate: '', endDate: '' });
    } catch (err) {
      setError(err);
    }
  };

  return (
    <Modal open={state.open} title={`Land Crops — ${state.plot.landName || 'Plot'}`} onClose={onClose}>
      <ErrorAlert error={error} onDismiss={() => setError(null)} />
      {state.canEdit && (
        <form onSubmit={handleSubmit} className="form-grid" style={{ marginBottom: 14 }}>
          <FormField label="Crop Name">
            <input className="form-input" value={form.cropName} onChange={(e) => setForm({ ...form, cropName: e.target.value })} required />
          </FormField>
          <FormField label="Season">
            <input className="form-input" value={form.season} onChange={(e) => setForm({ ...form, season: e.target.value })} />
          </FormField>
          <FormField label="Start Date">
            <input className="form-input" type="date" value={form.startDate} onChange={(e) => setForm({ ...form, startDate: e.target.value })} />
          </FormField>
          <FormField label="End Date">
            <input className="form-input" type="date" value={form.endDate} onChange={(e) => setForm({ ...form, endDate: e.target.value })} />
          </FormField>
          <div><button type="submit" className="btn btn-primary btn-sm">+ Add Crop</button></div>
        </form>
      )}
      <DataTable
        rows={state.crops}
        columns={[
          { key: 'cropName', label: 'Crop' },
          { key: 'season', label: 'Season' },
          { key: 'startDate', label: 'Start' },
          { key: 'endDate', label: 'End' },
        ]}
      />
    </Modal>
  );
}

export function LivestockProductsModal({ state, onClose, onRefresh }) {
  const { queueOrSend } = useOffline();
  const toast = useToast();
  const [prodForm, setProdForm] = useState({ productType: 'Milk', quantity: '', unit: 'liter' });
  const [error, setError] = useState(null);

  if (!state.open || !state.livestock) return null;

  const handleAddProduct = async (e) => {
    e.preventDefault();
    setError(null);
    try {
      const res = await queueOrSend({
        operationType: 'CREATE',
        entityName: 'livestock_products',
        endpoint: `/api/livestock/${state.livestock.id}/products`,
        payload: {
          productType: prodForm.productType,
          quantity: Number(prodForm.quantity),
          unit: prodForm.unit || null,
        },
        summary: `Livestock product ${prodForm.productType}`,
        allowOffline: state.canEdit,
      });
      if (!res.queuedOffline) {
        toast.success('Livestock product recorded.');
        await onRefresh(state.livestock);
      }
      setProdForm({ productType: 'Milk', quantity: '', unit: 'liter' });
    } catch (err) {
      setError(err);
    }
  };

  return (
    <Modal open={state.open} title={`Livestock Products — ${state.livestock.livestockTypeName}`} onClose={onClose}>
      <ErrorAlert error={error} onDismiss={() => setError(null)} />
      {state.canEdit && (
        <form onSubmit={handleAddProduct} className="form-grid" style={{ marginBottom: 12 }}>
          <FormField label="Product Type">
            <input className="form-input" value={prodForm.productType} onChange={(e) => setProdForm({ ...prodForm, productType: e.target.value })} required />
          </FormField>
          <FormField label="Quantity">
            <input className="form-input" type="number" step="0.01" value={prodForm.quantity} onChange={(e) => setProdForm({ ...prodForm, quantity: e.target.value })} required />
          </FormField>
          <FormField label="Unit">
            <input className="form-input" value={prodForm.unit} onChange={(e) => setProdForm({ ...prodForm, unit: e.target.value })} />
          </FormField>
          <div style={{ display: 'flex', alignItems: 'flex-end' }}>
            <button type="submit" className="btn btn-primary btn-sm">+ Add Product</button>
          </div>
        </form>
      )}
      <DataTable
        rows={state.products}
        columns={[
          { key: 'productType', label: 'Product' },
          { key: 'quantity', label: 'Qty', numeric: true },
          { key: 'unit', label: 'Unit' },
          { key: 'recordedAt', label: 'Recorded' },
        ]}
      />
    </Modal>
  );
}

export function BeehiveHoneyModal({ state, onClose, onRefresh }) {
  const { queueOrSend } = useOffline();
  const toast = useToast();
  const [honeyForm, setHoneyForm] = useState({ quantity: '', unit: 'kg', productionDate: TODAY(), estimatedValue: '' });
  const [error, setError] = useState(null);

  if (!state.open || !state.beehive) return null;

  const handleAddHoney = async (e) => {
    e.preventDefault();
    setError(null);
    try {
      const res = await queueOrSend({
        operationType: 'CREATE',
        entityName: 'honey_production',
        endpoint: `/api/beehives/${state.beehive.id}/honey-production`,
        payload: {
          quantity: Number(honeyForm.quantity),
          unit: honeyForm.unit || null,
          productionDate: honeyForm.productionDate,
          estimatedValue: honeyForm.estimatedValue ? Number(honeyForm.estimatedValue) : null,
        },
        summary: `Honey production (${honeyForm.quantity} ${honeyForm.unit})`,
        allowOffline: state.canEdit,
      });
      if (!res.queuedOffline) {
        toast.success('Honey production recorded.');
        await onRefresh(state.beehive);
      }
      setHoneyForm({ quantity: '', unit: 'kg', productionDate: TODAY(), estimatedValue: '' });
    } catch (err) {
      setError(err);
    }
  };

  return (
    <Modal open={state.open} title={`Honey Production — ${state.beehive.hiveType || 'Beehive'}`} onClose={onClose}>
      <ErrorAlert error={error} onDismiss={() => setError(null)} />
      {state.canEdit && (
        <form onSubmit={handleAddHoney} className="form-grid" style={{ marginBottom: 12 }}>
          <FormField label="Quantity">
            <input className="form-input" type="number" step="0.01" value={honeyForm.quantity} onChange={(e) => setHoneyForm({ ...honeyForm, quantity: e.target.value })} required />
          </FormField>
          <FormField label="Unit">
            <input className="form-input" value={honeyForm.unit} onChange={(e) => setHoneyForm({ ...honeyForm, unit: e.target.value })} />
          </FormField>
          <FormField label="Production Date">
            <input className="form-input" type="date" value={honeyForm.productionDate} onChange={(e) => setHoneyForm({ ...honeyForm, productionDate: e.target.value })} required />
          </FormField>
          <FormField label="Estimated Value">
            <input className="form-input" type="number" step="0.01" value={honeyForm.estimatedValue} onChange={(e) => setHoneyForm({ ...honeyForm, estimatedValue: e.target.value })} />
          </FormField>
          <div><button type="submit" className="btn btn-primary btn-sm">+ Record Honey</button></div>
        </form>
      )}
      <DataTable
        rows={state.honey}
        columns={[
          { key: 'quantity', label: 'Qty', numeric: true },
          { key: 'unit', label: 'Unit' },
          { key: 'productionDate', label: 'Date' },
          { key: 'estimatedValue', label: 'Value', numeric: true },
        ]}
      />
    </Modal>
  );
}

export function UpdateCollateralValueModal({ collateral, onClose, onSuccess }) {
  const { t } = useLanguage();
  const toast = useToast();
  const [newValue, setNewValue] = useState(collateral ? String(collateral.currentValue || collateral.estimatedValue || '') : '');
  const [reason, setReason] = useState('');
  const [error, setError] = useState(null);

  if (!collateral) return null;

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError(null);
    try {
      await collateralApi.updateValue(collateral.id, { newValue: Number(newValue), reason: reason || null });
      toast.success('Collateral value updated.');
      onClose();
      await onSuccess();
    } catch (err) {
      setError(err);
    }
  };

  return (
    <Modal
      open={Boolean(collateral)}
      title={`Update Collateral Value — ${collateral.assetType}`}
      onClose={onClose}
      footer={(
        <>
          <button type="button" className="btn btn-secondary" onClick={onClose}>{t('cancel')}</button>
          <button type="submit" form="update-col-val-form" className="btn btn-primary">{t('save')}</button>
        </>
      )}
    >
      <ErrorAlert error={error} onDismiss={() => setError(null)} />
      <form id="update-col-val-form" onSubmit={handleSubmit} className="form-grid">
        <FormField label="New Value (ETB)" full>
          <input className="form-input" type="number" step="0.01" min="0.01" value={newValue} onChange={(e) => setNewValue(e.target.value)} required />
        </FormField>
        <FormField label="Reason" full>
          <input className="form-input" value={reason} onChange={(e) => setReason(e.target.value)} />
        </FormField>
      </form>
    </Modal>
  );
}

const REMOVE_EVENT_OPTIONS = {
  family: ['DIED', 'MARRIED_OUT', 'MOVED', 'REMOVED'],
  land: ['SOLD', 'TRANSFERRED', 'DISPUTED', 'REMOVED'],
  livestock: ['DIED', 'SOLD', 'LOST', 'SLAUGHTER', 'REMOVED'],
  beehive: ['SOLD', 'LOST', 'DAMAGED', 'DIED', 'REMOVED'],
  asset: ['SOLD', 'DAMAGED', 'LOST', 'REMOVED'],
  house: ['SOLD', 'DEMOLISHED', 'TRANSFERRED', 'REMOVED'],
  contact: ['DEACTIVATED', 'CHANGED', 'REMOVED'],
  production: ['CANCELLED', 'CORRECTION', 'REMOVED'],
  collateral: ['RELEASED', 'SOLD', 'REMOVED'],
};

export function RemoveWithReasonModal({ target, onClose, onConfirm }) {
  const { t } = useLanguage();
  const choices = REMOVE_EVENT_OPTIONS[target?.kind] || ['REMOVED'];
  const [eventType, setEventType] = useState(choices[0]);
  const [eventDate, setEventDate] = useState(TODAY());
  const [reason, setReason] = useState('');
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState(null);

  if (!target) return null;

  const handleSubmit = async (e) => {
    e.preventDefault();
    if (!reason.trim()) return;
    setSaving(true);
    setError(null);
    try {
      await onConfirm(target, { eventType, eventDate, reason: reason.trim() });
      onClose();
    } catch (err) {
      setError(err);
    } finally {
      setSaving(false);
    }
  };

  return (
    <Modal
      open={Boolean(target)}
      title={`Remove ${target.title} — ${target.label}`}
      onClose={onClose}
      footer={(
        <>
          <button type="button" className="btn btn-secondary" onClick={onClose} disabled={saving}>{t('cancel')}</button>
          <button type="submit" form="remove-reason-form" className="btn btn-danger" disabled={saving}>
            {saving ? t('loading') : 'Remove & Save to History'}
          </button>
        </>
      )}
    >
      <ErrorAlert error={error} onDismiss={() => setError(null)} />
      <p style={{ margin: '0 0 12px', fontSize: 13, color: 'var(--text-secondary)' }}>
        What happened to this item? It will be removed from the active list and saved in the history section below with your description.
      </p>
      <form id="remove-reason-form" onSubmit={handleSubmit} className="form-grid">
        <FormField label="What Happened?">
          <SearchableSelect
            allowEmpty={false}
            searchable={false}
            value={eventType}
            onChange={setEventType}
            placeholder="Select Reason Type"
            options={choices}
          />
        </FormField>
        <FormField label="Date">
          <input className="form-input" type="date" value={eventDate} onChange={(e) => setEventDate(e.target.value)} required />
        </FormField>
        <FormField label="Description (What happened — Required)" full>
          <textarea
            className="form-textarea"
            rows={3}
            value={reason}
            onChange={(e) => setReason(e.target.value)}
            placeholder="Describe what happened (e.g. Died from illness, Sold to neighbor, Lost, Damaged)..."
            required
          />
        </FormField>
      </form>
    </Modal>
  );
}

export function FarmerPropertyHistoryModal({ open, farmerName, rows, loading, onClose }) {
  const { t } = useLanguage();
  const [query, setQuery] = useState('');
  const [categoryFilter, setCategoryFilter] = useState('');

  const visibleRows = useMemo(() => (rows || []).filter((r) => {
    if (categoryFilter && r.category !== categoryFilter) return false;
    return matchesQuery(r, query, ['category', 'itemLabel', 'eventType', 'reason', 'oldSummary', 'newSummary', 'recordedByName']);
  }), [rows, categoryFilter, query]);

  return (
    <Modal
      open={open}
      title={`Property & Event History — ${farmerName || 'Farmer'} (${visibleRows.length})`}
      onClose={onClose}
      footer={(
        <button type="button" className="btn btn-secondary" onClick={onClose}>{t('close')}</button>
      )}
    >
      <div style={{ marginBottom: 12 }}>
        <FilterBar
          searchValue={query}
          onSearchChange={setQuery}
          searchPlaceholder="Filter history, reason, event..."
          hasActiveFilter={Boolean(query || categoryFilter)}
          onClear={() => {
            setQuery('');
            setCategoryFilter('');
          }}
          selects={[
            {
              key: 'category',
              ariaLabel: 'Category filter',
              value: categoryFilter,
              onChange: setCategoryFilter,
              options: [
                { value: '', label: 'All Categories' },
                { value: 'FAMILY', label: 'Family' },
                { value: 'LAND', label: 'Land Plots' },
                { value: 'LIVESTOCK', label: 'Livestock' },
                { value: 'BEEHIVE', label: 'Beekeeping' },
                { value: 'OTHER_ASSET', label: 'Other Assets' },
                { value: 'HOUSE', label: 'Houses' },
                { value: 'CONTACT', label: 'Contacts' },
                { value: 'PRODUCTION', label: 'Production' },
                { value: 'COLLATERAL', label: 'Collaterals' },
              ],
            },
          ]}
        />
      </div>
      <DataTable
        loading={loading}
        rows={visibleRows}
        emptyMessage="No property updates, events, or removals recorded yet."
        columns={[
          { key: 'category', label: 'Category', render: (h) => <StatusBadge value={h.category} /> },
          { key: 'itemLabel', label: 'Item' },
          { key: 'eventType', label: 'Event', render: (h) => <StatusBadge value={h.eventType} /> },
          { key: 'reason', label: 'Reason' },
          {
            key: 'newSummary',
            label: 'Change',
            render: (h) => (h.oldSummary ? `${h.oldSummary} → ${h.newSummary || '—'}` : (h.newSummary || '—')),
          },
          { key: 'eventDate', label: 'Date' },
          { key: 'recordedByName', label: 'Recorded By' },
        ]}
      />
    </Modal>
  );
}

export function CreateLivestockTypeModal({ open, onClose, onSuccess }) {
  const { t } = useLanguage();
  const toast = useToast();
  const [form, setForm] = useState({ name: '', category: '' });
  const [error, setError] = useState(null);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError(null);
    try {
      await livestockApi.createType({ name: form.name, category: form.category || null });
      toast.success('Livestock type created.');
      setForm({ name: '', category: '' });
      onClose();
      await onSuccess();
    } catch (err) {
      setError(err);
    }
  };

  return (
    <Modal
      open={open}
      title="Create Livestock Type"
      onClose={onClose}
      footer={(
        <>
          <button type="button" className="btn btn-secondary" onClick={onClose}>{t('cancel')}</button>
          <button type="submit" form="create-lt-form" className="btn btn-primary">{t('create')}</button>
        </>
      )}
    >
      <ErrorAlert error={error} onDismiss={() => setError(null)} />
      <form id="create-lt-form" onSubmit={handleSubmit} className="form-grid">
        <FormField label="Type Name" full>
          <input className="form-input" value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} required />
        </FormField>
        <FormField label="Category" full>
          <input className="form-input" value={form.category} onChange={(e) => setForm({ ...form, category: e.target.value })} />
        </FormField>
      </form>
    </Modal>
  );
}
