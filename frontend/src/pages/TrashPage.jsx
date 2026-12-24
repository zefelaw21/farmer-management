import { useCallback, useEffect, useMemo, useState } from 'react';
import { auditApi, farmersApi, notificationsApi } from '../services/api';
import { useAuth, useLanguage, useToast } from '../hooks/useApp';
import { ErrorAlert, FilterBar, PageHeader, StatusBadge } from '../components/CommonUi';
import { DataTable } from '../components/DataTable';
import { RestoreIcon, TrashIcon } from '../components/Icons';
import { ConfirmDialog } from '../components/Modal';
import { matchesQuery } from '../utils/filterUtils';

export function TrashPage() {
  const { hasRole } = useAuth();
  const { t } = useLanguage();
  const toast = useToast();
  const isSuperAdmin = hasRole('SUPER_ADMIN');

  const [activeTab, setActiveTab] = useState('notifications');
  const [query, setQuery] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);

  const [notifications, setNotifications] = useState([]);
  const [announcements, setAnnouncements] = useState([]);
  const [backups, setBackups] = useState([]);
  const [auditLogs, setAuditLogs] = useState([]);
  const [deletedFarmers, setDeletedFarmers] = useState([]);
  const [deleteTarget, setDeleteTarget] = useState(null);

  const [refreshTick, setRefreshTick] = useState(0);
  const load = useCallback(() => setRefreshTick((n) => n + 1), []);

  useEffect(() => {
    let active = true;
    Promise.resolve().then(async () => {
      if (!active) return;
      setLoading(true);
      setError(null);
      try {
        const [trashedNotifs, trashedAnnouncements, trashedBackups, trashedLogs, trashedFarmers] = await Promise.all([
          notificationsApi.listTrashedNotifications(),
          isSuperAdmin ? notificationsApi.listTrashedAnnouncements() : Promise.resolve([]),
          isSuperAdmin ? auditApi.listTrashedBackups() : Promise.resolve([]),
          isSuperAdmin ? auditApi.listTrashedAuditLogs() : Promise.resolve([]),
          isSuperAdmin ? farmersApi.listDeleted() : Promise.resolve([]),
        ]);
        if (!active) return;
        setNotifications(Array.isArray(trashedNotifs) ? trashedNotifs : []);
        setAnnouncements(Array.isArray(trashedAnnouncements) ? trashedAnnouncements : []);
        setBackups(Array.isArray(trashedBackups) ? trashedBackups : []);
        setAuditLogs(Array.isArray(trashedLogs) ? trashedLogs : []);
        setDeletedFarmers(Array.isArray(trashedFarmers) ? trashedFarmers : []);
      } catch (err) {
        if (active) setError(err);
      } finally {
        if (active) setLoading(false);
      }
    });
    return () => { active = false; };
  }, [isSuperAdmin, refreshTick]);

  const filteredNotifications = useMemo(() => (
    notifications.filter((n) => matchesQuery(n, query, ['title', 'message', 'notificationType']))
  ), [notifications, query]);

  const filteredAnnouncements = useMemo(() => (
    announcements.filter((a) => matchesQuery(a, query, ['title', 'message', 'targetRole']))
  ), [announcements, query]);

  const filteredBackups = useMemo(() => (
    backups.filter((b) => matchesQuery(b, query, ['fileName', 'filePath', 'backupType', 'status']))
  ), [backups, query]);

  const filteredAuditLogs = useMemo(() => (
    auditLogs.filter((l) => matchesQuery(l, query, ['action', 'entityName', 'ipAddress']))
  ), [auditLogs, query]);

  const filteredFarmers = useMemo(() => (
    deletedFarmers.filter((f) => matchesQuery(f, query, ['firstName', 'lastName', 'currentFarmerCode', 'primaryPhone', 'currentKebeleName']))
  ), [deletedFarmers, query]);

  const handleRestore = async (kind, id) => {
    try {
      if (kind === 'notification') await notificationsApi.restoreNotification(id);
      if (kind === 'announcement') await notificationsApi.restoreAnnouncement(id);
      if (kind === 'backup') await auditApi.restoreBackup(id);
      if (kind === 'log') await auditApi.restoreAuditLog(id);
      if (kind === 'farmer') await farmersApi.restore(id);
      toast.success('Item restored.');
      await load();
    } catch (err) {
      setError(err);
    }
  };

  const handleConfirmPermanentDelete = async () => {
    if (!deleteTarget) return;
    try {
      const { kind, id } = deleteTarget;
      if (kind === 'notification') await notificationsApi.permanentDeleteNotification(id);
      if (kind === 'announcement') await notificationsApi.permanentDeleteAnnouncement(id);
      if (kind === 'backup') await auditApi.permanentDeleteBackup(id);
      if (kind === 'log') await auditApi.permanentDeleteAuditLog(id);
      if (kind === 'farmer') await farmersApi.permanentDelete(id, true);
      toast.success('Item permanently deleted.');
      setDeleteTarget(null);
      await load();
    } catch (err) {
      setError(err);
      setDeleteTarget(null);
    }
  };

  const renderActions = (kind, row, label) => (
    <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
      <button
        type="button"
        className="btn btn-sm btn-secondary"
        onClick={() => handleRestore(kind, row.id)}
      >
        <RestoreIcon size={14} /> {t('restore')}
      </button>
      <button
        type="button"
        className="btn btn-sm btn-danger"
        onClick={() => setDeleteTarget({ kind, id: row.id, label })}
      >
        <TrashIcon size={14} /> {t('permanentDelete')}
      </button>
    </div>
  );

  const tabs = [
    { key: 'notifications', label: `${t('notifications')} (${filteredNotifications.length})` },
    ...(isSuperAdmin
      ? [
        { key: 'announcements', label: `${t('announcements')} (${filteredAnnouncements.length})` },
        { key: 'backups', label: `${t('backupRecords')} (${filteredBackups.length})` },
        { key: 'logs', label: `${t('auditLogs')} (${filteredAuditLogs.length})` },
        { key: 'farmers', label: `${t('farmers')} (${filteredFarmers.length})` },
      ]
      : []),
  ];

  const currentTab = tabs.some((tb) => tb.key === activeTab) ? activeTab : 'notifications';

  return (
    <div>
      <PageHeader
        title={t('trash')}
        subtitle="Restore trashed notifications, announcements, backups, and audit logs or delete them permanently."
      />
      <ErrorAlert error={error} onDismiss={() => setError(null)} />

      <div className="tabs" role="tablist" aria-label="Trash categories">
        {tabs.map((tb) => (
          <button
            key={tb.key}
            type="button"
            role="tab"
            aria-selected={currentTab === tb.key}
            className={`tab-btn ${currentTab === tb.key ? 'active' : ''}`}
            onClick={() => setActiveTab(tb.key)}
          >
            {tb.label}
          </button>
        ))}
      </div>

      <div className="card">
        <div className="card-header" style={{ flexWrap: 'wrap', gap: 10 }}>
          <h3 className="card-title">{tabs.find((tb) => tb.key === currentTab)?.label}</h3>
          <FilterBar
            searchValue={query}
            onSearchChange={setQuery}
            searchPlaceholder={t('filterPlaceholder')}
            hasActiveFilter={Boolean(query)}
            onClear={() => setQuery('')}
          />
        </div>

        {currentTab === 'notifications' && (
          <DataTable
            loading={loading}
            rows={filteredNotifications}
            emptyMessage={t('noData')}
            columns={[
              { key: 'title', label: 'Title' },
              { key: 'message', label: 'Message' },
              { key: 'notificationType', label: 'Type', render: (n) => <StatusBadge value={n.notificationType || 'INFO'} /> },
              { key: 'deletedAt', label: t('deletedAt') },
              {
                key: 'actions',
                label: t('actions'),
                render: (n) => renderActions('notification', n, n.title),
              },
            ]}
          />
        )}

        {currentTab === 'announcements' && isSuperAdmin && (
          <DataTable
            loading={loading}
            rows={filteredAnnouncements}
            emptyMessage={t('noData')}
            columns={[
              { key: 'title', label: 'Title' },
              { key: 'message', label: 'Message' },
              { key: 'targetRole', label: 'Target Role', render: (a) => (a.targetRole ? <StatusBadge value={a.targetRole} /> : 'All Roles') },
              { key: 'deletedAt', label: t('deletedAt') },
              {
                key: 'actions',
                label: t('actions'),
                render: (a) => renderActions('announcement', a, a.title),
              },
            ]}
          />
        )}

        {currentTab === 'backups' && isSuperAdmin && (
          <DataTable
            loading={loading}
            rows={filteredBackups}
            emptyMessage={t('noData')}
            columns={[
              { key: 'fileName', label: 'File Name' },
              { key: 'filePath', label: 'Path' },
              { key: 'backupType', label: 'Type' },
              { key: 'status', label: t('status'), render: (b) => <StatusBadge value={b.status} /> },
              { key: 'deletedAt', label: t('deletedAt') },
              {
                key: 'actions',
                label: t('actions'),
                render: (b) => renderActions('backup', b, b.fileName),
              },
            ]}
          />
        )}

        {currentTab === 'logs' && isSuperAdmin && (
          <DataTable
            loading={loading}
            rows={filteredAuditLogs}
            emptyMessage={t('noData')}
            columns={[
              { key: 'action', label: 'Action', render: (l) => <StatusBadge value={l.action} /> },
              { key: 'entityName', label: 'Entity' },
              { key: 'entityId', label: 'Entity ID' },
              { key: 'ipAddress', label: 'IP Address' },
              { key: 'deletedAt', label: t('deletedAt') },
              {
                key: 'actions',
                label: t('actions'),
                render: (l) => renderActions('log', l, `${l.action} (${l.entityName})`),
              },
            ]}
          />
        )}

        {currentTab === 'farmers' && isSuperAdmin && (
          <DataTable
            loading={loading}
            rows={filteredFarmers}
            emptyMessage={t('noData')}
            columns={[
              { key: 'currentFarmerCode', label: t('farmerCode') },
              {
                key: 'fullName',
                label: t('fullName'),
                render: (f) => `${f.firstName || ''} ${f.middleName || ''} ${f.lastName || ''}`.trim(),
              },
              { key: 'currentKebeleName', label: t('kebele') },
              { key: 'deletedAt', label: t('deletedAt') },
              {
                key: 'actions',
                label: t('actions'),
                render: (f) => renderActions('farmer', f, `${f.firstName} ${f.lastName || ''}`.trim()),
              },
            ]}
          />
        )}
      </div>

      <ConfirmDialog
        open={Boolean(deleteTarget)}
        title={t('permanentDelete')}
        message={`Permanently delete "${deleteTarget?.label || ''}"? This cannot be undone.`}
        danger
        confirmLabel={t('permanentDelete')}
        onConfirm={handleConfirmPermanentDelete}
        onCancel={() => setDeleteTarget(null)}
      />
    </div>
  );
}
