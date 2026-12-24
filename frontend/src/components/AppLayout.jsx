import { useState } from 'react';
import { Link } from '../router';
import { useLocation } from '../routerUtils';
import { useAuth, useLanguage, useOffline } from '../hooks/useApp';
import { ImageThumb } from './ImageField';
import {
  BankIcon,
  BellIcon,
  ChartIcon,
  DashboardIcon,
  FileTextIcon,
  LogOutIcon,
  MapPinIcon,
  MenuIcon,
  ShieldIcon,
  SproutIcon,
  SyncIcon,
  TagIcon,
  TransferIcon,
  TrashIcon,
  UsersIcon,
  WalletIcon,
} from './Icons';

export function AppLayout({ children }) {
  const { user, officerProfile, roles, logout, hasAnyRole } = useAuth();
  const { lang, toggleLang, t } = useLanguage();
  const { isOnline, pendingCount, syncing, syncAllPending } = useOffline();
  const { pathname } = useLocation();
  const [sidebarOpen, setSidebarOpen] = useState(false);

  const canSync = hasAnyRole('DA', 'SUPER_ADMIN');

  const navSections = [
    {
      label: t('navOverview'),
      items: [
        { to: '/', label: t('dashboard'), icon: <DashboardIcon /> },
        { to: '/notifications', label: t('notifications'), icon: <BellIcon /> },
        { to: '/trash', label: t('trash'), icon: <TrashIcon /> },
      ],
    },
    {
      label: t('navAdmin'),
      show: hasAnyRole('SUPER_ADMIN'),
      items: [
        { to: '/users', label: t('users'), icon: <UsersIcon /> },
        { to: '/locations', label: t('locations'), icon: <MapPinIcon /> },
        { to: '/audit', label: t('auditReports'), icon: <ShieldIcon /> },
      ],
    },
    {
      label: t('navAgriculture'),
      show: hasAnyRole('SUPER_ADMIN', 'DA', 'BANK_SUPER_OFFICER', 'BANK_SUB_OFFICER', 'FARMER'),
      items: [
        hasAnyRole('SUPER_ADMIN', 'DA', 'BANK_SUPER_OFFICER', 'BANK_SUB_OFFICER') && {
          to: '/farmers',
          label: t('farmers'),
          icon: <SproutIcon />,
        },
        hasAnyRole('FARMER') && {
          to: '/farmer-view',
          label: t('farmerView'),
          icon: <SproutIcon />,
        },
        { to: '/market-prices', label: t('marketPrices'), icon: <TagIcon /> },
        hasAnyRole('SUPER_ADMIN', 'DA') && {
          to: '/transfers',
          label: t('transfers'),
          icon: <TransferIcon />,
        },
        canSync && {
          to: '/offline-sync',
          label: t('offlineSync'),
          icon: <SyncIcon />,
          badge: pendingCount > 0 ? pendingCount : null,
        },
      ].filter(Boolean),
    },
    {
      label: t('navBanking'),
      show: hasAnyRole('SUPER_ADMIN', 'BANK_SUPER_OFFICER', 'BANK_SUB_OFFICER'),
      items: [
        { to: '/banks', label: t('banks'), icon: <BankIcon /> },
        { to: '/loan-applications', label: t('loanApplications'), icon: <FileTextIcon /> },
        { to: '/loans', label: t('loans'), icon: <WalletIcon /> },
        { to: '/bank-reports', label: t('bankReports'), icon: <ChartIcon /> },
      ],
    },
    {
      label: t('navSystem'),
      items: [
        { to: '/security', label: t('profileSecurity'), icon: <ShieldIcon /> },
      ],
    },
  ].filter((sec) => sec.show !== false && sec.items.length > 0);

  return (
    <div className="app-shell">
      <div
        className={`sidebar-overlay ${sidebarOpen ? 'open' : ''}`}
        onClick={() => setSidebarOpen(false)}
      />

      <aside className={`sidebar ${sidebarOpen ? 'open' : ''}`}>
        <div className="sidebar-brand">
          <div className="brand-mark">AF</div>
          <div>
            <div className="brand-title">{t('appName')}</div>
            <div className="brand-sub">{t('appSubtitle')}</div>
          </div>
        </div>

        <nav className="sidebar-nav" aria-label="Main navigation">
          {navSections.map((section) => (
            <div key={section.label}>
              <div className="nav-section-label">{section.label}</div>
              {section.items.map((item) => {
                const isActive = item.to === '/'
                  ? pathname === '/'
                  : pathname === item.to || pathname.startsWith(`${item.to}/`);
                return (
                  <Link
                    key={item.to}
                    to={item.to}
                    className={`nav-item ${isActive ? 'active' : ''}`}
                    onClick={() => setSidebarOpen(false)}
                  >
                    {item.icon}
                    <span>{item.label}</span>
                    {item.badge != null && <span className="nav-badge">{item.badge}</span>}
                  </Link>
                );
              })}
            </div>
          ))}
        </nav>

        <div className="sidebar-footer">
          <div style={{ display: 'flex', alignItems: 'center', gap: 9 }}>
            {user?.profilePhoto ? (
              <ImageThumb src={user.profilePhoto} alt={user.fullName || user.username} size={32} />
            ) : (
              <div className="brand-mark" style={{ width: 30, height: 30, fontSize: 11 }}>
                {(user?.fullName || user?.username || 'U').slice(0, 2).toUpperCase()}
              </div>
            )}
            <div style={{ minWidth: 0 }}>
              <div style={{ fontWeight: 600, color: '#fff', whiteSpace: 'nowrap', overflow: 'hidden', textOverflow: 'ellipsis' }}>
                {user?.fullName || user?.username}
              </div>
              <div style={{ marginTop: 1 }}>{roles.map((r) => t(r)).join(', ')}</div>
            </div>
          </div>
          {officerProfile && (
            <div style={{ marginTop: 4, color: 'rgba(242,247,244,0.85)' }}>
              {officerProfile.bankName} • {officerProfile.branchName}
            </div>
          )}
        </div>
      </aside>

      <div className="main-area">
        <header className="topbar">
          <div className="topbar-left">
            <button
              type="button"
              className="mobile-menu-btn"
              onClick={() => setSidebarOpen((o) => !o)}
              aria-label="Toggle menu"
            >
              <MenuIcon size={20} />
            </button>
            <span className={`badge ${isOnline ? 'badge-green' : 'badge-amber'}`}>
              {isOnline ? t('online') : t('offline')}
            </span>
            {canSync && pendingCount > 0 && (
              <button
                type="button"
                className="pill-btn"
                onClick={syncAllPending}
                disabled={!isOnline || syncing}
              >
                <SyncIcon size={14} />
                <span>{t('pendingSync')}: {pendingCount}</span>
              </button>
            )}
          </div>

          <div className="topbar-right">
            <button type="button" className="pill-btn" onClick={toggleLang}>
              <span>{lang === 'en' ? '🇪🇹 አማርኛ' : '🇬🇧 English'}</span>
            </button>
            <button type="button" className="btn btn-secondary btn-sm" onClick={logout}>
              <LogOutIcon size={15} />
              <span>{t('logout')}</span>
            </button>
          </div>
        </header>

        <main className="page-container">{children}</main>
      </div>
    </div>
  );
}
