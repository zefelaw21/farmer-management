import { BrowserRouter, Navigate, Route, Routes } from './router';
import { LanguageProvider } from './context/LanguageContext';
import { ToastProvider } from './context/ToastContext';
import { AuthProvider } from './context/AuthContext';
import { OfflineProvider } from './context/OfflineContext';
import { AppLayout } from './components/AppLayout';
import { ProtectedRoute } from './components/ProtectedRoute';
import { LoadingState, ToastContainer } from './components/CommonUi';
import { LoginPage } from './pages/LoginPage';
import { FarmerPortalPage } from './pages/FarmerPortalPage';
import { DashboardPage } from './pages/DashboardPage';
import { UsersPage } from './pages/UsersPage';
import { LocationsPage } from './pages/LocationsPage';
import { FarmersPage } from './pages/FarmersPage';
import { FarmerDetailPage } from './pages/FarmerDetailPage';
import { MarketPricesPage } from './pages/MarketPricesPage';
import { TransfersPage } from './pages/TransfersPage';
import { OfflineSyncPage } from './pages/OfflineSyncPage';
import { NotificationsPage } from './pages/NotificationsPage';
import { AuditReportsPage } from './pages/AuditReportsPage';
import { TrashPage } from './pages/TrashPage';
import { BanksPage } from './pages/BanksPage';
import { LoanApplicationsPage } from './pages/LoanApplicationsPage';
import { LoansPage } from './pages/LoansPage';
import { BankReportsPage } from './pages/BankReportsPage';
import { useAuth } from './hooks/useApp';
import { ProfileSecurityPage } from './pages/ProfileSecurityPage';

function WithLayout({ allowedRoles, element }) {
  return (
    <ProtectedRoute allowedRoles={allowedRoles}>
      <AppLayout>{element}</AppLayout>
    </ProtectedRoute>
  );
}

function FarmerViewRoute() {
  const { isAuthenticated, initializing } = useAuth();
  if (initializing) {
    return <LoadingState />;
  }
  return isAuthenticated ? <AppLayout><FarmerPortalPage /></AppLayout> : <FarmerPortalPage />;
}

export default function App() {
  return (
    <BrowserRouter>
      <LanguageProvider>
        <ToastProvider>
          <AuthProvider>
            <OfflineProvider>
              <Routes>
                <Route path="/login" element={<LoginPage />} />
                <Route path="/farmer-view" element={<FarmerViewRoute />} />

                <Route path="/" element={<WithLayout element={<DashboardPage />} />} />
                <Route path="/notifications" element={<WithLayout element={<NotificationsPage />} />} />
                <Route path="/trash" element={<WithLayout element={<TrashPage />} />} />
                <Route path="/security" element={<WithLayout element={<ProfileSecurityPage />} />} />
                <Route path="/market-prices" element={<WithLayout element={<MarketPricesPage />} />} />

                <Route
                  path="/users"
                  element={<WithLayout allowedRoles={['SUPER_ADMIN']} element={<UsersPage />} />}
                />
                <Route
                  path="/locations"
                  element={<WithLayout allowedRoles={['SUPER_ADMIN']} element={<LocationsPage />} />}
                />
                <Route
                  path="/audit"
                  element={<WithLayout allowedRoles={['SUPER_ADMIN']} element={<AuditReportsPage />} />}
                />

                <Route
                  path="/farmers"
                  element={(
                    <WithLayout
                      allowedRoles={['SUPER_ADMIN', 'DA', 'BANK_SUPER_OFFICER', 'BANK_SUB_OFFICER']}
                      element={<FarmersPage />}
                    />
                  )}
                />
                <Route
                  path="/farmers/:id"
                  element={(
                    <WithLayout
                      allowedRoles={['SUPER_ADMIN', 'DA', 'BANK_SUPER_OFFICER', 'BANK_SUB_OFFICER']}
                      element={<FarmerDetailPage />}
                    />
                  )}
                />
                <Route
                  path="/transfers"
                  element={<WithLayout allowedRoles={['SUPER_ADMIN', 'DA']} element={<TransfersPage />} />}
                />
                <Route
                  path="/offline-sync"
                  element={<WithLayout allowedRoles={['SUPER_ADMIN', 'DA']} element={<OfflineSyncPage />} />}
                />

                <Route
                  path="/banks"
                  element={(
                    <WithLayout
                      allowedRoles={['SUPER_ADMIN', 'BANK_SUPER_OFFICER', 'BANK_SUB_OFFICER']}
                      element={<BanksPage />}
                    />
                  )}
                />
                <Route
                  path="/loan-applications"
                  element={(
                    <WithLayout
                      allowedRoles={['SUPER_ADMIN', 'BANK_SUPER_OFFICER', 'BANK_SUB_OFFICER']}
                      element={<LoanApplicationsPage />}
                    />
                  )}
                />
                <Route
                  path="/loans"
                  element={(
                    <WithLayout
                      allowedRoles={['SUPER_ADMIN', 'BANK_SUPER_OFFICER', 'BANK_SUB_OFFICER']}
                      element={<LoansPage />}
                    />
                  )}
                />
                <Route
                  path="/bank-reports"
                  element={(
                    <WithLayout
                      allowedRoles={['SUPER_ADMIN', 'BANK_SUPER_OFFICER', 'BANK_SUB_OFFICER']}
                      element={<BankReportsPage />}
                    />
                  )}
                />

                <Route path="*" element={<Navigate to="/" replace />} />
              </Routes>
              <ToastContainer />
            </OfflineProvider>
          </AuthProvider>
        </ToastProvider>
      </LanguageProvider>
    </BrowserRouter>
  );
}
