import { useCallback, useEffect, useMemo, useState } from 'react';
import { farmersApi, locationsApi, transfersApi } from '../services/api';
import { useAuth, useLanguage, useToast } from '../hooks/useApp';
import { ErrorAlert, FilterBar, FormField, PageHeader, StatusBadge } from '../components/CommonUi';
import { DataTable } from '../components/DataTable';
import { SearchableSelect } from '../components/SearchableSelect';
import { matchesQuery } from '../utils/filterUtils';

export function TransfersPage() {
  const { user, hasRole } = useAuth();
  const { t } = useLanguage();
  const toast = useToast();
  const isSuperAdmin = hasRole('SUPER_ADMIN');

  const [farmers, setFarmers] = useState([]);
  const [kebeles, setKebeles] = useState([]);
  const [selectedFarmerId, setSelectedFarmerId] = useState('');
  const [transfers, setTransfers] = useState([]);
  const [transferQuery, setTransferQuery] = useState('');
  const [transferStatusFilter, setTransferStatusFilter] = useState('');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState(null);

  const [form, setForm] = useState({ farmerId: '', newKebeleId: '', reason: '' });

  const [transfersTick, setTransfersTick] = useState(0);
  const loadTransfers = useCallback(() => setTransfersTick((n) => n + 1), []);

  useEffect(() => {
    let active = true;
    Promise.resolve().then(async () => {
      try {
        const [f, k] = await Promise.all([farmersApi.list(), locationsApi.listKebeles()]);
        if (!active) return;
        setFarmers(f);
        setKebeles(k);
        if (f.length > 0) {
          setForm((prev) => (prev.farmerId ? prev : { ...prev, farmerId: f[0].id }));
        }
      } catch (err) {
        if (active) setError(err);
      }
    });
    return () => { active = false; };
  }, []);

  useEffect(() => {
    let active = true;
    Promise.resolve().then(async () => {
      if (!active) return;
      setLoading(true);
      try {
        const rows = selectedFarmerId
          ? await transfersApi.listByFarmer(selectedFarmerId)
          : await transfersApi.listByScope();
        if (active) setTransfers(Array.isArray(rows) ? rows : []);
      } catch (err) {
        if (active) setError(err);
      } finally {
        if (active) setLoading(false);
      }
    });
    return () => { active = false; };
  }, [selectedFarmerId, transfersTick]);

  const kebeleMap = useMemo(() => {
    const map = {};
    kebeles.forEach((k) => { map[k.id] = `${k.name} (${k.kebeleCode})`; });
    return map;
  }, [kebeles]);

  const kebeleDaMap = useMemo(() => {
    const map = {};
    kebeles.forEach((k) => { map[k.id] = k.currentDaUserId; });
    return map;
  }, [kebeles]);

  const canDecideTransfer = useCallback((row) => {
    if (row.status !== 'PENDING') return false;
    if (isSuperAdmin) return true;
    return Boolean(user?.id && kebeleDaMap[row.newKebeleId] === user.id);
  }, [isSuperAdmin, kebeleDaMap, user]);

  const farmerOptions = useMemo(() => farmers.map((f) => ({
    value: f.id,
    label: `${f.firstName} ${f.middleName ? `${f.middleName} ` : ''}${f.lastName || ''} (${f.currentFarmerCode})`.trim(),
    searchText: `${f.firstName || ''} ${f.middleName || ''} ${f.lastName || ''} ${f.currentFarmerCode || ''} ${f.primaryPhone || ''} ${f.currentKebeleName || ''}`,
  })), [farmers]);

  const kebeleOptions = useMemo(() => kebeles.map((k) => ({
    value: k.id,
    label: `${k.name} (${k.kebeleCode})`,
    searchText: `${k.name || ''} ${k.kebeleCode || ''} ${k.woredaName || ''}`,
  })), [kebeles]);

  const visibleTransfers = useMemo(() => (
    transfers.filter((tr) => {
      if (transferStatusFilter && tr.status !== transferStatusFilter) return false;
      return matchesQuery(tr, transferQuery, [
        'reason',
        'status',
        'newFarmerCode',
        (row) => kebeleMap[row.oldKebeleId] || row.oldKebeleId,
        (row) => kebeleMap[row.newKebeleId] || row.newKebeleId,
      ]);
    })
  ), [transfers, transferStatusFilter, transferQuery, kebeleMap]);

  const handleRequest = async (e) => {
    e.preventDefault();
    if (!form.farmerId) {
      setError('Please select a farmer.');
      return;
    }
    if (!form.newKebeleId) {
      setError('Please select a destination kebele.');
      return;
    }
    setError(null);
    try {
      await transfersApi.request(form);
      toast.success('Transfer request submitted.');
      setSelectedFarmerId(form.farmerId);
      setForm((prev) => ({ ...prev, newKebeleId: '', reason: '' }));
      await loadTransfers();
    } catch (err) {
      setError(err);
    }
  };

  const handleDecision = async (transferId, approve) => {
    setError(null);
    try {
      const res = approve ? await transfersApi.approve(transferId) : await transfersApi.reject(transferId);
      toast.success(approve
        ? `Transfer approved. New code: ${res.newFarmerCode || 'issued'}`
        : 'Transfer rejected.');
      await loadTransfers();
    } catch (err) {
      setError(err);
    }
  };

  return (
    <div>
      <PageHeader
        title={t('transfers')}
        subtitle="Request Kebele transfers and approve or reject incoming transfer requests."
      />
      <ErrorAlert error={error} onDismiss={() => setError(null)} />

      <div className="card" style={{ marginBottom: 18 }}>
        <div className="card-header"><h3 className="card-title">Request Farmer Transfer</h3></div>
        <form onSubmit={handleRequest} className="form-grid">
          <FormField label="Farmer">
            <SearchableSelect
              value={form.farmerId}
              onChange={(val) => setForm({ ...form, farmerId: val })}
              options={farmerOptions}
              placeholder="Select Farmer"
              searchPlaceholder="Search farmer name, code, phone..."
              ariaLabel="Farmer"
            />
          </FormField>
          <FormField label="Destination Kebele">
            <SearchableSelect
              value={form.newKebeleId}
              onChange={(val) => setForm({ ...form, newKebeleId: val })}
              options={kebeleOptions}
              placeholder="Select Kebele"
              searchPlaceholder="Search kebele name, code, woreda..."
              ariaLabel="Destination Kebele"
            />
          </FormField>
          <FormField label="Reason" full>
            <input className="form-input" value={form.reason} onChange={(e) => setForm({ ...form, reason: e.target.value })} />
          </FormField>
          <div>
            <button type="submit" className="btn btn-primary">Submit Transfer Request</button>
          </div>
        </form>
      </div>

      <div className="card">
        <div className="card-header" style={{ flexWrap: 'wrap', gap: 10 }}>
          <h3 className="card-title">Transfer History ({visibleTransfers.length})</h3>
          <div className="transfer-history-filters">
            <SearchableSelect
              className="transfer-farmer-filter"
              value={selectedFarmerId}
              onChange={setSelectedFarmerId}
              options={farmerOptions}
              placeholder="All Farmers"
              searchPlaceholder="Search farmer name, code, phone..."
              ariaLabel="Farmer filter"
            />
            <FilterBar
              searchValue={transferQuery}
              onSearchChange={setTransferQuery}
              searchPlaceholder="Filter kebele, code, reason..."
              hasActiveFilter={Boolean(transferQuery || transferStatusFilter)}
              onClear={() => {
                setTransferQuery('');
                setTransferStatusFilter('');
              }}
              selects={[
                {
                  key: 'status',
                  ariaLabel: 'Transfer status filter',
                  value: transferStatusFilter,
                  onChange: setTransferStatusFilter,
                  searchable: false,
                  options: [
                    { value: '', label: t('allStatuses') },
                    { value: 'PENDING', label: 'PENDING' },
                    { value: 'APPROVED', label: 'APPROVED' },
                    { value: 'REJECTED', label: 'REJECTED' },
                  ],
                },
              ]}
            />
          </div>
        </div>
        <DataTable
          loading={loading}
          rows={visibleTransfers}
          columns={[
            { key: 'requestDate', label: 'Requested At' },
            { key: 'oldKebeleId', label: 'From Kebele', render: (r) => kebeleMap[r.oldKebeleId] || r.oldKebeleId },
            { key: 'newKebeleId', label: 'To Kebele', render: (r) => kebeleMap[r.newKebeleId] || r.newKebeleId },
            { key: 'reason', label: 'Reason' },
            { key: 'status', label: t('status'), render: (r) => <StatusBadge value={r.status} /> },
            {
              key: 'actions',
              label: t('actions'),
              render: (r) => (
                canDecideTransfer(r) ? (
                  <div style={{ display: 'flex', gap: 6 }}>
                    <button type="button" className="btn btn-sm btn-primary" onClick={() => handleDecision(r.id, true)}>
                      {t('approve')}
                    </button>
                    <button type="button" className="btn btn-sm btn-danger" onClick={() => handleDecision(r.id, false)}>
                      {t('reject')}
                    </button>
                  </div>
                ) : (r.newFarmerCode || (r.status === 'PENDING' ? 'Awaiting destination DA' : '—'))
              ),
            },
          ]}
        />
      </div>
    </div>
  );
}
