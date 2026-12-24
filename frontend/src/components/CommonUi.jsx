import { Link } from '../router';
import { useLanguage, useToast } from '../hooks/useApp';
import { SearchableSelect } from './SearchableSelect';

export function PageHeader({ title, subtitle, actions, className = '' }) {
  return (
    <div className={`page-header ${className}`.trim()}>
      <div>
        <h1 className="page-title">{title}</h1>
        {subtitle && <p className="page-subtitle">{subtitle}</p>}
      </div>
      {actions && <div className="header-actions">{actions}</div>}
    </div>
  );
}

export function StatCard({ label, value, hint, icon, to }) {
  const content = (
    <>
      <div>
        <div className="stat-label">{label}</div>
        <div className="stat-value">{value}</div>
        {hint && <div className="stat-hint">{hint}</div>}
      </div>
      {icon && <div className="stat-icon">{icon}</div>}
    </>
  );

  if (to) {
    return (
      <Link to={to} className="stat-card stat-card-link">
        {content}
      </Link>
    );
  }

  return <div className="stat-card">{content}</div>;
}

const BADGE_VARIANTS = {
  ACTIVE: 'badge-green',
  APPROVED: 'badge-green',
  PAID: 'badge-green',
  FREE: 'badge-green',
  SYNCED: 'badge-green',
  COMPLETED: 'badge-green',
  TRUE: 'badge-green',

  PENDING: 'badge-amber',
  PARTIAL: 'badge-amber',
  IN_PROGRESS: 'badge-amber',
  TRANSFERRED: 'badge-amber',

  LOCKED: 'badge-red',
  REJECTED: 'badge-red',
  DELETED: 'badge-red',
  DEFAULTED: 'badge-red',
  OVERDUE: 'badge-red',
  FAILED: 'badge-red',
  FALSE: 'badge-red',

  RELEASED: 'badge-blue',
  SUPER_OFFICER: 'badge-blue',
  SUPER_ADMIN: 'badge-blue',
  BANK_SUPER_OFFICER: 'badge-blue',
};

export function StatusBadge({ value, label }) {
  const key = String(value ?? '').toUpperCase();
  const variant = BADGE_VARIANTS[key] || 'badge-gray';
  return <span className={`badge ${variant}`}>{label ?? String(value ?? '-')}</span>;
}

export function LoadingState({ message }) {
  const { t } = useLanguage();
  return (
    <div className="empty-state">
      <div className="spinner" style={{ margin: '0 auto 12px' }} />
      <div>{message || t('loading')}</div>
    </div>
  );
}

export function EmptyState({ message, icon }) {
  const { t } = useLanguage();
  return (
    <div className="empty-state">
      {icon && <div className="empty-state-icon">{icon}</div>}
      <div>{message || t('noData')}</div>
    </div>
  );
}

export function ErrorAlert({ error, onDismiss }) {
  if (!error) return null;
  const message = typeof error === 'string' ? error : error.message;
  const validationErrors = typeof error === 'object' ? error.validationErrors : null;
  const isNetworkError = Boolean(typeof error === 'object' && error.isNetworkError);

  return (
    <div className={`alert alert-error ${isNetworkError ? 'alert-network-compact' : ''}`.trim()} role="alert">
      <div>
        <strong>{message}</strong>
        {validationErrors && Object.keys(validationErrors).length > 0 && (
          <ul style={{ margin: '6px 0 0', paddingLeft: 18 }}>
            {Object.entries(validationErrors).map(([field, msg]) => (
              <li key={field}>
                <code>{field}</code>: {msg}
              </li>
            ))}
          </ul>
        )}
      </div>
      {onDismiss && (
        <button type="button" className="btn btn-sm btn-secondary" onClick={onDismiss}>
          ×
        </button>
      )}
    </div>
  );
}

export function FormField({ label, error, full = false, children }) {
  return (
    <div className={`form-field ${full ? 'full' : ''}`}>
      {label && <label className="form-label">{label}</label>}
      {children}
      {error && <span className="form-error">{error}</span>}
    </div>
  );
}

export function FilterBar({
  searchValue,
  onSearchChange,
  searchPlaceholder,
  selects = [],
  onClear,
  hasActiveFilter = false,
  className = '',
}) {
  const { t } = useLanguage();
  return (
    <div className={`filter-bar ${className}`.trim()}>
      {onSearchChange && (
        <input
          type="search"
          className="form-input filter-search"
          placeholder={searchPlaceholder || t('filterPlaceholder')}
          value={searchValue}
          onChange={(e) => onSearchChange(e.target.value)}
        />
      )}
      {selects.map((sel) => {
        const emptyOpt = (sel.options || []).find((opt) => opt.value === '');
        const items = (sel.options || []).filter((opt) => opt.value !== '');
        return (
          <SearchableSelect
            key={sel.key}
            className="filter-select"
            ariaLabel={sel.ariaLabel || sel.key}
            value={sel.value}
            onChange={sel.onChange}
            placeholder={emptyOpt?.label || 'All'}
            searchPlaceholder={t('search')}
            options={items}
            searchable={sel.searchable !== false}
          />
        );
      })}
      {hasActiveFilter && onClear && (
        <button type="button" className="btn btn-sm btn-secondary" onClick={onClear}>
          {t('clearFilters')}
        </button>
      )}
    </div>
  );
}

export function ToastContainer() {
  const { toasts, dismissToast } = useToast();
  if (!toasts.length) return null;

  return (
    <div className="toast-stack" aria-live="polite">
      {toasts.map((toast) => (
        <div key={toast.id} className={`toast ${toast.type}`}>
          <span>{toast.message}</span>
          <button
            type="button"
            onClick={() => dismissToast(toast.id)}
            style={{ background: 'none', border: 'none', color: '#fff', cursor: 'pointer', fontSize: 16 }}
          >
            ×
          </button>
        </div>
      ))}
    </div>
  );
}
