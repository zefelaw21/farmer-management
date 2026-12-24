import { useCallback, useEffect, useMemo, useState } from 'react';
import { auditApi, usersApi } from '../services/api';
import { useLanguage, useToast } from '../hooks/useApp';
import { ErrorAlert, FormField, PageHeader, StatCard, StatusBadge } from '../components/CommonUi';
import { DataTable } from '../components/DataTable';
import { DownloadIcon, TrashIcon } from '../components/Icons';
import { Modal } from '../components/Modal';
import { SearchableSelect } from '../components/SearchableSelect';
import { runAuditBackupExport } from '../utils/exportUtils';

const BACKUP_COLUMNS = [
  { key: 'fileName', label: 'File Name', pdfWeight: 1.5, excelWidth: 190 },
  { key: 'filePath', label: 'File Path', pdfWeight: 1.3, excelWidth: 165 },
  { key: 'backupType', label: 'Backup Type', pdfWeight: 0.8, excelWidth: 100 },
  {
    key: 'backupSize',
    label: 'Size (Bytes)',
    pdfWeight: 0.8,
    excelWidth: 95,
    exportValue: (b) => (b.backupSize ?? ''),
  },
  { key: 'status', label: 'Status', pdfWeight: 0.8, excelWidth: 100 },
  { key: 'actorName', label: 'Created By', pdfWeight: 1.2, excelWidth: 160 },
  { key: 'actorRole', label: 'Actor Role', pdfWeight: 1.0, excelWidth: 130 },
  { key: 'createdBy', label: 'Created By ID', pdfWeight: 1.2, excelWidth: 175 },
  { key: 'createdAt', label: 'Created At', pdfWeight: 1.1, excelWidth: 145 },
];

const AUDIT_LOG_COLUMNS = [
  { key: 'action', label: 'Action', pdfWeight: 0.9, excelWidth: 110 },
  { key: 'actorName', label: 'Actor', pdfWeight: 1.2, excelWidth: 160 },
  { key: 'actorRole', label: 'Role', pdfWeight: 1.0, excelWidth: 130 },
  { key: 'entityName', label: 'Entity', pdfWeight: 1.0, excelWidth: 120 },
  { key: 'entityId', label: 'Entity ID', pdfWeight: 1.3, excelWidth: 175 },
  { key: 'userId', label: 'User ID', pdfWeight: 1.2, excelWidth: 175 },
  { key: 'ipAddress', label: 'IP Address', pdfWeight: 0.9, excelWidth: 110 },
  {
    key: 'oldValues',
    label: 'Old Values',
    pdfWeight: 1.2,
    excelWidth: 160,
    exportValue: (a) => (a.oldValues ? JSON.stringify(a.oldValues) : ''),
  },
  {
    key: 'newValues',
    label: 'New Values',
    pdfWeight: 1.2,
    excelWidth: 160,
    exportValue: (a) => (a.newValues ? JSON.stringify(a.newValues) : ''),
  },
  { key: 'createdAt', label: 'Timestamp', pdfWeight: 1.1, excelWidth: 145 },
];

const ROLE_OPTIONS = ['SUPER_ADMIN', 'DA', 'BANK_SUPER_OFFICER', 'BANK_SUB_OFFICER', 'FARMER'];

