import { useState } from 'react';
import { Link } from '../router';
import { farmersApi } from '../services/api';
import { useAuth, useLanguage } from '../hooks/useApp';
import { EmptyState, ErrorAlert, PageHeader, StatusBadge } from '../components/CommonUi';
import { DataTable } from '../components/DataTable';
import { SearchIcon } from '../components/Icons';
import { ImageThumb } from '../components/ImageField';

export function FarmerPortalPage() {
  const { isAuthenticated } = useAuth();
  const { lang, toggleLang, t } = useLanguage();
  const [searchQuery, setSearchQuery] = useState('');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState(null);
  const [matches, setMatches] = useState([]);
  const [profile, setProfile] = useState(null);
  const [searched, setSearched] = useState(false);

  const handleLookup = async (e) => {
    e.preventDefault();
    const trimmed = searchQuery.trim();
    if (!trimmed) return;
    setLoading(true);
    setError(null);
    setSearched(true);
    try {
      const results = await farmersApi.searchReadOnlyView(trimmed);
      const list = Array.isArray(results) ? results : [];
      setMatches(list);
      setProfile(list.length === 1 ? list[0] : null);
    } catch (err) {
      setMatches([]);
      setProfile(null);
      setError(err);
    } finally {
      setLoading(false);
    }
  };

  const handleClear = () => {
    setSearchQuery('');
    setMatches([]);
    setProfile(null);
    setError(null);
    setSearched(false);
  };

  const content = (
    <div style={{ maxWidth: 960, margin: '0 auto', padding: isAuthenticated ? 0 : 24 }}>
      <PageHeader
        title={t('farmerPortalTitle')}
        subtitle="Search by farmer name, phone number, identifier code, or ID to view permitted read-only profile details."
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
        <form onSubmit={handleLookup} style={{ display: 'flex', gap: 6, flexWrap: 'wrap', alignItems: 'center' }}>
          <input
            type="search"
            className="form-input"
            style={{ flex: '1 1 200px', minWidth: 0 }}
            placeholder="Search by farmer name, phone, code, or ID..."
            value={searchQuery}
            onChange={(e) => {
              setSearchQuery(e.target.value);
              if (error) setError(null);
            }}
            required
          />
          <button
            type="submit"
            className="btn search-icon-btn"
            disabled={loading}
            aria-label={t('search')}
            title={t('search')}
          >
            {loading ? <span className="spinner search-btn-spinner" /> : <SearchIcon size={17} />}
          </button>
          {searchQuery && (
            <button type="button" className="btn btn-secondary btn-sm" onClick={handleClear}>
              {t('clearFilters')}
            </button>
          )}
        </form>
      </div>

      <ErrorAlert error={error} onDismiss={() => setError(null)} />

      {!profile && matches.length > 1 && (
        <div className="card" style={{ marginBottom: 18 }}>
          <div className="card-header">
            <h3 className="card-title">Matching Farmers ({matches.length})</h3>
          </div>
          <DataTable
            rowKey="farmerCode"
            rows={matches}
            columns={[
              {
                key: 'profilePhoto',
                label: t('photo'),
                render: (r) => <ImageThumb src={r.profilePhoto} alt={r.fullName} size={36} />,
              },
              { key: 'fullName', label: t('fullName') },
              { key: 'farmerCode', label: t('farmerCode') },
              { key: 'primaryPhone', label: t('phoneNumber') },
              { key: 'kebeleName', label: t('kebele') },
              {
                key: 'actions',
                label: t('actions'),
                render: (r) => (
                  <button type="button" className="btn btn-sm btn-primary" onClick={() => setProfile(r)}>
                    {t('viewDetails')}
                  </button>
                ),
              },
            ]}
          />
        </div>
      )}

      {profile ? (
        <div style={{ display: 'grid', gap: 18 }}>
          {matches.length > 1 && (
            <div>
              <button type="button" className="btn btn-sm btn-secondary" onClick={() => setProfile(null)}>
                ← Back to Matching Farmers ({matches.length})
              </button>
            </div>
          )}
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
              Agricultural sub-records (land, livestock, beehives, production) are currently restricted to DA, Super Admin, and Bank Officer roles in the backend API; this portal strictly displays the permitted read-only profile fields returned by the farmer portal view endpoint.
            </span>
          </div>
        </div>
      ) : (
        !loading && matches.length === 0 && (
          <div className="card">
            <EmptyState
              message={searched
                ? `No active farmer found matching "${searchQuery}".`
                : 'Search by farmer name, phone number, identifier code, or ID to view permitted read-only profile details.'}
            />
          </div>
        )
      )}
    </div>
  );

  return content;
}
