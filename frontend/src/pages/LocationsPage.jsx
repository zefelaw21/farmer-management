import { useCallback, useEffect, useMemo, useState } from 'react';
import { locationsApi, usersApi } from '../services/api';
import { useLanguage, useToast } from '../hooks/useApp';
import { ErrorAlert, FilterBar, FormField, PageHeader, StatusBadge } from '../components/CommonUi';
import { Modal } from '../components/Modal';
import { DataTable } from '../components/DataTable';
import { SearchableSelect } from '../components/SearchableSelect';
import { matchesQuery } from '../utils/filterUtils';

export function LocationsPage() {
  const { t } = useLanguage();
  const toast = useToast();

  const [regions, setRegions] = useState([]);
  const [zones, setZones] = useState([]);
  const [woredas, setWoredas] = useState([]);
  const [kebeles, setKebeles] = useState([]);
  const [daUsers, setDaUsers] = useState([]);
  const [daNameMap, setDaNameMap] = useState({});
  const [assignments, setAssignments] = useState([]);
  const [historyKebele, setHistoryKebele] = useState(null);
  const [historyLoading, setHistoryLoading] = useState(false);
  const [kebeleQuery, setKebeleQuery] = useState('');
  const [woredaFilter, setWoredaFilter] = useState('');
  const [assignQuery, setAssignQuery] = useState('');
  const [assignStatusFilter, setAssignStatusFilter] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);

  const [regionName, setRegionName] = useState('');
  const [zoneForm, setZoneForm] = useState({ name: '', regionId: '' });
  const [woredaForm, setWoredaForm] = useState({ name: '', zoneId: '' });
  const [kebeleForm, setKebeleForm] = useState({ name: '', kebeleCode: '', woredaId: '' });
  const [assignForm, setAssignForm] = useState({ daUserId: '', kebeleId: '', startDate: '' });

  const [refreshTick, setRefreshTick] = useState(0);
  const loadAll = useCallback(() => setRefreshTick((n) => n + 1), []);

  useEffect(() => {
    let active = true;
    Promise.resolve().then(async () => {
      if (!active) return;
      setLoading(true);
      setError(null);
      try {
        const [r, z, w, k, u] = await Promise.all([
          locationsApi.listRegions(),
          locationsApi.listZones(),
          locationsApi.listWoredas(),
          locationsApi.listKebeles(),
          usersApi.list().catch(() => []),
        ]);
        if (!active) return;
        setRegions(r);
        setZones(z);
        setWoredas(w);
        setKebeles(k);
        const allDas = (u || []).filter((user) => (user.roles || []).includes('DA'));
        setDaUsers(allDas.filter((user) => user.isActive));
        setDaNameMap(Object.fromEntries(allDas.map((user) => [user.id, user.fullName])));
      } catch (err) {
        if (active) setError(err);
      } finally {
        if (active) setLoading(false);
      }
    });
    return () => { active = false; };
  }, [refreshTick]);

  const historyKebeleId = historyKebele?.id || '';

  useEffect(() => {
    if (!historyKebeleId) return undefined;
    let active = true;
    Promise.resolve().then(async () => {
      if (!active) return;
      setHistoryLoading(true);
      try {
        const rows = await locationsApi.listDaAssignments(historyKebeleId);
        if (active) setAssignments(rows || []);
      } catch {
        if (active) setAssignments([]);
      } finally {
        if (active) setHistoryLoading(false);
      }
    });
    return () => { active = false; };
  }, [historyKebeleId, refreshTick]);

  const openHistoryModal = (kebele) => {
    setAssignQuery('');
    setAssignStatusFilter('');
    setAssignments([]);
    setHistoryKebele(kebele);
  };

  const assignedDaIds = useMemo(
    () => new Set(kebeles.map((k) => k.currentDaUserId).filter(Boolean)),
    [kebeles],
  );

  const unassignedDaUsers = useMemo(
    () => daUsers.filter((u) => !assignedDaIds.has(u.id)),
    [daUsers, assignedDaIds],
  );

  const unassignedKebeles = useMemo(
    () => kebeles.filter((k) => !k.currentDaUserId),
    [kebeles],
  );

  const visibleAssignments = useMemo(() => {
    const base = historyKebeleId ? assignments : [];
    return base.filter((a) => {
      if (assignStatusFilter === 'ACTIVE' && !a.isCurrent) return false;
      if (assignStatusFilter === 'INACTIVE' && a.isCurrent) return false;
      return matchesQuery(a, assignQuery, ['daFullName', 'kebeleCode', 'startDate', 'endDate']);
    });
  }, [historyKebeleId, assignments, assignStatusFilter, assignQuery]);

  const filteredKebeles = useMemo(() => kebeles.filter((k) => {
    if (woredaFilter && k.woredaId !== woredaFilter && k.woredaName !== woredaFilter) return false;
    return matchesQuery(k, kebeleQuery, ['name', 'kebeleCode', 'woredaName']);
  }), [kebeles, woredaFilter, kebeleQuery]);

  const handleAction = async (fn, successMsg) => {
    setError(null);
    try {
      await fn();
      toast.success(successMsg);
      await loadAll();
    } catch (err) {
      setError(err);
    }
  };

  return (
    <div>
      <PageHeader title={t('locations')} subtitle="Manage Regions, Zones, Woredas, Kebeles, and DA Kebele assignments." />
      <ErrorAlert error={error} onDismiss={() => setError(null)} />

      <div className="grid-2" style={{ marginBottom: 18 }}>
        <div className="card location-create-card">
          <h3 className="card-title" style={{ marginBottom: 12 }}>Create Region</h3>
          <form
            onSubmit={(e) => {
              e.preventDefault();
              handleAction(async () => {
                await locationsApi.createRegion({ name: regionName });
                setRegionName('');
              }, 'Region created');
            }}
            className="location-create-form"
          >
            <div className="location-inline-row">
              <input className="form-input" placeholder="Region name" value={regionName} onChange={(e) => setRegionName(e.target.value)} required />
              <button type="submit" className="btn btn-primary">{t('create')}</button>
            </div>
          </form>
        </div>

        <div className="card location-create-card">
          <h3 className="card-title" style={{ marginBottom: 12 }}>Create Zone</h3>
          <form
            onSubmit={(e) => {
              e.preventDefault();
              handleAction(async () => {
                await locationsApi.createZone(zoneForm);
                setZoneForm({ name: '', regionId: '' });
              }, 'Zone created');
            }}
            className="location-create-form"
          >
            <div className="location-two-field-row">
              <SearchableSelect
                required
                value={zoneForm.regionId}
                onChange={(val) => setZoneForm({ ...zoneForm, regionId: val })}
                placeholder="Select Region"
                searchPlaceholder="Search region..."
                options={regions.map((r) => ({ value: r.id, label: r.name }))}
              />
              <input className="form-input" placeholder="Zone name" value={zoneForm.name} onChange={(e) => setZoneForm({ ...zoneForm, name: e.target.value })} required />
              <button type="submit" className="btn btn-primary">{t('create')}</button>
            </div>
          </form>
        </div>

        <div className="card location-create-card">
          <h3 className="card-title" style={{ marginBottom: 12 }}>Create Woreda</h3>
          <form
            onSubmit={(e) => {
              e.preventDefault();
              handleAction(async () => {
                await locationsApi.createWoreda(woredaForm);
                setWoredaForm({ name: '', zoneId: '' });
              }, 'Woreda created');
            }}
            className="location-create-form"
          >
            <div className="location-two-field-row">
              <SearchableSelect
                required
                value={woredaForm.zoneId}
                onChange={(val) => setWoredaForm({ ...woredaForm, zoneId: val })}
                placeholder="Select Zone"
                searchPlaceholder="Search zone or region..."
                options={zones.map((z) => ({ value: z.id, label: `${z.name} (${z.regionName})` }))}
              />
              <input className="form-input" placeholder="Woreda name" value={woredaForm.name} onChange={(e) => setWoredaForm({ ...woredaForm, name: e.target.value })} required />
              <button type="submit" className="btn btn-primary">{t('create')}</button>
            </div>
          </form>
        </div>

        <div className="card location-create-card">
          <h3 className="card-title" style={{ marginBottom: 12 }}>Create Kebele</h3>
          <form
            onSubmit={(e) => {
              e.preventDefault();
              handleAction(async () => {
                await locationsApi.createKebele(kebeleForm);
                setKebeleForm({ name: '', kebeleCode: '', woredaId: '' });
              }, 'Kebele created');
            }}
            className="location-create-form"
          >
            <div className="location-kebele-top">
              <SearchableSelect
                required
                value={kebeleForm.woredaId}
                onChange={(val) => setKebeleForm({ ...kebeleForm, woredaId: val })}
                placeholder="Select Woreda"
                searchPlaceholder="Search woreda or zone..."
                options={woredas.map((w) => ({ value: w.id, label: `${w.name} (${w.zoneName})` }))}
              />
              <input className="form-input" placeholder="Kebele name" value={kebeleForm.name} onChange={(e) => setKebeleForm({ ...kebeleForm, name: e.target.value })} required />
            </div>
            <div className="location-inline-row">
              <input className="form-input" placeholder="Kebele code (e.g. KBL01)" value={kebeleForm.kebeleCode} onChange={(e) => setKebeleForm({ ...kebeleForm, kebeleCode: e.target.value })} required />
              <button type="submit" className="btn btn-primary">{t('create')}</button>
            </div>
          </form>
        </div>
      </div>

      <div className="card" style={{ marginBottom: 18 }}>
        <div className="card-header" style={{ flexWrap: 'wrap', gap: 8 }}>
          <h3 className="card-title">Assign Development Agent (DA) to Kebele</h3>
          <span style={{ fontSize: 12, color: 'var(--text-muted)' }}>
            {unassignedDaUsers.length} unassigned DA(s) • {unassignedKebeles.length} unassigned Kebele(s)
          </span>
        </div>
        <form
          onSubmit={(e) => {
            e.preventDefault();
            handleAction(async () => {
              await locationsApi.assignDa({
                daUserId: assignForm.daUserId,
                kebeleId: assignForm.kebeleId,
                startDate: assignForm.startDate || null,
              });
              setAssignForm({ daUserId: '', kebeleId: '', startDate: '' });
            }, 'DA assigned to Kebele');
          }}
          className="form-grid"
        >
          <FormField label="DA User (Unassigned only)">
            <SearchableSelect
              required
              disabled={unassignedDaUsers.length === 0}
              value={assignForm.daUserId}
              onChange={(val) => setAssignForm({ ...assignForm, daUserId: val })}
              placeholder={unassignedDaUsers.length ? 'Select Unassigned DA' : 'No unassigned DAs available'}
              searchPlaceholder="Search DA name or username..."
              options={unassignedDaUsers.map((u) => ({
                value: u.id,
                label: `${u.fullName} (${u.username})`,
                searchText: `${u.fullName} ${u.username} ${u.phoneNumber || ''}`,
              }))}
            />
          </FormField>
          <FormField label={`${t('kebele')} (Unassigned only)`}>
            <SearchableSelect
              required
              disabled={unassignedKebeles.length === 0}
              value={assignForm.kebeleId}
              onChange={(val) => setAssignForm({ ...assignForm, kebeleId: val })}
              placeholder={unassignedKebeles.length ? 'Select Unassigned Kebele' : 'No unassigned Kebeles available'}
              searchPlaceholder="Search kebele name or code..."
              options={unassignedKebeles.map((k) => ({
                value: k.id,
                label: `${k.name} (${k.kebeleCode})`,
              }))}
            />
          </FormField>
          <FormField label="Start Date">
            <input className="form-input" type="date" value={assignForm.startDate} onChange={(e) => setAssignForm({ ...assignForm, startDate: e.target.value })} />
          </FormField>
          <div className="location-form-actions" style={{ alignItems: 'flex-end' }}>
            <button
              type="submit"
              className="btn btn-primary"
              disabled={!unassignedDaUsers.length || !unassignedKebeles.length}
            >
              Assign DA
            </button>
          </div>
        </form>
      </div>

      <div className="card">
        <div className="card-header" style={{ flexWrap: 'wrap', gap: 10 }}>
          <h3 className="card-title">Kebeles ({filteredKebeles.length})</h3>
          <FilterBar
            searchValue={kebeleQuery}
            onSearchChange={setKebeleQuery}
            searchPlaceholder="Filter kebele, code, woreda..."
            hasActiveFilter={Boolean(kebeleQuery || woredaFilter)}
            onClear={() => {
              setKebeleQuery('');
              setWoredaFilter('');
            }}
            selects={[
              {
                key: 'woreda',
                ariaLabel: 'Woreda filter',
                value: woredaFilter,
                onChange: setWoredaFilter,
                options: [
                  { value: '', label: 'All Woredas' },
                  ...woredas.map((w) => ({ value: w.id, label: w.name })),
                ],
              },
            ]}
          />
        </div>
        <DataTable
          loading={loading}
          rows={filteredKebeles}
          columns={[
            { key: 'name', label: 'Kebele' },
            { key: 'kebeleCode', label: 'Code' },
            { key: 'woredaName', label: 'Woreda' },
            {
              key: 'currentDaUserId',
              label: 'Current DA',
              render: (k) => (k.currentDaUserId
                ? <StatusBadge value="ACTIVE" label={daNameMap[k.currentDaUserId] || 'Assigned'} />
                : <StatusBadge value="UNASSIGNED" label="Unassigned" />),
            },
            {
              key: 'actions',
              label: 'Assignments',
              render: (k) => (
                <button type="button" className="btn btn-sm btn-secondary" onClick={() => openHistoryModal(k)}>
                  History
                </button>
              ),
            },
          ]}
        />
      </div>

      <Modal
        open={Boolean(historyKebele)}
        title={historyKebele ? `DA Assignment History — ${historyKebele.name} (${historyKebele.kebeleCode})` : 'DA Assignment History'}
        onClose={() => setHistoryKebele(null)}
        footer={(
          <button type="button" className="btn btn-secondary" onClick={() => setHistoryKebele(null)}>
            {t('close')}
          </button>
        )}
      >
        <div style={{ marginBottom: 14 }}>
          <FilterBar
            searchValue={assignQuery}
            onSearchChange={setAssignQuery}
            searchPlaceholder="Filter DA name or code..."
            hasActiveFilter={Boolean(assignQuery || assignStatusFilter)}
            onClear={() => {
              setAssignQuery('');
              setAssignStatusFilter('');
            }}
            selects={[
              {
                key: 'status',
                ariaLabel: 'Assignment status filter',
                value: assignStatusFilter,
                onChange: setAssignStatusFilter,
                searchable: false,
                options: [
                  { value: '', label: t('allStatuses') },
                  { value: 'ACTIVE', label: 'Current' },
                  { value: 'INACTIVE', label: 'Ended' },
                ],
              },
            ]}
          />
        </div>
        <DataTable
          loading={historyLoading}
          rows={visibleAssignments}
          columns={[
            { key: 'daFullName', label: 'DA' },
            { key: 'kebeleCode', label: 'Kebele Code' },
            { key: 'startDate', label: 'Start Date' },
            { key: 'endDate', label: 'End Date' },
            {
              key: 'isCurrent',
              label: t('status'),
              render: (a) => <StatusBadge value={a.isCurrent ? 'ACTIVE' : 'INACTIVE'} label={a.isCurrent ? 'Current' : 'Ended'} />,
            },
          ]}
        />
      </Modal>
    </div>
  );
}
