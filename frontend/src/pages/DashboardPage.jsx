import { useEffect, useMemo, useState } from 'react';
import { Link } from '../router';
import { auditApi, bankApi, notificationsApi, syncApi } from '../services/api';
import { useAuth, useLanguage, useOffline } from '../hooks/useApp';
import { ErrorAlert, FilterBar, LoadingState, PageHeader, StatCard, StatusBadge } from '../components/CommonUi';
import { BankIcon, BellIcon, SproutIcon, SyncIcon, WalletIcon } from '../components/Icons';
import { matchesQuery } from '../utils/filterUtils';

export function DashboardPage() {
  const { user, officerProfile, roles, hasAnyRole, hasRole } = useAuth();
  const { t } = useLanguage();
  const { pendingCount, isOnline } = useOffline();

  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [summary, setSummary] = useState(null);
  const [bankReport, setBankReport] = useState(null);
  const [unreadNotifications, setUnreadNotifications] = useState([]);
  const [backendPendingSync, setBackendPendingSync] = useState([]);
  const [notifQuery, setNotifQuery] = useState('');
  const [activePanel, setActivePanel] = useState('notifications');

  useEffect(() => {
    let active = true;
    async function load() {
      setLoading(true);
      setError(null);
      try {
        const tasks = [notificationsApi.listNotifications(true).catch(() => [])];
        if (hasAnyRole('SUPER_ADMIN', 'DA', 'BANK_SUPER_OFFICER', 'BANK_SUB_OFFICER')) {
          tasks.push(auditApi.dashboardSummary());
        } else {
          tasks.push(Promise.resolve(null));
        }

        if (hasAnyRole('BANK_SUPER_OFFICER', 'BANK_SUB_OFFICER') && officerProfile?.bankId) {
          tasks.push(bankApi.portfolioSummary(officerProfile.bankId));
        } else {
          tasks.push(Promise.resolve(null));
        }

        if (hasAnyRole('DA', 'SUPER_ADMIN')) {
          tasks.push(syncApi.listMyPending().catch(() => []));
        } else {
          tasks.push(Promise.resolve([]));
        }

        const [notifs, dash, bankSummary, pendingSyncRows] = await Promise.all(tasks);
        if (!active) return;
        setUnreadNotifications(notifs || []);
        setSummary(dash);
        setBankReport(bankSummary);
        setBackendPendingSync(pendingSyncRows || []);
      } catch (err) {
        if (active) setError(err);
      } finally {
        if (active) setLoading(false);
      }
    }
    load();
    return () => {
      active = false;
    };
  }, [hasAnyRole, officerProfile]);

  const filteredNotifications = useMemo(() => (
    unreadNotifications.filter((n) => matchesQuery(n, notifQuery, ['title', 'message', 'notificationType']))
  ), [unreadNotifications, notifQuery]);

  return (
    <div>
      <PageHeader
        title={`${t('dashboard')} — ${user?.fullName || user?.username}`}
        subtitle={`${roles.map((r) => t(r)).join(' • ')}${officerProfile ? ` • ${officerProfile.bankName} (${officerProfile.branchName})` : ''}`}
      />

      <ErrorAlert error={error} onDismiss={() => setError(null)} />

      {loading ? <LoadingState /> : (
        <>
          {hasRole('FARMER') && !hasAnyRole('SUPER_ADMIN', 'DA', 'BANK_SUPER_OFFICER', 'BANK_SUB_OFFICER') && (
            <div className="card" style={{ marginBottom: 14 }}>
              <h3 className="card-title">{t('farmerPortalTitle')}</h3>
              <p style={{ color: 'var(--text-secondary)', fontSize: 13 }}>{t('farmerPortalSubtitle')}</p>
              <Link to="/farmer-view" className="btn btn-sm btn-primary">{t('farmerView')}</Link>
            </div>
          )}

          {summary && hasAnyRole('SUPER_ADMIN', 'DA') && (
            <div className="grid-stats">
              <StatCard label={t('totalActiveFarmers')} value={summary.totalActiveFarmers} icon={<SproutIcon />} to="/farmers" />
              <StatCard
                label={t('totalKebeles')}
                value={summary.totalKebeles}
                icon={<SproutIcon />}
                to={hasRole('SUPER_ADMIN') ? '/locations' : undefined}
              />
              <StatCard label={t('freeCollaterals')} value={summary.totalFreeCollaterals} icon={<WalletIcon />} to="/farmers" />
              <StatCard
                label={t('lockedCollaterals')}
                value={summary.totalLockedCollaterals}
                icon={<WalletIcon />}
                to={hasRole('SUPER_ADMIN') ? '/loans' : '/farmers'}
              />
              <StatCard
                label={t('totalActiveLoans')}
                value={summary.totalActiveLoans}
                icon={<BankIcon />}
                to={hasRole('SUPER_ADMIN') ? '/loans' : undefined}
              />
              {hasRole('SUPER_ADMIN') && (
                <StatCard
                  label={t('outstandingBalance')}
                  value={`${Number(summary.totalOutstandingLoanBalance || 0).toLocaleString()} ETB`}
                  icon={<WalletIcon />}
                  to="/loans"
                />
              )}
              <StatCard label={t('pendingTransfers')} value={summary.pendingTransfers} icon={<SyncIcon />} to="/transfers" />
              <StatCard label={t('pendingSuggestions')} value={summary.pendingPriceSuggestions} icon={<BellIcon />} to="/market-prices" />
              <StatCard
                label={t('pendingSync')}
                value={pendingCount + backendPendingSync.length}
                hint={`Local: ${pendingCount} • Server: ${backendPendingSync.length}`}
                icon={<SyncIcon />}
                to="/offline-sync"
              />
            </div>
          )}

          {bankReport && hasAnyRole('BANK_SUPER_OFFICER', 'BANK_SUB_OFFICER') && (
            <div className="grid-stats">
              <StatCard label={t('pendingApplications')} value={bankReport.pendingApplications} icon={<BankIcon />} to="/loan-applications" />
              <StatCard label={t('approvedApplications')} value={bankReport.approvedApplications} icon={<BankIcon />} to="/loan-applications" />
              <StatCard label={t('totalActiveLoans')} value={bankReport.activeLoans} icon={<WalletIcon />} to="/loans" />
              <StatCard label={t('paidLoans')} value={bankReport.paidLoans} icon={<WalletIcon />} to="/loans" />
              <StatCard label={t('totalDisbursed')} value={Number(bankReport.totalDisbursedAmount || 0).toLocaleString()} icon={<WalletIcon />} to="/bank-reports" />
              <StatCard label={t('outstandingBalance')} value={Number(bankReport.totalOutstandingBalance || 0).toLocaleString()} icon={<WalletIcon />} to="/loans" />
            </div>
          )}

          {summary && hasAnyRole('BANK_SUPER_OFFICER', 'BANK_SUB_OFFICER') && !bankReport && (
            <div className="alert alert-warning">
              No active bank officer profile is assigned to your user yet. Ask a Super Admin or Bank Super Officer to assign your bank & branch.
            </div>
          )}

          <div className="dash-mobile-tabs" role="tablist" aria-label="Dashboard panels">
            <button
              type="button"
              role="tab"
              aria-selected={activePanel === 'notifications'}
              className={`btn btn-sm ${activePanel === 'notifications' ? 'btn-primary' : 'btn-secondary'}`}
              onClick={() => setActivePanel('notifications')}
            >
              {t('notifications')} ({filteredNotifications.length})
            </button>
            <button
              type="button"
              role="tab"
              aria-selected={activePanel === 'actions'}
              className={`btn btn-sm ${activePanel === 'actions' ? 'btn-primary' : 'btn-secondary'}`}
              onClick={() => setActivePanel('actions')}
            >
              Quick Actions
            </button>
          </div>

          <div className="dash-panels-grid">
            <div className={`card dash-pane ${activePanel !== 'notifications' ? 'is-hidden-mobile' : ''}`}>
              <div className="card-header" style={{ flexWrap: 'wrap', gap: 8, marginBottom: 10 }}>
                <h3 className="card-title">{t('notifications')} ({filteredNotifications.length})</h3>
                <div className="dash-notif-controls" style={{ display: 'flex', alignItems: 'center', gap: 8, flexWrap: 'wrap' }}>
                  <FilterBar
                    searchValue={notifQuery}
                    onSearchChange={setNotifQuery}
                    searchPlaceholder="Filter alerts..."
                    hasActiveFilter={Boolean(notifQuery)}
                    onClear={() => setNotifQuery('')}
                  />
                  <Link to="/notifications" className="btn btn-sm btn-secondary">{t('viewDetails')}</Link>
                </div>
              </div>

              {filteredNotifications.length === 0 ? (
                <p style={{ color: 'var(--text-muted)', margin: 0, fontSize: 13 }}>{t('noData')}</p>
              ) : (
                <div className="dash-switch-list">
                  {filteredNotifications.slice(0, 6).map((n) => (
                    <div key={n.id} className="dash-notif-item">
                      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 8 }}>
                        <strong style={{ fontSize: 12.5 }}>{n.title}</strong>
                        <StatusBadge value={n.notificationType || 'INFO'} />
                      </div>
                      <div style={{ fontSize: 12, color: 'var(--text-secondary)', marginTop: 2 }}>{n.message}</div>
                    </div>
                  ))}
                </div>
              )}
            </div>

            <div className={`card dash-pane ${activePanel !== 'actions' ? 'is-hidden-mobile' : ''}`}>
              <div className="card-header" style={{ marginBottom: 10 }}>
                <h3 className="card-title">Quick Actions</h3>
                <span className={`badge ${isOnline ? 'badge-green' : 'badge-amber'}`}>
                  {isOnline ? t('online') : t('offline')}
                </span>
              </div>

              <div style={{ display: 'flex', flexWrap: 'wrap', gap: 8 }}>
                {hasAnyRole('SUPER_ADMIN', 'DA') && (
                  <>
                    <Link to="/farmers" className="btn btn-sm btn-primary">{t('farmers')}</Link>
                    <Link to="/transfers" className="btn btn-sm btn-secondary">{t('transfers')}</Link>
                    <Link to="/offline-sync" className="btn btn-sm btn-secondary">{t('offlineSync')}</Link>
                  </>
                )}
                {hasAnyRole('BANK_SUPER_OFFICER', 'BANK_SUB_OFFICER') && (
                  <>
                    <Link to="/farmers" className="btn btn-sm btn-secondary">{t('farmers')}</Link>
                    <Link to="/loan-applications" className="btn btn-sm btn-primary">{t('loanApplications')}</Link>
                    <Link to="/loans" className="btn btn-sm btn-secondary">{t('loans')}</Link>
                    <Link to="/bank-reports" className="btn btn-sm btn-secondary">{t('bankReports')}</Link>
                    {hasRole('BANK_SUPER_OFFICER') && (
                      <Link to="/banks" className="btn btn-sm btn-secondary">{t('banks')}</Link>
                    )}
                  </>
                )}
                {hasRole('SUPER_ADMIN') && (
                  <>
                    <Link to="/users" className="btn btn-sm btn-secondary">{t('users')}</Link>
                    <Link to="/locations" className="btn btn-sm btn-secondary">{t('locations')}</Link>
                    <Link to="/audit" className="btn btn-sm btn-secondary">{t('auditReports')}</Link>
                    <Link to="/banks" className="btn btn-sm btn-secondary">{t('banks')}</Link>
                    <Link to="/bank-reports" className="btn btn-sm btn-secondary">{t('bankReports')}</Link>
                  </>
                )}
                <Link to="/market-prices" className="btn btn-sm btn-secondary">{t('marketPrices')}</Link>
                <Link to="/notifications" className="btn btn-sm btn-secondary">{t('notifications')}</Link>
                <Link to="/security" className="btn btn-sm btn-secondary">{t('profileSecurity')}</Link>
              </div>
            </div>
          </div>
        </>
      )}
    </div>
  );
}
