import { useCallback, useEffect, useMemo, useState } from 'react';
import { bankApi, locationsApi, notificationsApi } from '../services/api';
import { useAuth, useLanguage, useToast } from '../hooks/useApp';
import { ErrorAlert, FilterBar, FormField, PageHeader, StatusBadge } from '../components/CommonUi';
import { TrashIcon } from '../components/Icons';
import { Modal } from '../components/Modal';
import { SearchableSelect } from '../components/SearchableSelect';
import { matchesQuery } from '../utils/filterUtils';

export function NotificationsPage() {
  const { hasRole } = useAuth();
  const { t } = useLanguage();
  const toast = useToast();

  const [notifications, setNotifications] = useState([]);
  const [announcements, setAnnouncements] = useState([]);
  const [unreadOnly, setUnreadOnly] = useState(false);
  const [notifQuery, setNotifQuery] = useState('');
  const [announceQuery, setAnnounceQuery] = useState('');
  const [announceRoleFilter, setAnnounceRoleFilter] = useState('');
  const [mobileTab, setMobileTab] = useState('notifications');
  const [error, setError] = useState(null);
  const [modalError, setModalError] = useState(null);
  const [modalOpen, setModalOpen] = useState(false);
  const [kebeles, setKebeles] = useState([]);
  const [banks, setBanks] = useState([]);
  const [form, setForm] = useState({
    title: '',
    message: '',
    targetRole: '',
    targetKebeleId: '',
    targetBankId: '',
  });

  const [refreshTick, setRefreshTick] = useState(0);
  const load = useCallback(() => setRefreshTick((n) => n + 1), []);

  const filteredNotifications = useMemo(() => (
    notifications.filter((n) => matchesQuery(n, notifQuery, ['title', 'message', 'notificationType']))
  ), [notifications, notifQuery]);

  const filteredAnnouncements = useMemo(() => announcements.filter((a) => {
    if (announceRoleFilter && a.targetRole !== announceRoleFilter) return false;
    return matchesQuery(a, announceQuery, ['title', 'message', 'targetRole']);
  }), [announcements, announceRoleFilter, announceQuery]);

  useEffect(() => {
    let active = true;
    Promise.resolve().then(async () => {
      if (!active) return;
      setError(null);
      try {
        const [n, a] = await Promise.all([
          notificationsApi.listNotifications(unreadOnly),
          notificationsApi.listAnnouncements(),
        ]);
        if (!active) return;
        setNotifications(n);
        setAnnouncements(a);
      } catch (err) {
        if (active) setError(err);
      }
    });
    return () => { active = false; };
  }, [unreadOnly, refreshTick]);

  const openAnnouncementModal = async () => {
    setModalError(null);
    setModalOpen(true);
    try {
      const [k, b] = await Promise.all([
        locationsApi.listKebeles().catch(() => []),
        bankApi.listBanks().catch(() => []),
      ]);
      setKebeles(k);
      setBanks(b);
    } catch {
      // ignore optional dropdown load failures
    }
  };

  const handleMarkNotifRead = async (id) => {
    try {
      await notificationsApi.markNotificationRead(id);
      await load();
    } catch (err) {
      setError(err);
    }
  };

  const handleMarkAnnouncementRead = async (id) => {
    try {
      await notificationsApi.markAnnouncementRead(id);
      await load();
    } catch (err) {
      setError(err);
    }
  };

  const handleTrashNotif = async (id) => {
    try {
      await notificationsApi.trashNotification(id);
      toast.success('Moved to Trash.');
      await load();
    } catch (err) {
      setError(err);
    }
  };

  const handleTrashAnnouncement = async (id) => {
    try {
      await notificationsApi.trashAnnouncement(id);
      toast.success('Announcement moved to Trash.');
      await load();
    } catch (err) {
      setError(err);
    }
  };

  const handleCreateAnnouncement = async (e) => {
    e.preventDefault();
    setModalError(null);
    try {
      await notificationsApi.createAnnouncement({
        title: form.title,
        message: form.message,
        targetRole: form.targetRole || null,
        targetKebeleId: form.targetKebeleId || null,
        targetBankId: form.targetBankId || null,
      });
      toast.success('Announcement published.');
      setModalOpen(false);
      setForm({ title: '', message: '', targetRole: '', targetKebeleId: '', targetBankId: '' });
      await load();
    } catch (err) {
      setModalError(err);
    }
  };

  return (
    <div>
      <PageHeader
        className="notif-page-header"
        title={t('notifications')}
        actions={hasRole('SUPER_ADMIN') && (
          <button
            type="button"
            className="btn btn-primary btn-sm notif-publish-btn"
            onClick={openAnnouncementModal}
            aria-label="Publish Announcement"
            title="Publish Announcement"
          >
            <span>+</span>
            <span className="notif-publish-label"> Publish Announcement</span>
          </button>
        )}
      />

      <ErrorAlert error={error} onDismiss={() => setError(null)} />

      <div className="notif-mobile-tabs" role="tablist" aria-label="Notifications sections">
        <button
          type="button"
          role="tab"
          aria-selected={mobileTab === 'notifications'}
          className={`btn btn-sm ${mobileTab === 'notifications' ? 'btn-primary' : 'btn-secondary'}`}
          onClick={() => setMobileTab('notifications')}
        >
          My Notifications ({filteredNotifications.length})
        </button>
        <button
          type="button"
          role="tab"
          aria-selected={mobileTab === 'announcements'}
          className={`btn btn-sm ${mobileTab === 'announcements' ? 'btn-primary' : 'btn-secondary'}`}
          onClick={() => setMobileTab('announcements')}
        >
          Announcements ({filteredAnnouncements.length})
        </button>
      </div>

      <div className="grid-2">
        <div className={`card notif-pane ${mobileTab !== 'notifications' ? 'is-hidden-mobile' : ''}`}>
          <div className="card-header" style={{ flexWrap: 'wrap', gap: 8 }}>
            <h3 className="card-title">My Notifications ({filteredNotifications.length})</h3>
            <div className="notif-filter-row" style={{ display: 'flex', flexWrap: 'wrap', gap: 8, alignItems: 'center', maxWidth: '100%' }}>
              <FilterBar
                searchValue={notifQuery}
                onSearchChange={setNotifQuery}
                searchPlaceholder="Filter notifications..."
                hasActiveFilter={Boolean(notifQuery)}
                onClear={() => setNotifQuery('')}
              />
              <label className="notif-unread-label" style={{ display: 'flex', alignItems: 'center', gap: 5, fontSize: 12 }}>
                <input type="checkbox" checked={unreadOnly} onChange={(e) => setUnreadOnly(e.target.checked)} />
                <span>Unread only</span>
              </label>
            </div>
          </div>
          {filteredNotifications.length === 0 ? (
            <p style={{ color: 'var(--text-muted)', fontSize: 12.5, margin: 0 }}>{t('noData')}</p>
          ) : (
            <div className="notif-feed-list">
              {filteredNotifications.map((n) => (
                <div key={n.id} className={`notif-feed-item ${n.isRead ? '' : 'is-unread'}`}>
                  <div className="notif-feed-head">
                    <strong className="notif-feed-title">{n.title}</strong>
                    <div style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
                      <StatusBadge value={n.isRead ? 'SYNCED' : 'PENDING'} label={n.isRead ? 'Read' : 'Unread'} />
                      <button
                        type="button"
                        className="icon-action-btn danger"
                        onClick={() => handleTrashNotif(n.id)}
                        title={t('moveToTrash')}
                        aria-label={t('moveToTrash')}
                      >
                        <TrashIcon size={14} />
                      </button>
                    </div>
                  </div>
                  <p className="notif-feed-msg">{n.message}</p>
                  <div className="notif-feed-meta">
                    <span>{n.notificationType} • {n.createdAt}</span>
                    {!n.isRead && (
                      <button type="button" className="btn btn-sm btn-secondary" onClick={() => handleMarkNotifRead(n.id)}>
                        Mark read
                      </button>
                    )}
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>

        <div className={`card notif-pane ${mobileTab !== 'announcements' ? 'is-hidden-mobile' : ''}`}>
          <div className="card-header" style={{ flexWrap: 'wrap', gap: 8 }}>
            <h3 className="card-title">Announcements ({filteredAnnouncements.length})</h3>
            <FilterBar
              searchValue={announceQuery}
              onSearchChange={setAnnounceQuery}
              searchPlaceholder="Filter announcements..."
              hasActiveFilter={Boolean(announceQuery || announceRoleFilter)}
              onClear={() => {
                setAnnounceQuery('');
                setAnnounceRoleFilter('');
              }}
              selects={[
                {
                  key: 'targetRole',
                  ariaLabel: 'Announcement role filter',
                  value: announceRoleFilter,
                  onChange: setAnnounceRoleFilter,
                  searchable: false,
                  options: [
                    { value: '', label: 'All Roles' },
                    { value: 'DA', label: 'DA' },
                    { value: 'BANK_SUPER_OFFICER', label: 'BANK_SUPER_OFFICER' },
                    { value: 'BANK_SUB_OFFICER', label: 'BANK_SUB_OFFICER' },
                    { value: 'FARMER', label: 'FARMER' },
                  ],
                },
              ]}
            />
          </div>
          {filteredAnnouncements.length === 0 ? (
            <p style={{ color: 'var(--text-muted)', fontSize: 12.5, margin: 0 }}>{t('noData')}</p>
          ) : (
            <div className="notif-feed-list">
              {filteredAnnouncements.map((a) => (
                <div key={a.id} className="notif-feed-item">
                  <div className="notif-feed-head">
                    <strong className="notif-feed-title">{a.title}</strong>
                    <div style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
                      {a.targetRole && <StatusBadge value={a.targetRole} />}
                      {hasRole('SUPER_ADMIN') && (
                        <button
                          type="button"
                          className="icon-action-btn danger"
                          onClick={() => handleTrashAnnouncement(a.id)}
                          title={t('moveToTrash')}
                          aria-label={t('moveToTrash')}
                        >
                          <TrashIcon size={14} />
                        </button>
                      )}
                    </div>
                  </div>
                  <p className="notif-feed-msg">{a.message}</p>
                  <div className="notif-feed-meta">
                    <span>{a.createdAt}</span>
                    {!a.isRead ? (
                      <button type="button" className="btn btn-sm btn-secondary" onClick={() => handleMarkAnnouncementRead(a.id)}>
                        Mark read
                      </button>
                    ) : <StatusBadge value="SYNCED" label="Read" />}
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>
      </div>

      <Modal
        open={modalOpen}
        title="Publish Announcement"
        onClose={() => { setModalOpen(false); setModalError(null); }}
        footer={(
          <>
            <button type="button" className="btn btn-secondary" onClick={() => setModalOpen(false)}>{t('cancel')}</button>
            <button type="submit" form="announcement-form" className="btn btn-primary">{t('save')}</button>
          </>
        )}
      >
        <ErrorAlert error={modalError} onDismiss={() => setModalError(null)} />
        <form id="announcement-form" onSubmit={handleCreateAnnouncement} className="form-grid">
          <FormField label="Title" full>
            <input className="form-input" value={form.title} onChange={(e) => setForm({ ...form, title: e.target.value })} required />
          </FormField>
          <FormField label="Message" full>
            <textarea className="form-textarea" rows={3} value={form.message} onChange={(e) => setForm({ ...form, message: e.target.value })} required />
          </FormField>
          <FormField label="Target Role (Optional)">
            <SearchableSelect
              searchable={false}
              value={form.targetRole}
              onChange={(val) => setForm({ ...form, targetRole: val })}
              placeholder="All Roles"
              options={['DA', 'BANK_SUPER_OFFICER', 'BANK_SUB_OFFICER', 'FARMER'].map((r) => ({
                value: r,
                label: t(r),
                searchText: r,
              }))}
            />
          </FormField>
          <FormField label="Target Kebele (Optional)">
            <SearchableSelect
              value={form.targetKebeleId}
              onChange={(val) => setForm({ ...form, targetKebeleId: val })}
              placeholder="All Kebeles"
              searchPlaceholder="Search kebele..."
              options={kebeles.map((k) => ({ value: k.id, label: k.name, searchText: k.kebeleCode }))}
            />
          </FormField>
          <FormField label="Target Bank (Optional)" full>
            <SearchableSelect
              value={form.targetBankId}
              onChange={(val) => setForm({ ...form, targetBankId: val })}
              placeholder="All Banks"
              searchPlaceholder="Search bank..."
              options={banks.map((b) => ({ value: b.id, label: b.bankName, searchText: b.bankCode }))}
            />
          </FormField>
        </form>
      </Modal>
    </div>
  );
}
