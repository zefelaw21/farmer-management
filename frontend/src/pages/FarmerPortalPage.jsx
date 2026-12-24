import { useState } from 'react';
import { Link } from '../router';
import { farmersApi } from '../services/api';
import { useAuth, useLanguage } from '../hooks/useApp';
import { EmptyState, ErrorAlert, PageHeader, StatusBadge } from '../components/CommonUi';
import { DataTable } from '../components/DataTable';
import { ImageThumb } from '../components/ImageField';

export function FarmerPortalPage() {
  const { isAuthenticated } = useAuth();
  const { lang, toggleLang, t } = useLanguage();
  const [farmerCode, setFarmerCode] = useState('');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState(null);
  const [profile, setProfile] = useState(null);

  const handleLookup = async (e) => {
    e.preventDefault();
    if (!farmerCode.trim()) return;
    setLoading(true);
    setError(null);
    try {
      const data = await farmersApi.readOnlyView(farmerCode.trim());
      setProfile(data);
    } catch (err) {
      setProfile(null);
      setError(err);
    } finally {
      setLoading(false);
    }
  };

  const content = (
    <div style={{ maxWidth: 960, margin: '0 auto', padding: isAuthenticated ? 0 : 24 }}>
      <PageHeader
        title={t('farmerPortalTitle')}
        subtitle={t('farmerPortalSubtitle')}
        actions={!isAuthenticated && (
          <div style={{ display: 'flex', gap: 10 }}>
            <button type="button" className="pill-btn" onClick={toggleLang}>
              {lang === 'en' ? '🇪🇹 አማርኛ' : '🇬🇧 English'}
            </button>
            <Link to="/login" className="btn btn-secondary">{t('backToLogin')}</Link>
          </div>
        )}
      />

      <div className="card" style={{ marginBottom: 18 }}>
        <form onSubmit={handleLookup} style={{ display: 'flex', gap: 10, flexWrap: 'wrap' }}>
          <input
            className="form-input"
            style={{ flex: '1 1 200px', minWidth: 0 }}
            placeholder="e.g. FARMER-KEBELE01-ET-1"
            value={farmerCode}
            onChange={(e) => setFarmerCode(e.target.value)}
            required
          />
          <button type="submit" className="btn btn-primary" disabled={loading}>
            {loading ? t('loading') : t('search')}
          </button>
        </form>
      </div>

      <ErrorAlert error={error} onDismiss={() => setError(null)} />

      {profile ? (
        <div style={{ display: 'grid', gap: 18 }}>
          <div className="card">
            <div className="card-header">
              <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
                <ImageThumb src={profile.profilePhoto} alt={profile.fullName} size={56} />
                <h3 className="card-title">{profile.fullName}</h3>
              </div>
              <StatusBadge value={profile.status} />
            </div>
            <div className="grid-3">
              <div><small style={{ color: 'var(--text-muted)' }}>{t('farmerCode')}</small><div style={{ fontWeight: 600 }}>{profile.farmerCode}</div></div>
              <div><small style={{ color: 'var(--text-muted)' }}>{t('gender')}</small><div>{profile.gender || '—'}</div></div>
              <div><small style={{ color: 'var(--text-muted)' }}>{t('dateOfBirth')}</small><div>{profile.dateOfBirth || '—'}</div></div>
              <div><small style={{ color: 'var(--text-muted)' }}>{t('phoneNumber')}</small><div>{profile.primaryPhone || '—'}</div></div>
              <div><small style={{ color: 'var(--text-muted)' }}>{t('kebele')}</small><div>{profile.kebeleName} ({profile.kebeleCode})</div></div>
              <div><small style={{ color: 'var(--text-muted)' }}>{t('idCardPhoto')}</small><div style={{ marginTop: 4 }}><ImageThumb src={profile.idCardPhoto} alt={t('idCardPhoto')} size={44} /></div></div>
            </div>
          </div>

          <div className="grid-2">
            <div className="card">
              <div className="card-header"><h3 className="card-title">Contacts</h3></div>
              <DataTable
                rows={profile.contacts || []}
                columns={[
                  { key: 'phoneNumber', label: t('phoneNumber') },
                  { key: 'contactOwnerName', label: t('fullName') },
                  { key: 'relationship', label: 'Relationship' },
                  { key: 'isPrimary', label: 'Primary', render: (r) => <StatusBadge value={r.isPrimary ? 'TRUE' : 'FALSE'} label={r.isPrimary ? 'Yes' : 'No'} /> },
                ]}
              />
            </div>

            <div className="card">
              <div className="card-header"><h3 className="card-title">Houses</h3></div>
              <DataTable
                rows={profile.houses || []}
                columns={[
                  { key: 'photoUrl', label: t('photo'), render: (r) => <ImageThumb src={r.photoUrl} alt={r.houseType || 'House'} /> },
                  { key: 'houseType', label: 'Type' },
                  { key: 'ownershipStatus', label: 'Ownership' },
                  { key: 'estimatedValue', label: 'Estimated Value', numeric: true },
                ]}
              />
            </div>
          </div>

          <div className="alert alert-info" style={{ marginBottom: 0 }}>
            <span>
              Agricultural sub-records (land, livestock, beehives, production) are currently restricted to DA, Super Admin, and Bank Officer roles in the backend API; this portal strictly displays the permitted read-only profile fields returned by <code>GET /api/farmer-view/{'{farmerCode}'}</code>.
            </span>
          </div>
        </div>
      ) : (
        !loading && <div className="card"><EmptyState message={t('farmerPortalSubtitle')} /></div>
      )}
    </div>
  );

  return content;
}
