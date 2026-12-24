import { Navigate } from '../router';
import { useAuth, useLanguage } from '../hooks/useApp';
import { AppLayout } from './AppLayout';
import { EmptyState, LoadingState } from './CommonUi';
import { ShieldIcon } from './Icons';

export function ProtectedRoute({ allowedRoles, children }) {
  const { isAuthenticated, initializing, hasAnyRole } = useAuth();
  const { t } = useLanguage();

  if (initializing) {
    return <LoadingState />;
  }

  if (!isAuthenticated) {
    return <Navigate to="/login" replace />;
  }

  if (allowedRoles && allowedRoles.length > 0 && !hasAnyRole(...allowedRoles)) {
    return (
      <AppLayout>
        <div className="card">
          <EmptyState
            icon={<ShieldIcon size={24} />}
            message={`${t('accessDenied')} — ${t('accessDeniedMsg')}`}
          />
        </div>
      </AppLayout>
    );
  }

  return children;
}