export function AuditReportsPage() {
  const { t } = useLanguage();
  const toast = useToast();

  const [logs, setLogs] = useState([]);
  const [backups, setBackups] = useState([]);
  const [users, setUsers] = useState([]);
  const [summary, setSummary] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [modalError, setModalError] = useState(null);
  const [searchQuery, setSearchQuery] = useState('');
  const [roleFilter, setRoleFilter] = useState('');
  const [actorUserId, setActorUserId] = useState('');
  const [exportScope, setExportScope] = useState('all');
  const [exportModalOpen, setExportModalOpen] = useState(false);
  const [exportFormat, setExportFormat] = useState('pdf');
  const [exportStart, setExportStart] = useState('');
  const [exportEnd, setExportEnd] = useState('');
  const [exportDateError, setExportDateError] = useState('');
  const [mobileSection, setMobileSection] = useState('backups');
  const [modalOpen, setModalOpen] = useState(false);
  const [backupForm, setBackupForm] = useState({
    fileName: `farmers_profile_${new Date().toISOString().slice(0, 10)}.sql`,
    filePath: '/backups/',
    backupType: 'FULL',
    backupSize: '',
    status: 'COMPLETED',
  });

  const [refreshTick, setRefreshTick] = useState(0);
  const load = useCallback(() => setRefreshTick((n) => n + 1), []);

  useEffect(() => {
    let active = true;
    Promise.resolve().then(async () => {
      if (!active) return;
      setLoading(true);
      setError(null);
      try {
        const [l, b, s, u] = await Promise.all([
          auditApi.listAuditLogs(),
          auditApi.listBackups(),
          auditApi.dashboardSummary(),
          usersApi.list().catch(() => []),
        ]);
        if (!active) return;
        setLogs(l);
        setBackups(b);
        setSummary(s);
        setUsers(u || []);
      } catch (err) {
        if (active) setError(err);
      } finally {
        if (active) setLoading(false);
      }
    });
    return () => { active = false; };
  }, [refreshTick]);

  const usersById = useMemo(
    () => Object.fromEntries(users.map((u) => [u.id, u])),
    [users],
  );

  const actorOptions = useMemo(
    () => users.filter((u) => !roleFilter || (u.roles || []).includes(roleFilter)),
    [users, roleFilter],
  );

  const handleRoleFilterChange = (nextRole) => {
    setRoleFilter(nextRole);
    if (nextRole && actorUserId) {
      const selected = usersById[actorUserId];
      if (!selected || !(selected.roles || []).includes(nextRole)) {
        setActorUserId('');
      }
    }
  };

  const enrichActor = useCallback((item, idKey) => {
    const uid = item[idKey];
    const u = uid ? usersById[uid] : null;
    const roles = u?.roles || [];
    return {
      ...item,
      actorRoles: roles,
      actorName: u ? `${u.fullName} (@${u.username})` : (uid ? String(uid) : 'System'),
      actorRole: roles.length > 0 ? roles.map((r) => t(r)).join(', ') : '—',
    };
  }, [usersById, t]);

  const enrichedBackups = useMemo(
    () => backups.map((b) => enrichActor(b, 'createdBy')),
    [backups, enrichActor],
  );

  const enrichedLogs = useMemo(
    () => logs.map((a) => enrichActor(a, 'userId')),
    [logs, enrichActor],
  );

  const matchesActorFilter = useCallback((item, idKey) => {
    if (roleFilter && !item.actorRoles.includes(roleFilter)) return false;
    if (actorUserId && item[idKey] !== actorUserId) return false;
    return true;
  }, [roleFilter, actorUserId]);

  const filteredBackups = useMemo(() => {
    const q = searchQuery.trim().toLowerCase();
    return enrichedBackups.filter((b) => {
      if (!matchesActorFilter(b, 'createdBy')) return false;
      if (!q) return true;
      return [
        b.fileName,
        b.filePath,
        b.backupType,
        b.status,
        b.actorName,
        b.actorRole,
        b.createdAt,
      ].some((v) => String(v ?? '').toLowerCase().includes(q));
    });
  }, [enrichedBackups, searchQuery, matchesActorFilter]);

  const filteredLogs = useMemo(() => {
    const q = searchQuery.trim().toLowerCase();
    return enrichedLogs.filter((a) => {
      if (!matchesActorFilter(a, 'userId')) return false;
      if (!q) return true;
      return [
        a.action,
        a.entityName,
        a.entityId,
        a.userId,
        a.actorName,
        a.actorRole,
        a.ipAddress,
        a.createdAt,
      ].some((v) => String(v ?? '').toLowerCase().includes(q));
    });
  }, [enrichedLogs, searchQuery, matchesActorFilter]);

  const filterByDateRange = useCallback((rows, startStr, endStr) => {
    if (!startStr && !endStr) return rows;
    const startMs = startStr ? new Date(startStr).getTime() : null;
    const endMs = endStr ? new Date(endStr).getTime() + 59999 : null;
    return rows.filter((item) => {
      if (!item.createdAt) return false;
      const itemMs = new Date(item.createdAt).getTime();
      if (Number.isNaN(itemMs)) return false;
      if (startMs !== null && !Number.isNaN(startMs) && itemMs < startMs) return false;
      if (endMs !== null && !Number.isNaN(endMs) && itemMs > endMs) return false;
      return true;
    });
  }, []);

  const exportBackups = useMemo(
    () => filterByDateRange(filteredBackups, exportStart, exportEnd),
    [filteredBackups, exportStart, exportEnd, filterByDateRange],
  );

  const exportLogs = useMemo(
    () => filterByDateRange(filteredLogs, exportStart, exportEnd),
    [filteredLogs, exportStart, exportEnd, filterByDateRange],
  );

  const buildPayload = useCallback((scope) => {
    const stamp = new Date().toISOString().replace('T', ' ').slice(0, 19);
    const notes = [];
    if (roleFilter) notes.push(`Role: ${t(roleFilter)}`);
    if (actorUserId && usersById[actorUserId]) {
      const u = usersById[actorUserId];
      notes.push(`User: ${u.fullName} (@${u.username})`);
    }
    if (exportStart || exportEnd) {
      notes.push(`Time range: ${exportStart ? exportStart.replace('T', ' ') : 'Beginning'} to ${exportEnd ? exportEnd.replace('T', ' ') : 'Now'}`);
    }
    const rangeNote = notes.length ? ` (${notes.join(' | ')})` : '';
    const backupSection = {
      title: 'Backup Records',
      columns: BACKUP_COLUMNS,
      rows: exportBackups,
    };
    const logSection = {
      title: 'Audit Logs',
      columns: AUDIT_LOG_COLUMNS,
      rows: exportLogs,
    };

    const metrics = scope === 'all' && summary
      ? [
          { label: 'Active Farmers', value: summary.totalActiveFarmers },
          { label: 'Total Kebeles', value: summary.totalKebeles },
          { label: 'Free Collaterals', value: summary.totalFreeCollaterals },
          { label: 'Locked Collaterals', value: summary.totalLockedCollaterals },
          { label: 'Active Loans', value: summary.totalActiveLoans },
          { label: 'Pending Transfers', value: summary.pendingTransfers },
        ]
      : [];

    const scopeMap = {
      all: {
        title: 'Audit & Backup Full Report',
        subtitle: `Super Admin system-wide audit logs, database backup records, and summary metrics.${rangeNote}`,
        sections: [backupSection, logSection],
      },
      backups: {
        title: 'Database Backup Records Report',
        subtitle: `Registered PostgreSQL database backup inventory and statuses.${rangeNote}`,
        sections: [backupSection],
      },
      logs: {
        title: 'System Audit Logs Report',
        subtitle: `System security and entity mutation audit trail.${rangeNote}`,
        sections: [logSection],
      },
    };

    const selected = scopeMap[scope] || scopeMap.all;
    return {
      title: selected.title,
      subtitle: selected.subtitle,
      generatedAt: stamp,
      metrics,
      sections: selected.sections,
    };
  }, [exportBackups, exportLogs, exportStart, exportEnd, roleFilter, actorUserId, usersById, t, summary]);

  const handleExport = (format, scope = exportScope) => {
    try {
      if (exportStart && exportEnd && new Date(exportEnd) < new Date(exportStart)) {
        setExportDateError('Ending time must be on or after starting time.');
        return;
      }
      setExportDateError('');
      const dateStr = new Date().toISOString().slice(0, 10);
      const scopeSlug = scope === 'all' ? 'audit-backups' : scope === 'backups' ? 'backup-records' : 'audit-logs';
      const filename = `${scopeSlug}-${dateStr}`;
      runAuditBackupExport(format, buildPayload(scope), filename);
      toast.success(`Exported report as ${format.toUpperCase()}.`);
      setExportModalOpen(false);
    } catch (err) {
      setError(err);
    }
  };

  const openExportDialog = () => {
    setExportDateError('');
    setExportModalOpen(true);
  };

  const handleCreateBackup = async (e) => {
    e.preventDefault();
    setModalError(null);
    try {
      await auditApi.createBackup({
        ...backupForm,
        backupSize: backupForm.backupSize ? Number(backupForm.backupSize) : null,
      });
      toast.success('Backup record created.');
      setModalOpen(false);
      await load();
    } catch (err) {
      setModalError(err);
    }
  };

  const handleTrashBackup = async (id) => {
    try {
      await auditApi.trashBackup(id);
      toast.success('Backup record moved to Trash.');
      await load();
    } catch (err) {
      setError(err);
    }
  };

  const handleTrashLog = async (id) => {
    try {
      await auditApi.trashAuditLog(id);
      toast.success('Audit log moved to Trash.');
      await load();
    } catch (err) {
      setError(err);
    }
  };

  return (
    <div>
      <PageHeader
        className="mobile-actions-right"
        title={t('auditReports')}
        subtitle="System-wide audit logs, database backup records, and summary metrics."
        actions={(
          <button type="button" className="btn btn-primary" onClick={() => { setModalError(null); setModalOpen(true); }}>
            + Record Backup
          </button>
        )}
      />

      <ErrorAlert error={error} onDismiss={() => setError(null)} />

      {summary && (
        <div className="grid-stats">
          <StatCard label={t('totalActiveFarmers')} value={summary.totalActiveFarmers} />
          <StatCard label={t('totalKebeles')} value={summary.totalKebeles} />
          <StatCard label={t('freeCollaterals')} value={summary.totalFreeCollaterals} />
          <StatCard label={t('lockedCollaterals')} value={summary.totalLockedCollaterals} />
        </div>
      )}

      <div className="card audit-export-card" style={{ marginBottom: 18 }}>
        <div className="card-header" style={{ flexWrap: 'wrap', gap: 12 }}>
          <div>
            <h3 className="card-title">{t('exportCenter')}</h3>
            <div style={{ fontSize: 12.5, color: 'var(--text-secondary)', marginTop: 2 }}>
              Export filtered audit logs and backup records in PDF, DOC, Excel, or CSV by time range.
            </div>
          </div>
          <div className="filter-bar audit-export-filters">
            <input
              type="search"
              className="form-input filter-search"
              placeholder="Filter backups or logs..."
              value={searchQuery}
              onChange={(e) => setSearchQuery(e.target.value)}
            />
            <SearchableSelect
              className="filter-select"
              allowEmpty={false}
              searchable={false}
              ariaLabel="Export scope"
              value={exportScope}
              onChange={setExportScope}
              placeholder={t('exportAll')}
              options={[
                { value: 'all', label: t('exportAll') },
                { value: 'backups', label: `Backup Records (${filteredBackups.length})` },
                { value: 'logs', label: `Audit Logs (${filteredLogs.length})` },
              ]}
            />
            <SearchableSelect
              className="filter-select"
              searchable={false}
              ariaLabel="Role filter"
              value={roleFilter}
              onChange={handleRoleFilterChange}
              placeholder="All Roles"
              options={ROLE_OPTIONS.map((role) => ({ value: role, label: t(role), searchText: role }))}
            />
            <SearchableSelect
              className="filter-select"
              ariaLabel="User filter"
              value={actorUserId}
              onChange={setActorUserId}
              placeholder="All Users"
              searchPlaceholder="Search user name or username..."
              options={actorOptions.map((u) => ({
                value: u.id,
                label: `${u.fullName} (@${u.username})`,
                searchText: `${u.fullName} ${u.username}`,
              }))}
            />
            {(searchQuery || roleFilter || actorUserId) && (
              <button
                type="button"
                className="btn btn-sm btn-secondary"
                onClick={() => {
                  setSearchQuery('');
                  setRoleFilter('');
                  setActorUserId('');
                }}
              >
                {t('clearFilters')}
              </button>
            )}
          </div>
        </div>
        <div className="audit-export-btn-wrap" style={{ display: 'flex', flexWrap: 'wrap', gap: 8, alignItems: 'center' }}>
          <button type="button" className="btn btn-sm btn-primary" onClick={openExportDialog}>
            <DownloadIcon /> Export
          </button>
        </div>
      </div>

      <div className="audit-mobile-tabs" role="tablist" aria-label="Audit & Backup sections">
        <button
          type="button"
          role="tab"
          aria-selected={mobileSection === 'backups'}
          className={`btn btn-sm ${mobileSection === 'backups' ? 'btn-primary' : 'btn-secondary'}`}
          onClick={() => setMobileSection('backups')}
        >
          Backup Records ({filteredBackups.length})
        </button>
        <button
          type="button"
          role="tab"
          aria-selected={mobileSection === 'logs'}
          className={`btn btn-sm ${mobileSection === 'logs' ? 'btn-primary' : 'btn-secondary'}`}
          onClick={() => setMobileSection('logs')}
        >
          Audit Logs ({filteredLogs.length})
        </button>
      </div>

      <div className={`card audit-pane ${mobileSection !== 'backups' ? 'is-hidden-mobile' : ''}`} style={{ marginBottom: 18 }}>
        <div className="card-header" style={{ flexWrap: 'wrap', gap: 10 }}>
          <h3 className="card-title">Backup Records ({filteredBackups.length})</h3>
        </div>
        <DataTable
          loading={loading}
          rows={filteredBackups}
          columns={[
            { key: 'fileName', label: 'File Name' },
            { key: 'filePath', label: 'Path' },
            { key: 'backupType', label: 'Type' },
            { key: 'status', label: t('status'), render: (b) => <StatusBadge value={b.status} /> },
            { key: 'createdAt', label: 'Created At' },
            {
              key: 'actions',
              label: t('actions'),
              render: (b) => (
                <button
                  type="button"
                  className="icon-action-btn danger"
                  onClick={() => handleTrashBackup(b.id)}
                  title={t('moveToTrash')}
                  aria-label={t('moveToTrash')}
                >
                  <TrashIcon size={14} />
                </button>
              ),
            },
          ]}
        />
      </div>

      <div className={`card audit-pane ${mobileSection !== 'logs' ? 'is-hidden-mobile' : ''}`}>
        <div className="card-header" style={{ flexWrap: 'wrap', gap: 10 }}>
          <h3 className="card-title">Audit Logs ({filteredLogs.length})</h3>
        </div>
        <DataTable
          loading={loading}
          rows={filteredLogs}
            columns={[
            { key: 'action', label: 'Action', render: (a) => <StatusBadge value={a.action} /> },
            { key: 'actorName', label: 'Actor' },
            { key: 'actorRole', label: 'Role' },
            { key: 'entityName', label: 'Entity' },
            { key: 'entityId', label: 'Entity ID' },
            { key: 'ipAddress', label: 'IP Address' },
            { key: 'createdAt', label: 'Timestamp' },
            {
              key: 'actions',
              label: t('actions'),
              render: (a) => (
                <button
                  type="button"
                  className="icon-action-btn danger"
                  onClick={() => handleTrashLog(a.id)}
                  title={t('moveToTrash')}
                  aria-label={t('moveToTrash')}
                >
                  <TrashIcon size={14} />
                </button>
              ),
            },
          ]}
        />
      </div>

      <Modal
        open={exportModalOpen}
        title="Export Audit & Backup Report"
        onClose={() => setExportModalOpen(false)}
        footer={(
          <>
            <button type="button" className="btn btn-secondary" onClick={() => setExportModalOpen(false)}>{t('cancel')}</button>
            <button type="submit" form="export-report-form" className="btn btn-primary">
              <DownloadIcon /> Export {exportFormat.toUpperCase()}
            </button>
          </>
        )}
      >
        <form
          id="export-report-form"
          onSubmit={(e) => {
            e.preventDefault();
            handleExport(exportFormat, exportScope);
          }}
          style={{ display: 'grid', gap: 14 }}
        >
          <ErrorAlert error={exportDateError} onDismiss={() => setExportDateError('')} />
          <div className="form-grid">
            <FormField label="Report Scope">
              <SearchableSelect
                allowEmpty={false}
                searchable={false}
                value={exportScope}
                onChange={setExportScope}
                placeholder={t('exportAll')}
                options={[
                  { value: 'all', label: t('exportAll') },
                  { value: 'backups', label: `Backup Records (${exportBackups.length})` },
                  { value: 'logs', label: `Audit Logs (${exportLogs.length})` },
                ]}
              />
            </FormField>
            <FormField label="Export Format">
              <SearchableSelect
                allowEmpty={false}
                searchable={false}
                value={exportFormat}
                onChange={setExportFormat}
                placeholder="Select Format"
                options={[
                  { value: 'pdf', label: `${t('exportPdf')} (.pdf)` },
                  { value: 'doc', label: `${t('exportDoc')} (.doc)` },
                  { value: 'excel', label: `${t('exportExcel')} (.xls)` },
                  { value: 'csv', label: `${t('exportCsv')} (.csv)` },
                ]}
              />
            </FormField>
            <FormField label="Actor Role">
              <SearchableSelect
                searchable={false}
                value={roleFilter}
                onChange={handleRoleFilterChange}
                placeholder="All Roles"
                options={ROLE_OPTIONS.map((role) => ({ value: role, label: t(role), searchText: role }))}
              />
            </FormField>
            <FormField label="Specific User (Optional)">
              <SearchableSelect
                value={actorUserId}
                onChange={setActorUserId}
                placeholder="All Users"
                searchPlaceholder="Search user name or username..."
                options={actorOptions.map((u) => ({
                  value: u.id,
                  label: `${u.fullName} (@${u.username})`,
                  searchText: `${u.fullName} ${u.username}`,
                }))}
              />
            </FormField>
            <FormField label="Starting Time">
              <input
                type="datetime-local"
                className="form-input"
                value={exportStart}
                onChange={(e) => {
                  setExportDateError('');
                  setExportStart(e.target.value);
                }}
              />
            </FormField>
            <FormField label="Ending Time">
              <input
                type="datetime-local"
                className="form-input"
                value={exportEnd}
                onChange={(e) => {
                  setExportDateError('');
                  setExportEnd(e.target.value);
                }}
              />
            </FormField>
          </div>
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 8, fontSize: 12.5, color: 'var(--text-secondary)' }}>
            <span>
              Matching records: <strong>{exportBackups.length}</strong> backup(s), <strong>{exportLogs.length}</strong> audit log(s)
              {!exportStart && !exportEnd ? ' (all time)' : ''}
            </span>
            {(exportStart || exportEnd) && (
              <button
                type="button"
                className="btn btn-sm btn-secondary"
                onClick={() => {
                  setExportStart('');
                  setExportEnd('');
                  setExportDateError('');
                }}
              >
                Clear Time Range
              </button>
            )}
          </div>
        </form>
      </Modal>

      <Modal
        open={modalOpen}
        title="Create Backup Record"
        onClose={() => { setModalOpen(false); setModalError(null); }}
        footer={(
          <>
            <button type="button" className="btn btn-secondary" onClick={() => setModalOpen(false)}>{t('cancel')}</button>
            <button type="submit" form="backup-form" className="btn btn-primary">{t('save')}</button>
          </>
        )}
      >
        <ErrorAlert error={modalError} onDismiss={() => setModalError(null)} />
        <form id="backup-form" onSubmit={handleCreateBackup} className="form-grid">
          <FormField label="File Name">
            <input className="form-input" value={backupForm.fileName} onChange={(e) => setBackupForm({ ...backupForm, fileName: e.target.value })} required />
          </FormField>
          <FormField label="File Path">
            <input className="form-input" value={backupForm.filePath} onChange={(e) => setBackupForm({ ...backupForm, filePath: e.target.value })} required />
          </FormField>
          <FormField label="Backup Type">
            <input className="form-input" value={backupForm.backupType} onChange={(e) => setBackupForm({ ...backupForm, backupType: e.target.value })} />
          </FormField>
          <FormField label="Backup Size (Bytes)">
            <input type="number" min="0" className="form-input" value={backupForm.backupSize} onChange={(e) => setBackupForm({ ...backupForm, backupSize: e.target.value })} placeholder="e.g. 52428800" />
          </FormField>
          <FormField label="Status">
            <SearchableSelect
              allowEmpty={false}
              searchable={false}
              value={backupForm.status}
              onChange={(val) => setBackupForm({ ...backupForm, status: val })}
              placeholder="Select Status"
              options={['COMPLETED', 'IN_PROGRESS', 'FAILED']}
            />
          </FormField>
        </form>
      </Modal>
    </div>
  );
}
