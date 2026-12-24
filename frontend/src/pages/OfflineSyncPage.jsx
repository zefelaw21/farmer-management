import { useCallback, useEffect, useMemo, useState } from 'react';
import { syncApi } from '../services/api';
import { useAuth, useLanguage, useOffline } from '../hooks/useApp';
import { ErrorAlert, FilterBar, PageHeader, StatCard, StatusBadge } from '../components/CommonUi';
import { DataTable } from '../components/DataTable';
import { SyncIcon } from '../components/Icons';
import { matchesQuery } from '../utils/filterUtils';

export function OfflineSyncPage() {
  const { hasRole } = useAuth();
  const { t } = useLanguage();
  const {
    isOnline,
    operations,
    pendingCount,
    syncing,
    syncAllPending,
    retryOne,
    deleteLocalRecord,
  } = useOffline();

  const [serverRecords, setServerRecords] = useState([]);
  const [loadingServer, setLoadingServer] = useState(false);
  const [error, setError] = useState(null);
  const [localQuery, setLocalQuery] = useState('');
  const [localStatusFilter, setLocalStatusFilter] = useState('');
  const [serverQuery, setServerQuery] = useState('');
  const [serverStatusFilter, setServerStatusFilter] = useState('');
  const [mobileSection, setMobileSection] = useState('local');

  const isSuperAdmin = hasRole('SUPER_ADMIN');

  const [refreshTick, setRefreshTick] = useState(0);
  const loadServerSync = useCallback(() => setRefreshTick((n) => n + 1), []);

  useEffect(() => {
    if (!isOnline) return undefined;
    let active = true;
    Promise.resolve().then(async () => {
      if (!active) return;
      setLoadingServer(true);
      setError(null);
      try {
        const rows = isSuperAdmin ? await syncApi.listAll() : await syncApi.listMyPending();
        if (active) setServerRecords(rows);
      } catch (err) {
        if (active) setError(err);
      } finally {
        if (active) setLoadingServer(false);
      }
    });
    return () => { active = false; };
  }, [isOnline, isSuperAdmin, refreshTick]);

  const failedCount = operations.filter((o) => o.syncStatus === 'FAILED').length;
  const syncedLocalCount = operations.filter((o) => o.syncStatus === 'SYNCED').length;

  const filteredOperations = useMemo(() => operations.filter((o) => {
    if (localStatusFilter && o.syncStatus !== localStatusFilter) return false;
    return matchesQuery(o, localQuery, ['entityName', 'operationType', 'summary', 'lastError', 'syncStatus']);
  }), [operations, localStatusFilter, localQuery]);

  const filteredServerRecords = useMemo(() => serverRecords.filter((s) => {
    if (serverStatusFilter && s.status !== serverStatusFilter) return false;
    return matchesQuery(s, serverQuery, ['deviceId', 'operationType', 'entityName', 'errorMessage', 'status']);
  }), [serverRecords, serverStatusFilter, serverQuery]);

  return (
    <div>
      <PageHeader
        className="mobile-actions-right"
        title={t('offlineSync')}
        subtitle="IndexedDB local offline queue persists across logout and browser restarts. Records are never discarded on failure."
        actions={(
          <button
            type="button"
            className="btn btn-primary"
            disabled={!isOnline || syncing || pendingCount === 0}
            onClick={async () => {
              await syncAllPending();
              await loadServerSync();
            }}
          >
            <SyncIcon size={16} />
            <span>{syncing ? 'Syncing...' : t('syncNow')}</span>
          </button>
        )}
      />

      <ErrorAlert error={error} onDismiss={() => setError(null)} />

      <div className="grid-stats">
        <StatCard label="Connection" value={isOnline ? t('online') : t('offline')} icon={<SyncIcon />} />
        <StatCard label="Local Pending / Failed" value={pendingCount} hint={`Failed: ${failedCount}`} icon={<SyncIcon />} />
        <StatCard label="Local Synced" value={syncedLocalCount} icon={<SyncIcon />} />
        <StatCard label="Server Sync Records" value={serverRecords.length} icon={<SyncIcon />} />
      </div>

      <div className="sync-mobile-tabs" role="tablist" aria-label="Offline sync sections">
        <button
          type="button"
          role="tab"
          aria-selected={mobileSection === 'local'}
          className={`btn btn-sm ${mobileSection === 'local' ? 'btn-primary' : 'btn-secondary'}`}
          onClick={() => setMobileSection('local')}
        >
          Local IndexedDB Queue ({filteredOperations.length})
        </button>
        <button
          type="button"
          role="tab"
          aria-selected={mobileSection === 'backend'}
          className={`btn btn-sm ${mobileSection === 'backend' ? 'btn-primary' : 'btn-secondary'}`}
          onClick={() => setMobileSection('backend')}
        >
          Backend Sync Records ({filteredServerRecords.length})
        </button>
      </div>

      <div className={`card sync-pane ${mobileSection !== 'local' ? 'is-hidden-mobile' : ''}`} style={{ marginBottom: 18 }}>
        <div className="card-header" style={{ flexWrap: 'wrap', gap: 10 }}>
          <h3 className="card-title">Local IndexedDB Queue ({filteredOperations.length})</h3>
          <FilterBar
            searchValue={localQuery}
            onSearchChange={setLocalQuery}
            searchPlaceholder="Filter entity, summary..."
            hasActiveFilter={Boolean(localQuery || localStatusFilter)}
            onClear={() => {
              setLocalQuery('');
              setLocalStatusFilter('');
            }}
            selects={[
              {
                key: 'localStatus',
                ariaLabel: 'Local sync status filter',
                value: localStatusFilter,
                onChange: setLocalStatusFilter,
                searchable: false,
                options: [
                  { value: '', label: t('allStatuses') },
                  { value: 'PENDING', label: 'PENDING' },
                  { value: 'FAILED', label: 'FAILED' },
                  { value: 'SYNCED', label: 'SYNCED' },
                ],
              },
            ]}
          />
        </div>
        <DataTable
          rowKey="localId"
          rows={filteredOperations}
          columns={[
            { key: 'entityName', label: 'Entity' },
            { key: 'operationType', label: 'Operation' },
            { key: 'summary', label: 'Summary' },
            { key: 'syncStatus', label: t('status'), render: (o) => <StatusBadge value={o.syncStatus} /> },
            { key: 'retryCount', label: 'Retries', numeric: true },
            { key: 'lastError', label: 'Error' },
            { key: 'createdAt', label: 'Queued At' },
            {
              key: 'actions',
              label: t('actions'),
              render: (o) => (
                <div style={{ display: 'flex', gap: 6 }}>
                  {o.syncStatus !== 'SYNCED' && (
                    <button
                      type="button"
                      className="btn btn-sm btn-primary"
                      disabled={!isOnline || syncing}
                      onClick={() => retryOne(o.localId)}
                    >
                      Retry
                    </button>
                  )}
                  {o.syncStatus === 'SYNCED' && (
                    <button
                      type="button"
                      className="btn btn-sm btn-secondary"
                      onClick={() => deleteLocalRecord(o.localId)}
                    >
                      Clear
                    </button>
                  )}
                </div>
              ),
            },
          ]}
        />
      </div>

      <div className={`card sync-server-card sync-pane ${mobileSection !== 'backend' ? 'is-hidden-mobile' : ''}`}>
        <div className="card-header" style={{ flexWrap: 'wrap', gap: 10 }}>
          <h3 className="card-title">Backend Sync Records ({filteredServerRecords.length})</h3>
          <div style={{ display: 'flex', flexWrap: 'wrap', gap: 8, alignItems: 'center' }}>
            <FilterBar
              searchValue={serverQuery}
              onSearchChange={setServerQuery}
              searchPlaceholder="Filter device, entity, error..."
              hasActiveFilter={Boolean(serverQuery || serverStatusFilter)}
              onClear={() => {
                setServerQuery('');
                setServerStatusFilter('');
              }}
              selects={[
                {
                  key: 'serverStatus',
                  ariaLabel: 'Server sync status filter',
                  value: serverStatusFilter,
                  onChange: setServerStatusFilter,
                  searchable: false,
                  options: [
                    { value: '', label: t('allStatuses') },
                    { value: 'PENDING', label: 'PENDING' },
                    { value: 'SYNCED', label: 'SYNCED' },
                    { value: 'FAILED', label: 'FAILED' },
                  ],
                },
              ]}
            />
            <button
              type="button"
              className="btn btn-sm btn-secondary sync-refresh-btn"
              onClick={loadServerSync}
              disabled={!isOnline}
              aria-label="Refresh"
              title="Refresh"
            >
              <SyncIcon size={14} />
              <span className="sync-refresh-label">Refresh</span>
            </button>
          </div>
        </div>
        <DataTable
          loading={loadingServer}
          rows={filteredServerRecords}
          columns={[
            { key: 'deviceId', label: 'Device' },
            { key: 'operationType', label: 'Operation' },
            { key: 'entityName', label: 'Entity' },
            { key: 'status', label: t('status'), render: (s) => <StatusBadge value={s.status} /> },
            { key: 'retryCount', label: 'Retries', numeric: true },
            { key: 'errorMessage', label: 'Error' },
            { key: 'syncedAt', label: 'Synced At' },
          ]}
        />
      </div>
    </div>
  );
}
