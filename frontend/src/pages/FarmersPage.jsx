import { useCallback, useEffect, useMemo, useState } from 'react';
import { Link } from '../router';
import { farmersApi, locationsApi } from '../services/api';
import { loadCachedData, saveCachedData } from '../utils/offlineDb';
import { useAuth, useLanguage, useOffline, useToast } from '../hooks/useApp';
import { ErrorAlert, FilterBar, FormField, PageHeader, StatusBadge } from '../components/CommonUi';
import { DataTable } from '../components/DataTable';
import { SearchIcon } from '../components/Icons';
import { ImageThumb, ImageUploadField } from '../components/ImageField';
import { ConfirmDialog, Modal } from '../components/Modal';
import { SearchableSelect } from '../components/SearchableSelect';
import { matchesQuery } from '../utils/filterUtils';

export function FarmersPage() {
  const { user, hasAnyRole, hasRole } = useAuth();
  const { t } = useLanguage();
  const { queueOrSend, isOnline } = useOffline();
  const toast = useToast();

  const canManage = hasAnyRole('SUPER_ADMIN', 'DA');
  const canViewList = hasAnyRole('SUPER_ADMIN', 'DA', 'BANK_SUPER_OFFICER', 'BANK_SUB_OFFICER');
  const canFilterKebele = hasAnyRole('SUPER_ADMIN', 'BANK_SUPER_OFFICER', 'BANK_SUB_OFFICER');
  const isSuperAdmin = hasRole('SUPER_ADMIN');

  const [farmers, setFarmers] = useState([]);
  const [kebeles, setKebeles] = useState([]);
  const [filterKebeleId, setFilterKebeleId] = useState('');
  const [genderFilter, setGenderFilter] = useState('');
  const [statusFilter, setStatusFilter] = useState('');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState(null);

  const [searchQuery, setSearchQuery] = useState('');
  const [lookupResult, setLookupResult] = useState(null);

  const [registerOpen, setRegisterOpen] = useState(false);
  const [saving, setSaving] = useState(false);
  const [formError, setFormError] = useState(null);
  const [confirmDelete, setConfirmDelete] = useState(null);

  const [form, setForm] = useState({
    firstName: '',
    middleName: '',
    lastName: '',
    gender: 'MALE',
    dateOfBirth: '',
    maritalStatus: 'MARRIED',
    educationLevel: '',
    occupation: 'Farmer',
    primaryPhone: '',
    currentKebeleId: '',
    profilePhoto: '',
    idCardPhoto: '',
  });

  const [refreshTick, setRefreshTick] = useState(0);
  const loadFarmersAndKebeles = useCallback(() => setRefreshTick((n) => n + 1), []);

  const filteredFarmers = useMemo(() => farmers.filter((f) => {
    if (genderFilter && f.gender !== genderFilter) return false;
    if (statusFilter && f.status !== statusFilter) return false;
    return matchesQuery(f, searchQuery, [
      'currentFarmerCode',
      'firstName',
      'middleName',
      'lastName',
      (r) => `${r.firstName || ''} ${r.middleName || ''} ${r.lastName || ''}`.trim(),
      'primaryPhone',
      'currentKebeleName',
      'currentKebeleCode',
    ]);
  }), [farmers, genderFilter, statusFilter, searchQuery]);

  const registerableKebeles = useMemo(() => {
    if (isSuperAdmin) return kebeles;
    const assigned = kebeles.filter((k) => k.currentDaUserId === user?.userId);
    return assigned.length > 0 ? assigned : kebeles;
  }, [isSuperAdmin, kebeles, user?.userId]);

  useEffect(() => {
    if (!canViewList) return undefined;
    let active = true;
    const farmersCacheKey = filterKebeleId ? `farmers_list_${filterKebeleId}` : 'farmers_list';
    Promise.resolve().then(async () => {
      if (!active) return;
      setLoading(true);
      setError(null);
      try {
        const [farmerList, kebeleList] = await Promise.all([
          farmersApi.list(filterKebeleId || undefined),
          locationsApi.listKebeles(),
        ]);
        if (!active) return;
        setFarmers(farmerList);
        setKebeles(kebeleList);
        saveCachedData(farmersCacheKey, farmerList).catch(() => null);
        saveCachedData('kebeles_list', kebeleList).catch(() => null);
      } catch (err) {
        if (err.isNetworkError || !isOnline) {
          const [cachedFarmers, cachedKebeles] = await Promise.all([
            loadCachedData(farmersCacheKey),
            loadCachedData('kebeles_list'),
          ]);
          if (active && cachedFarmers) setFarmers(cachedFarmers);
          if (active && cachedKebeles) setKebeles(cachedKebeles);
        } else if (active) {
          setError(err);
        }
      } finally {
        if (active) setLoading(false);
      }
    });
    return () => { active = false; };
  }, [canViewList, filterKebeleId, isOnline, refreshTick]);

  useEffect(() => {
    const trimmed = searchQuery.trim();
    if (!trimmed) {
      Promise.resolve().then(() => setLookupResult(null));
      return undefined;
    }
    const looksLikeCode = trimmed.toUpperCase().startsWith('FARMER-') || (!canViewList && trimmed.length >= 6);
    if (!looksLikeCode) {
      Promise.resolve().then(() => setLookupResult(null));
      return undefined;
    }
    let active = true;
    const timer = window.setTimeout(async () => {
      try {
        const res = await farmersApi.lookup(trimmed);
        if (active) setLookupResult(res);
      } catch {
        if (active) setLookupResult(null);
      }
    }, 250);
    return () => {
      active = false;
      window.clearTimeout(timer);
    };
  }, [searchQuery, canViewList]);

  const handleLookup = async (e) => {
    e.preventDefault();
    const trimmed = searchQuery.trim();
    if (!trimmed) return;
    setError(null);
    try {
      const res = await farmersApi.lookup(trimmed);
      setLookupResult(res);
    } catch (err) {
      setLookupResult(null);
      if (!canManage || filteredFarmers.length === 0) {
        setError(err);
      }
    }
  };

  const handleRegister = async (e) => {
    e.preventDefault();
    setSaving(true);
    setFormError(null);
    const payload = {
      firstName: form.firstName.trim(),
      middleName: form.middleName.trim() || null,
      lastName: form.lastName.trim() || null,
      gender: form.gender || null,
      dateOfBirth: form.dateOfBirth || null,
      maritalStatus: form.maritalStatus || null,
      educationLevel: form.educationLevel.trim() || null,
      occupation: form.occupation.trim() || null,
      primaryPhone: form.primaryPhone.trim() || null,
      currentKebeleId: form.currentKebeleId,
      profilePhoto: form.profilePhoto.trim() || null,
      idCardPhoto: form.idCardPhoto.trim() || null,
    };

    try {
      const res = await queueOrSend({
        operationType: 'CREATE',
        entityName: 'farmers',
        endpoint: '/api/farmers',
        method: 'POST',
        payload,
        summary: `Register farmer ${payload.firstName} ${payload.lastName || ''}`.trim(),
        allowOffline: true,
      });
      if (!res.queuedOffline) {
        toast.success(`Farmer registered (${res.data.currentFarmerCode}).`);
        await loadFarmersAndKebeles();
      }
      setRegisterOpen(false);
      setForm({
        firstName: '',
        middleName: '',
        lastName: '',
        gender: 'MALE',
        dateOfBirth: '',
        maritalStatus: 'MARRIED',
        educationLevel: '',
        occupation: 'Farmer',
        primaryPhone: '',
        currentKebeleId: '',
        profilePhoto: '',
        idCardPhoto: '',
      });
    } catch (err) {
      setFormError(err);
    } finally {
      setSaving(false);
    }
  };

  const handleSoftDelete = async () => {
    if (!confirmDelete) return;
    setSaving(true);
    try {
      await farmersApi.softDelete(confirmDelete.id);
      toast.success('Farmer soft-deleted.');
      setConfirmDelete(null);
      await loadFarmersAndKebeles();
    } catch (err) {
      setError(err);
      setConfirmDelete(null);
    } finally {
      setSaving(false);
    }
  };

  return (
    <div>
      <PageHeader
        className="mobile-actions-right"
        title={t('farmers')}
        subtitle={canManage
          ? 'Register, search, and manage Kebele-scoped farmer profiles (offline capture supported for DAs).'
          : 'Browse, filter, and search active farmer profiles and collateral eligibility.'}
        actions={canManage && (
          <button
            type="button"
            className="btn btn-primary"
            onClick={() => {
              setFormError(null);
              setForm((prev) => ({
                ...prev,
                currentKebeleId: !isSuperAdmin && registerableKebeles.length === 1
                  ? registerableKebeles[0].id
                  : prev.currentKebeleId,
              }));
              setRegisterOpen(true);
            }}
          >
            + Register Farmer
          </button>
        )}
      />

      <ErrorAlert error={error} onDismiss={() => setError(null)} />

      <div className="card" style={{ marginBottom: 18 }}>
        <div className="card-header">
          <h3 className="card-title">
            {canViewList ? 'Search Farmer by Name, Code, or Phone' : 'Search Farmer by Identifier Code'}
          </h3>
        </div>
        <form onSubmit={handleLookup} style={{ display: 'flex', gap: 6, flexWrap: 'wrap', alignItems: 'center' }}>
          <input
            type="search"
            className="form-input"
            style={{ flex: '1 1 200px', minWidth: 0 }}
            placeholder={canViewList ? 'Type farmer name, identifier code, or phone...' : 'FARMER-KEBELE-ET-1'}
            value={searchQuery}
            onChange={(e) => {
              setSearchQuery(e.target.value);
              if (error) setError(null);
            }}
          />
          <button
            type="submit"
            className="btn search-icon-btn"
            aria-label={t('search')}
            title={t('search')}
          >
            <SearchIcon size={17} />
          </button>
          {searchQuery && (
            <button
              type="button"
              className="btn btn-secondary"
              onClick={() => {
                setSearchQuery('');
                setLookupResult(null);
                setError(null);
              }}
            >
              {t('clearFilters')}
            </button>
          )}
        </form>

        {lookupResult && (
          <div style={{ marginTop: 14 }}>
            {lookupResult.transferred ? (
              <div className="alert alert-warning" style={{ marginBottom: 0 }}>
                <span>
                  <strong>{lookupResult.searchedFarmerCode}</strong> — {lookupResult.message}
                </span>
                <StatusBadge value="TRANSFERRED" />
              </div>
            ) : (
              lookupResult.farmerProfile && (
                <div style={{ padding: 14, borderRadius: 12, background: 'var(--brand-50)', display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 12 }}>
                  <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
                    <ImageThumb src={lookupResult.farmerProfile.profilePhoto} alt={lookupResult.farmerProfile.firstName} size={48} />
                    <div>
                      <div style={{ fontWeight: 700, fontSize: 16 }}>
                        {lookupResult.farmerProfile.firstName} {lookupResult.farmerProfile.middleName || ''} {lookupResult.farmerProfile.lastName || ''}
                      </div>
                      <div style={{ fontSize: 13, color: 'var(--text-secondary)' }}>
                        {lookupResult.farmerProfile.currentFarmerCode} • {lookupResult.farmerProfile.currentKebeleName} ({lookupResult.farmerProfile.currentKebeleCode}) • {lookupResult.farmerProfile.primaryPhone || 'No phone'}
                      </div>
                    </div>
                  </div>
                  <Link to={`/farmers/${lookupResult.farmerProfile.id}`} className="btn btn-primary btn-sm">
                    {t('viewDetails')}
                  </Link>
                </div>
              )
            )}
          </div>
        )}
      </div>

      {canViewList && (
        <div className="card">
          <div className="card-header" style={{ flexWrap: 'wrap', gap: 10 }}>
            <h3 className="card-title">Registered Farmers ({filteredFarmers.length})</h3>
            <FilterBar
              hasActiveFilter={Boolean(searchQuery || genderFilter || statusFilter || filterKebeleId)}
              onClear={() => {
                setSearchQuery('');
                setLookupResult(null);
                setGenderFilter('');
                setStatusFilter('');
                setFilterKebeleId('');
              }}
              selects={[
                ...(canFilterKebele ? [{
                  key: 'kebele',
                  ariaLabel: 'Kebele filter',
                  value: filterKebeleId,
                  onChange: setFilterKebeleId,
                  options: [
                    { value: '', label: 'All Kebeles' },
                    ...kebeles.map((k) => ({ value: k.id, label: `${k.name} (${k.kebeleCode})` })),
                  ],
                }] : []),
                {
                  key: 'gender',
                  ariaLabel: 'Gender filter',
                  value: genderFilter,
                  onChange: setGenderFilter,
                  searchable: false,
                  options: [
                    { value: '', label: 'All Genders' },
                    { value: 'MALE', label: 'MALE' },
                    { value: 'FEMALE', label: 'FEMALE' },
                  ],
                },
                {
                  key: 'status',
                  ariaLabel: 'Status filter',
                  value: statusFilter,
                  onChange: setStatusFilter,
                  searchable: false,
                  options: [
                    { value: '', label: t('allStatuses') },
                    { value: 'ACTIVE', label: t('active') },
                    { value: 'TRANSFERRED', label: 'TRANSFERRED' },
                    { value: 'INACTIVE', label: t('inactive') },
                  ],
                },
              ]}
            />
          </div>

          <DataTable
            loading={loading}
            rows={filteredFarmers}
            columns={[
              {
                key: 'profilePhoto',
                label: t('photo'),
                render: (f) => <ImageThumb src={f.profilePhoto} alt={f.firstName} size={36} />,
              },
              { key: 'currentFarmerCode', label: t('farmerCode') },
              {
                key: 'name',
                label: t('fullName'),
                render: (f) => `${f.firstName} ${f.middleName || ''} ${f.lastName || ''}`.trim(),
              },
              { key: 'primaryPhone', label: t('phoneNumber') },
              {
                key: 'kebele',
                label: t('kebele'),
                render: (f) => `${f.currentKebeleName} (${f.currentKebeleCode})`,
              },
              { key: 'status', label: t('status'), render: (f) => <StatusBadge value={f.status} /> },
              {
                key: 'actions',
                label: t('actions'),
                render: (f) => (
                  <div style={{ display: 'flex', gap: 8 }}>
                    <Link to={`/farmers/${f.id}`} className="btn btn-sm btn-secondary">{t('viewDetails')}</Link>
                    {canManage && (
                      <button type="button" className="btn btn-sm btn-danger" onClick={() => setConfirmDelete(f)}>
                        {t('delete')}
                      </button>
                    )}
                  </div>
                ),
              },
            ]}
          />
        </div>
      )}

      <Modal
        open={registerOpen}
        title="Register Farmer"
        onClose={() => setRegisterOpen(false)}
        footer={(
          <>
            <button type="button" className="btn btn-secondary" onClick={() => setRegisterOpen(false)}>{t('cancel')}</button>
            <button type="submit" form="register-farmer-form" className="btn btn-primary" disabled={saving}>{t('save')}</button>
          </>
        )}
      >
        <ErrorAlert error={formError} onDismiss={() => setFormError(null)} />
        <form id="register-farmer-form" onSubmit={handleRegister} className="form-grid">
          <FormField label={t('firstName')} error={formError?.validationErrors?.firstName}>
            <input className="form-input" value={form.firstName} onChange={(e) => setForm({ ...form, firstName: e.target.value })} required />
          </FormField>
          <FormField label={t('middleName')}>
            <input className="form-input" value={form.middleName} onChange={(e) => setForm({ ...form, middleName: e.target.value })} />
          </FormField>
          <FormField label={t('lastName')}>
            <input className="form-input" value={form.lastName} onChange={(e) => setForm({ ...form, lastName: e.target.value })} />
          </FormField>
          <FormField label={t('gender')}>
            <SearchableSelect
              allowEmpty={false}
              searchable={false}
              value={form.gender}
              onChange={(val) => setForm({ ...form, gender: val })}
              placeholder="Select Gender"
              options={['MALE', 'FEMALE', 'OTHER']}
            />
          </FormField>
          <FormField label={t('dateOfBirth')}>
            <input
              className="form-input"
              type="date"
              max={new Date().toISOString().slice(0, 10)}
              value={form.dateOfBirth}
              onChange={(e) => setForm({ ...form, dateOfBirth: e.target.value })}
            />
          </FormField>
          <FormField label={t('maritalStatus')}>
            <SearchableSelect
              allowEmpty={false}
              searchable={false}
              value={form.maritalStatus}
              onChange={(val) => setForm({ ...form, maritalStatus: val })}
              placeholder="Select Marital Status"
              options={['SINGLE', 'MARRIED', 'DIVORCED', 'WIDOWED']}
            />
          </FormField>
          <FormField label={t('phoneNumber')}>
            <input className="form-input" value={form.primaryPhone} onChange={(e) => setForm({ ...form, primaryPhone: e.target.value })} />
          </FormField>
          <FormField label={t('kebele')} error={formError?.validationErrors?.currentKebeleId}>
            <SearchableSelect
              required
              value={form.currentKebeleId}
              onChange={(val) => setForm({ ...form, currentKebeleId: val })}
              placeholder="Select Kebele"
              searchPlaceholder="Search kebele name or code..."
              options={registerableKebeles.map((k) => ({ value: k.id, label: `${k.name} (${k.kebeleCode})` }))}
            />
          </FormField>
          <FormField label={t('educationLevel')}>
            <input className="form-input" value={form.educationLevel} onChange={(e) => setForm({ ...form, educationLevel: e.target.value })} />
          </FormField>
          <FormField label={t('occupation')}>
            <input className="form-input" value={form.occupation} onChange={(e) => setForm({ ...form, occupation: e.target.value })} />
          </FormField>
          <ImageUploadField
            label={t('profilePhoto')}
            value={form.profilePhoto}
            onChange={(val) => setForm({ ...form, profilePhoto: val })}
            full
          />
          <ImageUploadField
            label={t('idCardPhoto')}
            value={form.idCardPhoto}
            onChange={(val) => setForm({ ...form, idCardPhoto: val })}
            full
          />
        </form>
      </Modal>

      <ConfirmDialog
        open={Boolean(confirmDelete)}
        title="Soft Delete Farmer"
        message={`Soft-delete farmer ${confirmDelete?.firstName} ${confirmDelete?.lastName || ''}?`}
        danger
        loading={saving}
        onConfirm={handleSoftDelete}
        onCancel={() => setConfirmDelete(null)}
      />
    </div>
  );
}
