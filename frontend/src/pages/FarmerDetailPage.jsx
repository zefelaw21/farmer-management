import { useCallback, useEffect, useState } from 'react';
import { Link } from '../router';
import { useParams } from '../routerUtils';
import {
  assetsApi,
  beekeepingApi,
  collateralApi,
  familyApi,
  farmersApi,
  landApi,
  livestockApi,
  loanApi,
  productionApi,
  transfersApi,
} from '../services/api';
import { useAuth, useLanguage, useOffline, useToast } from '../hooks/useApp';
import { ErrorAlert, FormField, LoadingState, StatusBadge } from '../components/CommonUi';
import { DataTable } from '../components/DataTable';
import { SearchableSelect } from '../components/SearchableSelect';
import {
  BeehiveHoneyModal,
  CreateLivestockTypeModal,
  LandCropsModal,
  LivestockProductsModal,
  RemoveWithReasonModal,
  UpdateCollateralValueModal,
} from '../components/FarmerSubModals';
import { ImageThumb, ImageUploadField } from '../components/ImageField';
import { Modal } from '../components/Modal';
import { loadCachedData, saveCachedData } from '../utils/offlineDb';

export function FarmerDetailPage() {
  const { id } = useParams();
  const { hasAnyRole, hasRole } = useAuth();
  const { t } = useLanguage();
  const { queueOrSend } = useOffline();
  const toast = useToast();

  const canEdit = hasAnyRole('SUPER_ADMIN', 'DA');
  const isSuperAdmin = hasRole('SUPER_ADMIN');
  const canViewLoans = hasAnyRole('SUPER_ADMIN', 'BANK_SUPER_OFFICER', 'BANK_SUB_OFFICER');

  const [tab, setTab] = useState('profile');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [modalError, setModalError] = useState(null);
  const [subModalError, setSubModalError] = useState(null);
  const [submittingModal, setSubmittingModal] = useState(false);

  const [farmer, setFarmer] = useState(null);
  const [contacts, setContacts] = useState([]);
  const [houses, setHouses] = useState([]);
  const [family, setFamily] = useState([]);
  const [landPlots, setLandPlots] = useState([]);
  const [productions, setProductions] = useState([]);
  const [livestock, setLivestock] = useState([]);
  const [livestockTypes, setLivestockTypes] = useState([]);
  const [beehives, setBeehives] = useState([]);
  const [otherAssets, setOtherAssets] = useState([]);
  const [collaterals, setCollaterals] = useState([]);
  const [transfers, setTransfers] = useState([]);
  const [farmerLoans, setFarmerLoans] = useState([]);

  const [editProfile, setEditProfile] = useState(null);
  const [editingProfile, setEditingProfile] = useState(false);
  const [contactForm, setContactForm] = useState({ phoneNumber: '', contactOwnerName: '', relationship: '', isPrimary: false });
  const [houseForm, setHouseForm] = useState({ houseType: '', ownershipStatus: '', description: '', estimatedValue: '', photoUrl: '' });
  const [familyForm, setFamilyForm] = useState({ fullName: '', gender: 'MALE', dateOfBirth: '', relationship: '', phoneNumber: '', photoUrl: '' });
  const [landForm, setLandForm] = useState({ landName: '', areaSize: '', areaUnit: 'hectare', latitude: '', longitude: '', locationDescription: '', ownershipType: '', currentStatus: 'CULTIVATED', photoUrl: '' });
  const [prodForm, setProdForm] = useState({ landPlotId: '', livestockId: '', beehiveId: '', productName: '', productionType: 'CROP_HARVEST', quantity: '', unit: 'quintal', productionDate: '', season: 'Meher 2026', totalCost: '', totalRevenue: '', photoUrl: '' });
  const [livestockForm, setLivestockForm] = useState({ livestockTypeId: '', breed: '', purpose: '', quantity: '', condition: 'GOOD', unitValue: '', photoUrl: '' });
  const [hiveForm, setHiveForm] = useState({ hiveType: 'MODERN', quantity: '', condition: 'GOOD', unitValue: '', photoUrl: '' });
  const [assetForm, setAssetForm] = useState({ assetName: '', category: '', description: '', quantity: '', estimatedValue: '', condition: 'GOOD', photoUrl: '' });
  const [collateralForm, setCollateralForm] = useState({ assetType: 'LAND', assetId: '', estimatedValue: '', currentValue: '', photoUrl: '' });

  const [landDocsModal, setLandDocsModal] = useState({ open: false, plot: null, docs: [] });
  const [landDocForm, setLandDocForm] = useState({ documentType: 'LAND_CERTIFICATE', filePath: '' });
  const [assetPhotosModal, setAssetPhotosModal] = useState({ open: false, asset: null, photos: [] });
  const [assetPhotoPath, setAssetPhotoPath] = useState('');
  const [landCropsModal, setLandCropsModal] = useState({ open: false, plot: null, crops: [], canEdit: false });
  const [livestockModal, setLivestockModal] = useState({ open: false, livestock: null, products: [], canEdit: false });
  const [beehiveModal, setBeehiveModal] = useState({ open: false, beehive: null, honey: [], canEdit: false });
  const [updateCollateralTarget, setUpdateCollateralTarget] = useState(null);
  const [livestockTypeOpen, setLivestockTypeOpen] = useState(false);
  const [formModal, setFormModal] = useState({ type: '', editing: null });
  const [removeTarget, setRemoveTarget] = useState(null);

  const [historyOpen, setHistoryOpen] = useState(false);
  const [historyRows, setHistoryRows] = useState([]);
  const [propHistoryRows, setPropHistoryRows] = useState([]);

  const [refreshTick, setRefreshTick] = useState(0);
  const loadAll = useCallback(() => setRefreshTick((n) => n + 1), []);

  useEffect(() => {
    if (!id) return undefined;
    let active = true;
    Promise.resolve().then(async () => {
      if (!active) return;
      setLoading(true);
      setError(null);
      try {
        const [f, c, h, fm, lp, pr, ls, lt, bh, oa, col, tr, fl, hist] = await Promise.all([
          farmersApi.get(id),
          farmersApi.listContacts(id),
          farmersApi.listHouses(id),
          familyApi.listMembers(id),
          landApi.listPlots(id),
          productionApi.list(id),
          livestockApi.list(id),
          livestockApi.listTypes().catch(() => []),
          beekeepingApi.list(id),
          assetsApi.list(id),
          collateralApi.listByFarmer(id),
          canEdit ? transfersApi.listByFarmer(id).catch(() => []) : Promise.resolve([]),
          canViewLoans ? loanApi.listLoans({ farmerId: id }).catch(() => []) : Promise.resolve([]),
          farmersApi.listHistory(id).catch(() => []),
        ]);
        if (!active) return;
        setFarmer(f);
        setEditProfile({
          firstName: f.firstName || '',
          middleName: f.middleName || '',
          lastName: f.lastName || '',
          gender: f.gender || 'MALE',
          dateOfBirth: f.dateOfBirth || '',
          maritalStatus: f.maritalStatus || 'MARRIED',
          educationLevel: f.educationLevel || '',
          occupation: f.occupation || '',
          primaryPhone: f.primaryPhone || '',
          profilePhoto: f.profilePhoto || '',
          idCardPhoto: f.idCardPhoto || '',
        });
        setContacts(c);
        setHouses(h);
        setFamily(fm);
        setLandPlots(lp);
        setProductions(pr);
        setLivestock(ls);
        setLivestockTypes(lt);
        setBeehives(bh);
        setOtherAssets(oa);
        setCollaterals(col);
        setTransfers(tr);
        setFarmerLoans(fl);
        setPropHistoryRows(hist || []);
        saveCachedData(`farmer_detail_${id}`, {
          farmer: f,
          contacts: c,
          houses: h,
          family: fm,
          landPlots: lp,
          productions: pr,
          livestock: ls,
          livestockTypes: lt,
          beehives: bh,
          otherAssets: oa,
          collaterals: col,
          transfers: tr,
          farmerLoans: fl,
          propHistoryRows: hist || [],
        }).catch(() => null);
      } catch (err) {
        if (!active) return;
        if (err.isNetworkError || !navigator.onLine) {
          const cached = await loadCachedData(`farmer_detail_${id}`).catch(() => null);
          if (cached && active) {
            const cf = cached.farmer;
            setFarmer(cf);
            if (cf) {
              setEditProfile({
                firstName: cf.firstName || '',
                middleName: cf.middleName || '',
                lastName: cf.lastName || '',
                gender: cf.gender || 'MALE',
                dateOfBirth: cf.dateOfBirth || '',
                maritalStatus: cf.maritalStatus || 'MARRIED',
                educationLevel: cf.educationLevel || '',
                occupation: cf.occupation || '',
                primaryPhone: cf.primaryPhone || '',
                profilePhoto: cf.profilePhoto || '',
                idCardPhoto: cf.idCardPhoto || '',
              });
            }
            setContacts(cached.contacts || []);
            setHouses(cached.houses || []);
            setFamily(cached.family || []);
            setLandPlots(cached.landPlots || []);
            setProductions(cached.productions || []);
            setLivestock(cached.livestock || []);
            setLivestockTypes(cached.livestockTypes || []);
            setBeehives(cached.beehives || []);
            setOtherAssets(cached.otherAssets || []);
            setCollaterals(cached.collaterals || []);
            setTransfers(cached.transfers || []);
            setFarmerLoans(cached.farmerLoans || []);
            setPropHistoryRows(cached.propHistoryRows || []);
          } else if (active) {
            setError(err);
          }
        } else {
          setError(err);
        }
      } finally {
        if (active) setLoading(false);
      }
    });
    return () => { active = false; };
  }, [id, canEdit, canViewLoans, refreshTick]);

  const submitQueued = async ({ entityName, endpoint, method = 'POST', payload, summary, reset, inModal = true }) => {
    if (submittingModal) return;
    if (inModal) setModalError(null);
    else setError(null);
    setSubmittingModal(true);
    try {
      const res = await queueOrSend({
        operationType: method === 'PUT' ? 'UPDATE' : 'CREATE',
        entityName,
        endpoint,
        method,
        payload,
        summary,
        allowOffline: canEdit,
      });
      if (!res.queuedOffline) {
        toast.success('Saved successfully.');
        await loadAll();
      }
      if (reset) reset();
    } catch (err) {
      if (inModal) setModalError(err);
      else setError(err);
    } finally {
      setSubmittingModal(false);
    }
  };

  const renderSectionHistory = (categories, title = 'History') => {
    const allowed = new Set(categories);
    const sectionRows = propHistoryRows.filter((r) => allowed.has(r.category));
    return (
      <div className="card" style={{ marginTop: 14 }}>
        <div className="card-header">
          <h4 className="card-title">{title} ({sectionRows.length})</h4>
        </div>
        <DataTable
          rows={sectionRows}
          emptyMessage="No history or removed items recorded in this section yet."
          columns={[
            { key: 'itemLabel', label: 'Item' },
            { key: 'eventType', label: 'What Happened', render: (r) => <StatusBadge value={r.eventType} /> },
            { key: 'reason', label: 'Description' },
            { key: 'eventDate', label: 'Date' },
            { key: 'recordedByName', label: 'Recorded By' },
          ]}
        />
      </div>
    );
  };

  const handleRemoveWithReason = async (target, payload) => {
    switch (target.kind) {
      case 'contact':
        await farmersApi.removeContact(target.item.id, payload);
        break;
      case 'house':
        await farmersApi.removeHouse(target.item.id, payload);
        break;
      case 'family':
        await familyApi.removeMember(target.item.id, payload);
        break;
      case 'land':
        await landApi.removePlot(target.item.id, payload);
        break;
      case 'production':
        await productionApi.remove(target.item.id, payload);
        break;
      case 'livestock':
        await livestockApi.remove(target.item.id, payload);
        break;
      case 'beehive':
        await beekeepingApi.remove(target.item.id, payload);
        break;
      case 'asset':
        await assetsApi.remove(target.item.id, payload);
        break;
      case 'collateral':
        await collateralApi.remove(target.item.id, payload);
        break;
      default:
        break;
    }
    toast.success(`${target.title} removed and saved to history.`);
    await loadAll();
  };

  const closeFormModal = () => {
    setFormModal({ type: '', editing: null });
    setModalError(null);
  };

  const openContactModal = (row = null) => {
    setModalError(null);
    setContactForm(row
      ? {
          phoneNumber: row.phoneNumber || '',
          contactOwnerName: row.contactOwnerName || '',
          relationship: row.relationship || '',
          isPrimary: Boolean(row.isPrimary),
        }
      : { phoneNumber: '', contactOwnerName: '', relationship: '', isPrimary: false });
    setFormModal({ type: 'contact', editing: row });
  };

  const openHouseModal = (row = null) => {
    setModalError(null);
    setHouseForm(row
      ? {
          houseType: row.houseType || '',
          ownershipStatus: row.ownershipStatus || '',
          description: row.description || '',
          estimatedValue: row.estimatedValue ?? '',
          photoUrl: row.photoUrl || '',
        }
      : { houseType: '', ownershipStatus: '', description: '', estimatedValue: '', photoUrl: '' });
    setFormModal({ type: 'house', editing: row });
  };

  const openFamilyModal = (row = null) => {
    setModalError(null);
    setFamilyForm(row
      ? {
          fullName: row.fullName || '',
          gender: row.gender || 'MALE',
          dateOfBirth: row.dateOfBirth || '',
          relationship: row.relationship || '',
          phoneNumber: row.phoneNumber || '',
          photoUrl: row.photoUrl || '',
        }
      : { fullName: '', gender: 'MALE', dateOfBirth: '', relationship: '', phoneNumber: '', photoUrl: '' });
    setFormModal({ type: 'family', editing: row });
  };

  const openLandModal = (row = null) => {
    setModalError(null);
    setLandForm(row
      ? {
          landName: row.landName || '',
          areaSize: row.areaSize ?? '',
          areaUnit: row.areaUnit || 'hectare',
          latitude: row.latitude ?? '',
          longitude: row.longitude ?? '',
          locationDescription: row.locationDescription || '',
          ownershipType: row.ownershipType || '',
          currentStatus: row.currentStatus || 'CULTIVATED',
          photoUrl: row.photoUrl || '',
        }
      : { landName: '', areaSize: '', areaUnit: 'hectare', latitude: '', longitude: '', locationDescription: '', ownershipType: '', currentStatus: 'CULTIVATED', photoUrl: '' });
    setFormModal({ type: 'land', editing: row });
  };

  const openProductionModal = (row = null) => {
    setModalError(null);
    setProdForm(row
      ? {
          landPlotId: row.landPlotId || '',
          livestockId: row.livestockId || '',
          beehiveId: row.beehiveId || '',
          productName: row.productName || '',
          productionType: row.productionType || 'CROP_HARVEST',
          quantity: row.quantity ?? '',
          unit: row.unit || 'quintal',
          productionDate: row.productionDate || '',
          season: row.season || 'Meher 2026',
          totalCost: row.totalCost ?? '',
          totalRevenue: row.totalRevenue ?? '',
          photoUrl: row.photoUrl || '',
        }
      : { landPlotId: '', livestockId: '', beehiveId: '', productName: '', productionType: 'CROP_HARVEST', quantity: '', unit: 'quintal', productionDate: '', season: 'Meher 2026', totalCost: '', totalRevenue: '', photoUrl: '' });
    setFormModal({ type: 'production', editing: row });
  };

  const openLivestockModal = (row = null) => {
    setModalError(null);
    setLivestockForm(row
      ? {
          livestockTypeId: row.livestockTypeId || '',
          breed: row.breed || '',
          purpose: row.purpose || '',
          quantity: row.quantity ?? '',
          condition: row.condition || 'GOOD',
          unitValue: row.unitValue ?? '',
          photoUrl: row.photoUrl || '',
        }
      : { livestockTypeId: '', breed: '', purpose: '', quantity: '', condition: 'GOOD', unitValue: '', photoUrl: '' });
    setFormModal({ type: 'livestock', editing: row });
  };

  const openHiveModal = (row = null) => {
    setModalError(null);
    setHiveForm(row
      ? {
          hiveType: row.hiveType || 'MODERN',
          quantity: row.quantity ?? '',
          condition: row.condition || 'GOOD',
          unitValue: row.unitValue ?? '',
          photoUrl: row.photoUrl || '',
        }
      : { hiveType: 'MODERN', quantity: '', condition: 'GOOD', unitValue: '', photoUrl: '' });
    setFormModal({ type: 'beehive', editing: row });
  };

  const openAssetModal = (row = null) => {
    setModalError(null);
    setAssetForm(row
      ? {
          assetName: row.assetName || '',
          category: row.category || '',
          description: row.description || '',
          quantity: row.quantity ?? '',
          estimatedValue: row.estimatedValue ?? '',
          condition: row.condition || 'GOOD',
          photoUrl: row.photoUrl || '',
        }
      : { assetName: '', category: '', description: '', quantity: '', estimatedValue: '', condition: 'GOOD', photoUrl: '' });
    setFormModal({ type: 'asset', editing: row });
  };

  const openCollateralModal = () => {
    setModalError(null);
    setCollateralForm({ assetType: 'LAND', assetId: '', estimatedValue: '', currentValue: '', photoUrl: '' });
    setFormModal({ type: 'collateral', editing: null });
  };

  if (loading) return <LoadingState />;
  if (!farmer) return <ErrorAlert error={error || 'Farmer not found'} />;

  const tabsList = [
    { key: 'profile', label: t('tabProfile') },
    { key: 'contacts', label: `${t('tabContactsHouses')} (${contacts.length + houses.length})` },
    { key: 'family', label: `${t('tabFamily')} (${family.length})` },
    { key: 'land', label: `${t('tabLand')} (${landPlots.length})` },
    { key: 'production', label: `${t('tabProduction')} (${productions.length})` },
    { key: 'livestock', label: `${t('tabLivestock')} (${livestock.length})` },
    { key: 'beekeeping', label: `${t('tabBeekeeping')} (${beehives.length})` },
    { key: 'assets', label: `${t('tabAssets')} (${otherAssets.length})` },
    { key: 'collateral', label: `${t('tabCollateral')} (${collaterals.length})` },
    ...(canEdit ? [{ key: 'transfers', label: `${t('tabTransfers')} (${transfers.length})` }] : []),
    ...(canViewLoans ? [{ key: 'loans', label: `${t('loans')} (${farmerLoans.length})` }] : []),
  ];

  const availableAssetsForCollateral = (() => {
    switch (collateralForm.assetType) {
      case 'LAND':
        return landPlots.map((p) => ({ id: p.id, label: `${p.landName || 'Plot'} (${p.areaSize} ${p.areaUnit})` }));
      case 'LIVESTOCK':
        return livestock.map((l) => ({ id: l.id, label: `${l.livestockTypeName} (${l.quantity})` }));
      case 'BEEHIVE':
        return beehives.map((b) => ({ id: b.id, label: `${b.hiveType || 'Beehive'} (${b.quantity})` }));
      case 'HOUSE':
        return houses.map((h) => ({ id: h.id, label: `${h.houseType || 'House'}${h.ownershipStatus ? ` (${h.ownershipStatus})` : ''}` }));
      case 'OTHER':
        return otherAssets.map((o) => ({ id: o.id, label: o.assetName }));
      default:
        return [];
    }
  })();

  return (
    <div>
      <ErrorAlert error={error} onDismiss={() => setError(null)} />

      {editProfile && (
        <div className="card" style={{ marginBottom: 16 }}>
          <div className="card-header">
            <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
              <ImageThumb src={farmer.profilePhoto} alt={farmer.firstName} size={56} />
              <div>
                <h2 className="card-title" style={{ fontSize: 18 }}>
                  {`${farmer.firstName} ${farmer.middleName || ''} ${farmer.lastName || ''}`.trim()}
                </h2>
                <div style={{ fontSize: 12.5, color: 'var(--text-secondary)', marginTop: 2 }}>
                  {farmer.currentFarmerCode} • {farmer.currentKebeleName} ({farmer.currentKebeleCode})
                </div>
              </div>
            </div>
            <div style={{ display: 'flex', alignItems: 'center', gap: 8, flexWrap: 'wrap' }}>
              <StatusBadge value={farmer.status} />
              {isSuperAdmin && farmer.status === 'DELETED' && (
                <button
                  type="button"
                  className="btn btn-primary btn-sm"
                  onClick={async () => {
                    try {
                      await farmersApi.restore(farmer.id);
                      toast.success('Farmer restored.');
                      await loadAll();
                    } catch (err) {
                      setError(err);
                    }
                  }}
                >
                  {t('restore')}
                </button>
              )}
              {canEdit && (
                <button
                  type="button"
                  className={`btn btn-sm ${editingProfile ? 'btn-secondary' : 'btn-primary'}`}
                  onClick={() => setEditingProfile((prev) => !prev)}
                >
                  {editingProfile ? t('cancel') : t('edit')}
                </button>
              )}
              <Link to="/farmers" className="btn btn-secondary btn-sm">← {t('farmers')}</Link>
            </div>
          </div>

          {canEdit && editingProfile ? (
            <form
              onSubmit={(e) => {
                e.preventDefault();
                submitQueued({
                  entityName: 'farmers',
                  endpoint: `/api/farmers/${farmer.id}`,
                  method: 'PUT',
                  payload: {
                    ...editProfile,
                    dateOfBirth: editProfile.dateOfBirth || null,
                    middleName: editProfile.middleName || null,
                    lastName: editProfile.lastName || null,
                    profilePhoto: editProfile.profilePhoto || null,
                    idCardPhoto: editProfile.idCardPhoto || null,
                  },
                  summary: `Update farmer ${editProfile.firstName}`,
                  reset: () => setEditingProfile(false),
                  inModal: false,
                });
              }}
              className="form-grid"
            >
              <FormField label={t('firstName')}>
                <input className="form-input" value={editProfile.firstName} onChange={(e) => setEditProfile({ ...editProfile, firstName: e.target.value })} required />
              </FormField>
              <FormField label={t('middleName')}>
                <input className="form-input" value={editProfile.middleName} onChange={(e) => setEditProfile({ ...editProfile, middleName: e.target.value })} />
              </FormField>
              <FormField label={t('lastName')}>
                <input className="form-input" value={editProfile.lastName} onChange={(e) => setEditProfile({ ...editProfile, lastName: e.target.value })} />
              </FormField>
              <FormField label={t('phoneNumber')}>
                <input className="form-input" value={editProfile.primaryPhone} onChange={(e) => setEditProfile({ ...editProfile, primaryPhone: e.target.value })} />
              </FormField>
              <FormField label={t('dateOfBirth')}>
                <input
                  className="form-input"
                  type="date"
                  max={new Date().toISOString().slice(0, 10)}
                  value={editProfile.dateOfBirth || ''}
                  onChange={(e) => setEditProfile({ ...editProfile, dateOfBirth: e.target.value })}
                />
              </FormField>
              <FormField label={t('gender')}>
                <SearchableSelect
                  allowEmpty={false}
                  searchable={false}
                  value={editProfile.gender}
                  onChange={(val) => setEditProfile({ ...editProfile, gender: val })}
                  placeholder="Select Gender"
                  options={['MALE', 'FEMALE', 'OTHER']}
                />
              </FormField>
              <FormField label={t('maritalStatus')}>
                <SearchableSelect
                  allowEmpty={false}
                  searchable={false}
                  value={editProfile.maritalStatus}
                  onChange={(val) => setEditProfile({ ...editProfile, maritalStatus: val })}
                  placeholder="Select Marital Status"
                  options={['SINGLE', 'MARRIED', 'DIVORCED', 'WIDOWED']}
                />
              </FormField>
              <FormField label={t('educationLevel')}>
                <input className="form-input" value={editProfile.educationLevel} onChange={(e) => setEditProfile({ ...editProfile, educationLevel: e.target.value })} />
              </FormField>
              <FormField label={t('occupation')}>
                <input className="form-input" value={editProfile.occupation} onChange={(e) => setEditProfile({ ...editProfile, occupation: e.target.value })} />
              </FormField>
              <ImageUploadField
                label={t('profilePhoto')}
                value={editProfile.profilePhoto}
                onChange={(val) => setEditProfile({ ...editProfile, profilePhoto: val })}
                full
              />
              <ImageUploadField
                label={t('idCardPhoto')}
                value={editProfile.idCardPhoto}
                onChange={(val) => setEditProfile({ ...editProfile, idCardPhoto: val })}
                full
              />
              <div style={{ display: 'flex', gap: 8 }}>
                <button type="submit" className="btn btn-primary" disabled={submittingModal}>
                  {submittingModal ? t('loading') : t('update')}
                </button>
                <button
                  type="button"
                  className="btn btn-secondary"
                  onClick={() => {
                    if (farmer) {
                      setEditProfile({
                        firstName: farmer.firstName || '',
                        middleName: farmer.middleName || '',
                        lastName: farmer.lastName || '',
                        gender: farmer.gender || 'MALE',
                        dateOfBirth: farmer.dateOfBirth || '',
                        maritalStatus: farmer.maritalStatus || 'MARRIED',
                        educationLevel: farmer.educationLevel || '',
                        occupation: farmer.occupation || '',
                        primaryPhone: farmer.primaryPhone || '',
                        profilePhoto: farmer.profilePhoto || '',
                        idCardPhoto: farmer.idCardPhoto || '',
                      });
                    }
                    setEditingProfile(false);
                  }}
                >
                  {t('cancel')}
                </button>
              </div>
            </form>
          ) : (
            <div className="grid-3">
              <div><small style={{ color: 'var(--text-muted)' }}>{t('farmerCode')}</small><div style={{ fontWeight: 600 }}>{farmer.currentFarmerCode}</div></div>
              <div><small style={{ color: 'var(--text-muted)' }}>{t('gender')}</small><div>{farmer.gender || '—'}</div></div>
              <div><small style={{ color: 'var(--text-muted)' }}>{t('dateOfBirth')}</small><div>{farmer.dateOfBirth || '—'}</div></div>
              <div><small style={{ color: 'var(--text-muted)' }}>{t('phoneNumber')}</small><div>{farmer.primaryPhone || '—'}</div></div>
              <div><small style={{ color: 'var(--text-muted)' }}>{t('kebele')}</small><div>{farmer.currentKebeleName} ({farmer.currentKebeleCode})</div></div>
              <div><small style={{ color: 'var(--text-muted)' }}>{t('idCardPhoto')}</small><div style={{ marginTop: 4 }}><ImageThumb src={farmer.idCardPhoto} alt={t('idCardPhoto')} size={44} /></div></div>
              <div><small style={{ color: 'var(--text-muted)' }}>{t('maritalStatus')}</small><div>{farmer.maritalStatus || '—'}</div></div>
              <div><small style={{ color: 'var(--text-muted)' }}>{t('educationLevel')}</small><div>{farmer.educationLevel || '—'}</div></div>
              <div><small style={{ color: 'var(--text-muted)' }}>{t('occupation')}</small><div>{farmer.occupation || '—'}</div></div>
            </div>
          )}
        </div>
      )}

      <div className="tabs">
        {tabsList.map((item) => (
          <button
            key={item.key}
            type="button"
            className={`tab-btn ${tab === item.key ? 'active' : ''}`}
            onClick={() => setTab(item.key)}
          >
            {item.label}
          </button>
        ))}
      </div>

      {tab === 'profile' && (
        <div className="grid-2">
            <div className="card">
              <div className="card-header">
                <h3 className="card-title">Contacts ({contacts.length})</h3>
                <button type="button" className="btn btn-sm btn-secondary" onClick={() => setTab('contacts')}>
                  {t('viewDetails')}
                </button>
              </div>
              <DataTable
                rows={contacts}
                columns={[
                  { key: 'phoneNumber', label: t('phoneNumber') },
                  { key: 'contactOwnerName', label: t('fullName') },
                  { key: 'relationship', label: 'Relationship' },
                  { key: 'isPrimary', label: 'Primary', render: (r) => <StatusBadge value={r.isPrimary ? 'TRUE' : 'FALSE'} label={r.isPrimary ? 'Yes' : 'No'} /> },
                ]}
              />
            </div>

            <div className="card">
              <div className="card-header">
                <h3 className="card-title">Houses ({houses.length})</h3>
                <button type="button" className="btn btn-sm btn-secondary" onClick={() => setTab('contacts')}>
                  {t('viewDetails')}
                </button>
              </div>
              <DataTable
                rows={houses}
                columns={[
                  { key: 'photoUrl', label: t('photo'), render: (r) => <ImageThumb src={r.photoUrl} alt={r.houseType || 'House'} /> },
                  { key: 'houseType', label: 'Type' },
                  { key: 'ownershipStatus', label: 'Ownership' },
                  { key: 'estimatedValue', label: 'Estimated Value', numeric: true },
                ]}
              />
            </div>
          </div>
      )}

      {tab === 'contacts' && (
        <div>
          <div className="grid-2">
            <div className="card">
              <div className="card-header">
                <h3 className="card-title">Contacts ({contacts.length})</h3>
                {canEdit && (
                  <button type="button" className="btn btn-primary btn-sm" onClick={() => openContactModal()}>
                    + Add Contact
                  </button>
                )}
              </div>
              <DataTable
                rows={contacts}
                columns={[
                  { key: 'phoneNumber', label: t('phoneNumber') },
                  { key: 'contactOwnerName', label: 'Owner' },
                  { key: 'relationship', label: 'Relationship' },
                  { key: 'isPrimary', label: 'Primary', render: (c) => <StatusBadge value={c.isPrimary ? 'TRUE' : 'FALSE'} label={c.isPrimary ? 'Yes' : 'No'} /> },
                  ...(canEdit ? [{
                    key: 'actions',
                    label: t('actions'),
                    render: (c) => (
                      <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                        <button type="button" className="btn btn-sm btn-secondary" onClick={() => openContactModal(c)}>
                          {t('edit')}
                        </button>
                        <button
                          type="button"
                          className="btn btn-sm btn-danger"
                          onClick={() => setRemoveTarget({ kind: 'contact', title: 'Contact', label: c.phoneNumber, item: c })}
                        >
                          Remove
                        </button>
                      </div>
                    ),
                  }] : []),
                ]}
              />
            </div>

            <div className="card">
              <div className="card-header">
                <h3 className="card-title">Houses ({houses.length})</h3>
                {canEdit && (
                  <button type="button" className="btn btn-primary btn-sm" onClick={() => openHouseModal()}>
                    + Add House
                  </button>
                )}
              </div>
              <DataTable
                rows={houses}
                columns={[
                  { key: 'photoUrl', label: t('photo'), render: (r) => <ImageThumb src={r.photoUrl} alt={r.houseType || 'House'} /> },
                  { key: 'houseType', label: 'Type' },
                  { key: 'ownershipStatus', label: 'Ownership' },
                  { key: 'estimatedValue', label: 'Value', numeric: true },
                  ...(canEdit ? [{
                    key: 'actions',
                    label: t('actions'),
                    render: (r) => (
                      <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                        <button type="button" className="btn btn-sm btn-secondary" onClick={() => openHouseModal(r)}>
                          {t('edit')}
                        </button>
                        <button
                          type="button"
                          className="btn btn-sm btn-danger"
                          onClick={() => setRemoveTarget({ kind: 'house', title: 'House', label: r.houseType || 'House', item: r })}
                        >
                          Remove
                        </button>
                      </div>
                    ),
                  }] : []),
                ]}
              />
            </div>
          </div>
          {renderSectionHistory(['CONTACT', 'HOUSE'], 'Contacts & Houses History')}
        </div>
      )}

      {tab === 'family' && (
        <div>
          <div className="card">
            <div className="card-header">
              <h3 className="card-title">Family Members ({family.length})</h3>
              {canEdit && (
                <button type="button" className="btn btn-primary btn-sm" onClick={() => openFamilyModal()}>
                  + Add Family Member
                </button>
              )}
            </div>
            <DataTable
              rows={family}
              columns={[
                { key: 'photoUrl', label: t('photo'), render: (m) => <ImageThumb src={m.photoUrl} alt={m.fullName} /> },
                { key: 'fullName', label: t('fullName') },
                { key: 'relationship', label: 'Relationship' },
                { key: 'gender', label: t('gender') },
                { key: 'phoneNumber', label: t('phoneNumber') },
                ...(canEdit ? [{
                  key: 'actions',
                  label: t('actions'),
                  render: (m) => (
                    <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                      <button type="button" className="btn btn-sm btn-secondary" onClick={() => openFamilyModal(m)}>
                        {t('edit')}
                      </button>
                      <button
                        type="button"
                        className="btn btn-sm btn-danger"
                        onClick={() => setRemoveTarget({ kind: 'family', title: 'Family Member', label: m.fullName, item: m })}
                      >
                        Remove
                      </button>
                    </div>
                  ),
                }] : []),
              ]}
            />
          </div>
          {renderSectionHistory(['FAMILY'], 'Family History')}
        </div>
      )}

      {tab === 'land' && (
        <div>
          <div className="card">
            <div className="card-header">
              <h3 className="card-title">Land Plots ({landPlots.length})</h3>
              {canEdit && (
                <button type="button" className="btn btn-primary btn-sm" onClick={() => openLandModal()}>
                  + Add Land Plot
                </button>
              )}
            </div>
            <DataTable
              rows={landPlots}
              columns={[
                { key: 'photoUrl', label: t('photo'), render: (p) => <ImageThumb src={p.photoUrl} alt={p.landName || 'Land Plot'} /> },
                { key: 'landName', label: 'Name' },
                { key: 'areaSize', label: 'Size', numeric: true },
                { key: 'areaUnit', label: 'Unit' },
                { key: 'ownershipType', label: 'Ownership' },
                { key: 'currentStatus', label: t('status'), render: (p) => <StatusBadge value={p.currentStatus} /> },
                {
                  key: 'docs',
                  label: t('actions'),
                  render: (p) => (
                    <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                      {canEdit && (
                        <button type="button" className="btn btn-sm btn-secondary" onClick={() => openLandModal(p)}>
                          {t('edit')}
                        </button>
                      )}
                      <button
                        type="button"
                        className="btn btn-sm btn-secondary"
                        onClick={async () => {
                          try {
                            const crops = await landApi.listCrops(p.id);
                            setLandCropsModal({ open: true, plot: p, crops, canEdit });
                          } catch (err) {
                            setError(err);
                          }
                        }}
                      >
                        Crops
                      </button>
                      <button
                        type="button"
                        className="btn btn-sm btn-secondary"
                        onClick={async () => {
                          try {
                            setSubModalError(null);
                            const docs = await landApi.listDocuments(p.id);
                            setLandDocsModal({ open: true, plot: p, docs });
                          } catch (err) {
                            setError(err);
                          }
                        }}
                      >
                        Docs
                      </button>
                      {canEdit && (
                        <button
                          type="button"
                          className="btn btn-sm btn-danger"
                          onClick={() => setRemoveTarget({ kind: 'land', title: 'Land Plot', label: p.landName || `${p.areaSize} ${p.areaUnit}`, item: p })}
                        >
                          Remove
                        </button>
                      )}
                    </div>
                  ),
                },
              ]}
            />
          </div>
          {renderSectionHistory(['LAND'], 'Land Plots History')}
        </div>
      )}

      {tab === 'production' && (
        <div>
          <div className="card">
            <div className="card-header">
              <h3 className="card-title">Production Records ({productions.length})</h3>
              {canEdit && (
                <button type="button" className="btn btn-primary btn-sm" onClick={() => openProductionModal()}>
                  + Add Production
                </button>
              )}
            </div>
            <DataTable
              rows={productions}
              columns={[
                { key: 'photoUrl', label: t('photo'), render: (r) => <ImageThumb src={r.photoUrl} alt={r.productName} /> },
                { key: 'productName', label: 'Product' },
                { key: 'productionType', label: 'Type' },
                { key: 'season', label: 'Season' },
                { key: 'quantity', label: 'Qty', numeric: true },
                { key: 'unit', label: 'Unit' },
                { key: 'productionDate', label: 'Date' },
                { key: 'totalRevenue', label: 'Revenue', numeric: true },
                { key: 'profit', label: 'Profit', numeric: true },
                ...(canEdit ? [{
                  key: 'actions',
                  label: t('actions'),
                  render: (r) => (
                    <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                      <button type="button" className="btn btn-sm btn-secondary" onClick={() => openProductionModal(r)}>
                        {t('edit')}
                      </button>
                      <button
                        type="button"
                        className="btn btn-sm btn-danger"
                        onClick={() => setRemoveTarget({ kind: 'production', title: 'Production Record', label: r.productName, item: r })}
                      >
                        Remove
                      </button>
                    </div>
                  ),
                }] : []),
              ]}
            />
          </div>
          {renderSectionHistory(['PRODUCTION'], 'Production History')}
        </div>
      )}

      {tab === 'livestock' && (
        <div>
          <div className="card">
            <div className="card-header">
              <h3 className="card-title">Livestock ({livestock.length})</h3>
              <div style={{ display: 'flex', gap: 8 }}>
                {isSuperAdmin && (
                  <button type="button" className="btn btn-sm btn-secondary" onClick={() => setLivestockTypeOpen(true)}>
                    + New Livestock Type
                  </button>
                )}
                {canEdit && (
                  <button type="button" className="btn btn-primary btn-sm" onClick={() => openLivestockModal()}>
                    + Add Livestock
                  </button>
                )}
              </div>
            </div>
            <DataTable
              rows={livestock}
              columns={[
                { key: 'photoUrl', label: t('photo'), render: (l) => <ImageThumb src={l.photoUrl} alt={l.livestockTypeName} /> },
                { key: 'livestockTypeName', label: 'Type' },
                { key: 'breed', label: 'Breed' },
                { key: 'quantity', label: 'Quantity', numeric: true },
                { key: 'unitValue', label: 'Unit Value', numeric: true },
                { key: 'totalValue', label: 'Total Value', numeric: true },
                {
                  key: 'actions',
                  label: t('actions'),
                  render: (l) => (
                    <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                      {canEdit && (
                        <button type="button" className="btn btn-sm btn-secondary" onClick={() => openLivestockModal(l)}>
                          {t('edit')}
                        </button>
                      )}
                      <button
                        type="button"
                        className="btn btn-sm btn-secondary"
                        onClick={async () => {
                          try {
                            const products = await livestockApi.listProducts(l.id);
                            setLivestockModal({ open: true, livestock: l, products, canEdit });
                          } catch (err) {
                            setError(err);
                          }
                        }}
                      >
                        Products
                      </button>
                      {canEdit && (
                        <button
                          type="button"
                          className="btn btn-sm btn-danger"
                          onClick={() => setRemoveTarget({ kind: 'livestock', title: 'Livestock', label: `${l.livestockTypeName} (${l.quantity})`, item: l })}
                        >
                          Remove
                        </button>
                      )}
                    </div>
                  ),
                },
              ]}
            />
          </div>
          {renderSectionHistory(['LIVESTOCK'], 'Livestock History')}
        </div>
      )}

      {tab === 'beekeeping' && (
        <div>
          <div className="card">
            <div className="card-header">
              <h3 className="card-title">Beehives ({beehives.length})</h3>
              {canEdit && (
                <button type="button" className="btn btn-primary btn-sm" onClick={() => openHiveModal()}>
                  + Add Beehive
                </button>
              )}
            </div>
            <DataTable
              rows={beehives}
              columns={[
                { key: 'photoUrl', label: t('photo'), render: (b) => <ImageThumb src={b.photoUrl} alt={b.hiveType || 'Beehive'} /> },
                { key: 'hiveType', label: 'Hive Type' },
                { key: 'quantity', label: 'Quantity', numeric: true },
                { key: 'condition', label: 'Condition' },
                { key: 'totalValue', label: 'Total Value', numeric: true },
                {
                  key: 'actions',
                  label: t('actions'),
                  render: (b) => (
                    <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                      {canEdit && (
                        <button type="button" className="btn btn-sm btn-secondary" onClick={() => openHiveModal(b)}>
                          {t('edit')}
                        </button>
                      )}
                      <button
                        type="button"
                        className="btn btn-sm btn-secondary"
                        onClick={async () => {
                          try {
                            const honey = await beekeepingApi.listHoney(b.id);
                            setBeehiveModal({ open: true, beehive: b, honey, canEdit });
                          } catch (err) {
                            setError(err);
                          }
                        }}
                      >
                        Honey
                      </button>
                      {canEdit && (
                        <button
                          type="button"
                          className="btn btn-sm btn-danger"
                          onClick={() => setRemoveTarget({ kind: 'beehive', title: 'Beehive', label: `${b.hiveType || 'Beehive'} (${b.quantity})`, item: b })}
                        >
                          Remove
                        </button>
                      )}
                    </div>
                  ),
                },
              ]}
            />
          </div>
          {renderSectionHistory(['BEEHIVE'], 'Beekeeping History')}
        </div>
      )}

      {tab === 'assets' && (
        <div>
          <div className="card">
            <div className="card-header">
              <h3 className="card-title">Other Assets ({otherAssets.length})</h3>
              {canEdit && (
                <button type="button" className="btn btn-primary btn-sm" onClick={() => openAssetModal()}>
                  + Add Asset
                </button>
              )}
            </div>
            <DataTable
              rows={otherAssets}
              columns={[
                { key: 'photoUrl', label: t('photo'), render: (a) => <ImageThumb src={a.photoUrl} alt={a.assetName} /> },
                { key: 'assetName', label: 'Asset' },
                { key: 'category', label: 'Category' },
                { key: 'quantity', label: 'Quantity', numeric: true },
                { key: 'estimatedValue', label: 'Estimated Value', numeric: true },
                { key: 'condition', label: 'Condition' },
                {
                  key: 'photos',
                  label: t('actions'),
                  render: (a) => (
                    <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                      {canEdit && (
                        <button type="button" className="btn btn-sm btn-secondary" onClick={() => openAssetModal(a)}>
                          {t('edit')}
                        </button>
                      )}
                      <button
                        type="button"
                        className="btn btn-sm btn-secondary"
                        onClick={async () => {
                          try {
                            setSubModalError(null);
                            const photos = await assetsApi.listPhotos(a.id);
                            setAssetPhotosModal({ open: true, asset: a, photos });
                          } catch (err) {
                            setError(err);
                          }
                        }}
                      >
                        Photos
                      </button>
                      {canEdit && (
                        <button
                          type="button"
                          className="btn btn-sm btn-danger"
                          onClick={() => setRemoveTarget({ kind: 'asset', title: 'Other Asset', label: a.assetName, item: a })}
                        >
                          Remove
                        </button>
                      )}
                    </div>
                  ),
                },
              ]}
            />
          </div>
          {renderSectionHistory(['OTHER_ASSET'], 'Other Assets History')}
        </div>
      )}

      {tab === 'collateral' && (
        <div>
          <div className="card">
            <div className="card-header">
              <h3 className="card-title">Collateral Assets ({collaterals.length})</h3>
              {canEdit && (
                <button type="button" className="btn btn-primary btn-sm" onClick={openCollateralModal}>
                  + Register Collateral
                </button>
              )}
            </div>
            <DataTable
              rows={collaterals}
              columns={[
                { key: 'photoUrl', label: t('photo'), render: (c) => <ImageThumb src={c.photoUrl} alt={c.assetType} /> },
                { key: 'assetType', label: 'Type' },
                { key: 'estimatedValue', label: 'Estimated Value', numeric: true },
                { key: 'currentValue', label: 'Current Value', numeric: true },
                { key: 'status', label: t('status'), render: (c) => <StatusBadge value={c.status} /> },
                {
                  key: 'actions',
                  label: t('actions'),
                  render: (c) => (
                    <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                      {canEdit && (
                        <button
                          type="button"
                          className="btn btn-sm btn-primary"
                          onClick={() => setUpdateCollateralTarget(c)}
                        >
                          Update Value
                        </button>
                      )}
                      <button
                        type="button"
                        className="btn btn-sm btn-secondary"
                        onClick={async () => {
                          try {
                            const rows = await collateralApi.listHistory(c.id);
                            setHistoryRows(rows);
                            setHistoryOpen(true);
                          } catch (err) {
                            setError(err);
                          }
                        }}
                      >
                        Value History
                      </button>
                      {canEdit && c.status !== 'LOCKED' && (
                        <button
                          type="button"
                          className="btn btn-sm btn-danger"
                          onClick={() => setRemoveTarget({ kind: 'collateral', title: 'Collateral', label: c.assetType, item: c })}
                        >
                          Remove
                        </button>
                      )}
                    </div>
                  ),
                },
              ]}
            />
          </div>
          {renderSectionHistory(['COLLATERAL'], 'Collateral History')}
        </div>
      )}

      {tab === 'transfers' && canEdit && (
        <div className="card">
          <div className="card-header">
            <h3 className="card-title">Farmer Transfers ({transfers.length})</h3>
            <Link to="/transfers" className="btn btn-sm btn-primary">Manage Transfers</Link>
          </div>
          <DataTable
            rows={transfers}
            columns={[
              { key: 'requestDate', label: 'Requested At' },
              { key: 'status', label: t('status'), render: (r) => <StatusBadge value={r.status} /> },
              { key: 'reason', label: 'Reason' },
            ]}
          />
        </div>
      )}

      {tab === 'loans' && canViewLoans && (
        <div className="card">
          <div className="card-header">
            <h3 className="card-title">{t('loans')} ({farmerLoans.length})</h3>
            <Link to="/loans" className="btn btn-sm btn-primary">Manage Loans</Link>
          </div>
          <DataTable
            rows={farmerLoans}
            emptyMessage="No loans for this farmer in your bank scope."
            columns={[
              { key: 'bankName', label: 'Bank' },
              { key: 'originatingBranchName', label: 'Branch' },
              { key: 'approvedAmount', label: t('approvedAmount'), numeric: true },
              { key: 'totalPayable', label: 'Total Payable', numeric: true },
              { key: 'outstandingBalance', label: t('outstandingBalance'), numeric: true },
              { key: 'dueDate', label: 'Due Date' },
              { key: 'status', label: t('status'), render: (l) => <StatusBadge value={l.status} /> },
            ]}
          />
        </div>
      )}

      <Modal
        open={formModal.type === 'contact'}
        title={formModal.editing ? 'Edit Contact' : 'Add Contact'}
        onClose={closeFormModal}
        footer={(
          <>
            <button type="button" className="btn btn-secondary" onClick={closeFormModal}>{t('cancel')}</button>
            <button type="submit" form="contact-modal-form" className="btn btn-primary" disabled={submittingModal}>{formModal.editing ? t('update') : t('save')}</button>
          </>
        )}
      >
        <ErrorAlert error={modalError} onDismiss={() => setModalError(null)} />
        <form
          id="contact-modal-form"
          onSubmit={(e) => {
            e.preventDefault();
            submitQueued({
              entityName: 'farmer_contacts',
              endpoint: formModal.editing ? `/api/farmers/contacts/${formModal.editing.id}` : `/api/farmers/${farmer.id}/contacts`,
              method: formModal.editing ? 'PUT' : 'POST',
              payload: contactForm,
              summary: `${formModal.editing ? 'Update' : 'Add'} contact ${contactForm.phoneNumber}`,
              reset: closeFormModal,
            });
          }}
          className="form-grid"
        >
          <FormField label={t('phoneNumber')}>
            <input className="form-input" value={contactForm.phoneNumber} onChange={(e) => setContactForm({ ...contactForm, phoneNumber: e.target.value })} required />
          </FormField>
          <FormField label="Owner Name">
            <input className="form-input" value={contactForm.contactOwnerName} onChange={(e) => setContactForm({ ...contactForm, contactOwnerName: e.target.value })} />
          </FormField>
          <FormField label="Relationship">
            <input className="form-input" value={contactForm.relationship} onChange={(e) => setContactForm({ ...contactForm, relationship: e.target.value })} />
          </FormField>
          <FormField label="Primary Contact">
            <label style={{ display: 'flex', alignItems: 'center', gap: 6, marginTop: 8 }}>
              <input type="checkbox" checked={contactForm.isPrimary} onChange={(e) => setContactForm({ ...contactForm, isPrimary: e.target.checked })} />
              <span>Primary</span>
            </label>
          </FormField>
        </form>
      </Modal>

      <Modal
        open={formModal.type === 'house'}
        title={formModal.editing ? 'Edit House' : 'Add House'}
        onClose={closeFormModal}
        footer={(
          <>
            <button type="button" className="btn btn-secondary" onClick={closeFormModal}>{t('cancel')}</button>
            <button type="submit" form="house-modal-form" className="btn btn-primary" disabled={submittingModal}>{formModal.editing ? t('update') : t('save')}</button>
          </>
        )}
      >
        <ErrorAlert error={modalError} onDismiss={() => setModalError(null)} />
        <form
          id="house-modal-form"
          onSubmit={(e) => {
            e.preventDefault();
            submitQueued({
              entityName: 'farmer_houses',
              endpoint: formModal.editing ? `/api/farmers/houses/${formModal.editing.id}` : `/api/farmers/${farmer.id}/houses`,
              method: formModal.editing ? 'PUT' : 'POST',
              payload: { ...houseForm, estimatedValue: houseForm.estimatedValue ? Number(houseForm.estimatedValue) : null },
              summary: `${formModal.editing ? 'Update' : 'Add'} house ${houseForm.houseType}`,
              reset: closeFormModal,
            });
          }}
          className="form-grid"
        >
          <FormField label="House Type">
            <input className="form-input" value={houseForm.houseType} onChange={(e) => setHouseForm({ ...houseForm, houseType: e.target.value })} />
          </FormField>
          <FormField label="Ownership">
            <input className="form-input" value={houseForm.ownershipStatus} onChange={(e) => setHouseForm({ ...houseForm, ownershipStatus: e.target.value })} />
          </FormField>
          <FormField label="Estimated Value">
            <input className="form-input" type="number" step="0.01" value={houseForm.estimatedValue} onChange={(e) => setHouseForm({ ...houseForm, estimatedValue: e.target.value })} />
          </FormField>
          <FormField label="Description">
            <input className="form-input" value={houseForm.description} onChange={(e) => setHouseForm({ ...houseForm, description: e.target.value })} />
          </FormField>
          <ImageUploadField label={t('photo')} value={houseForm.photoUrl} onChange={(val) => setHouseForm({ ...houseForm, photoUrl: val })} full />
        </form>
      </Modal>

      <Modal
        open={formModal.type === 'family'}
        title={formModal.editing ? 'Edit Family Member' : 'Add Family Member'}
        onClose={closeFormModal}
        footer={(
          <>
            <button type="button" className="btn btn-secondary" onClick={closeFormModal}>{t('cancel')}</button>
            <button type="submit" form="family-modal-form" className="btn btn-primary" disabled={submittingModal}>{formModal.editing ? t('update') : t('save')}</button>
          </>
        )}
      >
        <ErrorAlert error={modalError} onDismiss={() => setModalError(null)} />
        <form
          id="family-modal-form"
          onSubmit={(e) => {
            e.preventDefault();
            submitQueued({
              entityName: 'family_members',
              endpoint: formModal.editing ? `/api/family-members/${formModal.editing.id}` : `/api/farmers/${farmer.id}/family-members`,
              method: formModal.editing ? 'PUT' : 'POST',
              payload: { ...familyForm, dateOfBirth: familyForm.dateOfBirth || null },
              summary: `${formModal.editing ? 'Update' : 'Add'} family member ${familyForm.fullName}`,
              reset: closeFormModal,
            });
          }}
          className="form-grid"
        >
          <FormField label={t('fullName')}>
            <input className="form-input" value={familyForm.fullName} onChange={(e) => setFamilyForm({ ...familyForm, fullName: e.target.value })} required />
          </FormField>
          <FormField label="Relationship">
            <input className="form-input" value={familyForm.relationship} onChange={(e) => setFamilyForm({ ...familyForm, relationship: e.target.value })} />
          </FormField>
          <FormField label={t('gender')}>
            <SearchableSelect
              allowEmpty={false}
              searchable={false}
              value={familyForm.gender}
              onChange={(val) => setFamilyForm({ ...familyForm, gender: val })}
              placeholder="Select Gender"
              options={['MALE', 'FEMALE', 'OTHER']}
            />
          </FormField>
          <FormField label={t('phoneNumber')}>
            <input className="form-input" value={familyForm.phoneNumber} onChange={(e) => setFamilyForm({ ...familyForm, phoneNumber: e.target.value })} />
          </FormField>
          <FormField label="Date of Birth">
            <input className="form-input" type="date" value={familyForm.dateOfBirth} onChange={(e) => setFamilyForm({ ...familyForm, dateOfBirth: e.target.value })} />
          </FormField>
          <ImageUploadField label={t('photo')} value={familyForm.photoUrl} onChange={(val) => setFamilyForm({ ...familyForm, photoUrl: val })} full />
        </form>
      </Modal>

      <Modal
        open={formModal.type === 'land'}
        title={formModal.editing ? 'Edit Land Plot' : 'Add Land Plot'}
        onClose={closeFormModal}
        footer={(
          <>
            <button type="button" className="btn btn-secondary" onClick={closeFormModal}>{t('cancel')}</button>
            <button type="submit" form="land-modal-form" className="btn btn-primary" disabled={submittingModal}>{formModal.editing ? t('update') : t('save')}</button>
          </>
        )}
      >
        <ErrorAlert error={modalError} onDismiss={() => setModalError(null)} />
        <form
          id="land-modal-form"
          onSubmit={(e) => {
            e.preventDefault();
            submitQueued({
              entityName: 'land_plots',
              endpoint: formModal.editing ? `/api/land-plots/${formModal.editing.id}` : `/api/farmers/${farmer.id}/land-plots`,
              method: formModal.editing ? 'PUT' : 'POST',
              payload: {
                ...landForm,
                areaSize: Number(landForm.areaSize),
                latitude: landForm.latitude !== '' && landForm.latitude !== null ? Number(landForm.latitude) : null,
                longitude: landForm.longitude !== '' && landForm.longitude !== null ? Number(landForm.longitude) : null,
                locationDescription: landForm.locationDescription || null,
                photoUrl: landForm.photoUrl || null,
              },
              summary: `${formModal.editing ? 'Update' : 'Add'} land plot ${landForm.landName || landForm.areaSize}`,
              reset: closeFormModal,
            });
          }}
          className="form-grid"
        >
          <FormField label="Land Name">
            <input className="form-input" value={landForm.landName} onChange={(e) => setLandForm({ ...landForm, landName: e.target.value })} />
          </FormField>
          <FormField label="Area Size">
            <input className="form-input" type="number" step="0.01" value={landForm.areaSize} onChange={(e) => setLandForm({ ...landForm, areaSize: e.target.value })} required />
          </FormField>
          <FormField label="Area Unit">
            <input className="form-input" value={landForm.areaUnit} onChange={(e) => setLandForm({ ...landForm, areaUnit: e.target.value })} required />
          </FormField>
          <FormField label="Ownership Type">
            <input className="form-input" value={landForm.ownershipType} onChange={(e) => setLandForm({ ...landForm, ownershipType: e.target.value })} />
          </FormField>
          <FormField label="Latitude">
            <input className="form-input" type="number" step="0.000001" value={landForm.latitude} onChange={(e) => setLandForm({ ...landForm, latitude: e.target.value })} />
          </FormField>
          <FormField label="Longitude">
            <input className="form-input" type="number" step="0.000001" value={landForm.longitude} onChange={(e) => setLandForm({ ...landForm, longitude: e.target.value })} />
          </FormField>
          <FormField label="Current Status">
            <input className="form-input" value={landForm.currentStatus} onChange={(e) => setLandForm({ ...landForm, currentStatus: e.target.value })} />
          </FormField>
          <FormField label="Location Description">
            <input className="form-input" value={landForm.locationDescription} onChange={(e) => setLandForm({ ...landForm, locationDescription: e.target.value })} />
          </FormField>
          <ImageUploadField label={t('photo')} value={landForm.photoUrl} onChange={(val) => setLandForm({ ...landForm, photoUrl: val })} full />
        </form>
      </Modal>

      <Modal
        open={formModal.type === 'production'}
        title={formModal.editing ? 'Edit Production Record' : 'Add Production Record'}
        onClose={closeFormModal}
        footer={(
          <>
            <button type="button" className="btn btn-secondary" onClick={closeFormModal}>{t('cancel')}</button>
            <button type="submit" form="prod-modal-form" className="btn btn-primary" disabled={submittingModal}>{formModal.editing ? t('update') : t('save')}</button>
          </>
        )}
      >
        <ErrorAlert error={modalError} onDismiss={() => setModalError(null)} />
        <form
          id="prod-modal-form"
          onSubmit={(e) => {
            e.preventDefault();
            submitQueued({
              entityName: 'production_records',
              endpoint: formModal.editing ? `/api/production-records/${formModal.editing.id}` : `/api/farmers/${farmer.id}/production-records`,
              method: formModal.editing ? 'PUT' : 'POST',
              payload: {
                ...prodForm,
                landPlotId: prodForm.landPlotId || null,
                livestockId: prodForm.livestockId || null,
                beehiveId: prodForm.beehiveId || null,
                quantity: Number(prodForm.quantity),
                totalCost: prodForm.totalCost !== '' && prodForm.totalCost !== null ? Number(prodForm.totalCost) : null,
                totalRevenue: prodForm.totalRevenue !== '' && prodForm.totalRevenue !== null ? Number(prodForm.totalRevenue) : null,
                photoUrl: prodForm.photoUrl || null,
              },
              summary: `${formModal.editing ? 'Update' : 'Record'} production ${prodForm.productName}`,
              reset: closeFormModal,
            });
          }}
          className="form-grid"
        >
          <FormField label="Product Name">
            <input className="form-input" value={prodForm.productName} onChange={(e) => setProdForm({ ...prodForm, productName: e.target.value })} required />
          </FormField>
          <FormField label="Production Type">
            <input className="form-input" value={prodForm.productionType} onChange={(e) => setProdForm({ ...prodForm, productionType: e.target.value })} />
          </FormField>
          <FormField label="Season">
            <input className="form-input" value={prodForm.season} onChange={(e) => setProdForm({ ...prodForm, season: e.target.value })} />
          </FormField>
          <FormField label="Linked Land Plot (Optional)">
            <SearchableSelect
              value={prodForm.landPlotId}
              onChange={(val) => setProdForm({ ...prodForm, landPlotId: val })}
              placeholder="None"
              searchPlaceholder="Search land plot..."
              options={landPlots.map((p) => ({ value: p.id, label: String(p.landName || p.areaSize) }))}
            />
          </FormField>
          <FormField label="Linked Livestock (Optional)">
            <SearchableSelect
              value={prodForm.livestockId}
              onChange={(val) => setProdForm({ ...prodForm, livestockId: val })}
              placeholder="None"
              searchPlaceholder="Search livestock..."
              options={livestock.map((l) => ({ value: l.id, label: `${l.livestockTypeName || 'Livestock'} (${l.quantity})` }))}
            />
          </FormField>
          <FormField label="Linked Beehive (Optional)">
            <SearchableSelect
              value={prodForm.beehiveId}
              onChange={(val) => setProdForm({ ...prodForm, beehiveId: val })}
              placeholder="None"
              searchPlaceholder="Search beehive..."
              options={beehives.map((b) => ({ value: b.id, label: `${b.hiveType || 'Beehive'} (${b.quantity})` }))}
            />
          </FormField>
          <FormField label="Quantity">
            <input className="form-input" type="number" step="0.01" value={prodForm.quantity} onChange={(e) => setProdForm({ ...prodForm, quantity: e.target.value })} required />
          </FormField>
          <FormField label="Unit">
            <input className="form-input" value={prodForm.unit} onChange={(e) => setProdForm({ ...prodForm, unit: e.target.value })} required />
          </FormField>
          <FormField label="Production Date">
            <input className="form-input" type="date" value={prodForm.productionDate} onChange={(e) => setProdForm({ ...prodForm, productionDate: e.target.value })} required />
          </FormField>
          <FormField label="Total Cost">
            <input className="form-input" type="number" step="0.01" value={prodForm.totalCost} onChange={(e) => setProdForm({ ...prodForm, totalCost: e.target.value })} />
          </FormField>
          <FormField label="Total Revenue">
            <input className="form-input" type="number" step="0.01" value={prodForm.totalRevenue} onChange={(e) => setProdForm({ ...prodForm, totalRevenue: e.target.value })} />
          </FormField>
          <ImageUploadField label={t('photo')} value={prodForm.photoUrl} onChange={(val) => setProdForm({ ...prodForm, photoUrl: val })} full />
        </form>
      </Modal>

      <Modal
        open={formModal.type === 'livestock'}
        title={formModal.editing ? 'Edit Livestock' : 'Add Livestock'}
        onClose={closeFormModal}
        footer={(
          <>
            <button type="button" className="btn btn-secondary" onClick={closeFormModal}>{t('cancel')}</button>
            <button type="submit" form="livestock-modal-form" className="btn btn-primary" disabled={submittingModal}>{formModal.editing ? t('update') : t('save')}</button>
          </>
        )}
      >
        <ErrorAlert error={modalError} onDismiss={() => setModalError(null)} />
        <form
          id="livestock-modal-form"
          onSubmit={(e) => {
            e.preventDefault();
            submitQueued({
              entityName: 'livestock',
              endpoint: formModal.editing ? `/api/livestock/${formModal.editing.id}` : `/api/farmers/${farmer.id}/livestock`,
              method: formModal.editing ? 'PUT' : 'POST',
              payload: {
                ...livestockForm,
                quantity: Number(livestockForm.quantity),
                unitValue: livestockForm.unitValue ? Number(livestockForm.unitValue) : null,
              },
              summary: `${formModal.editing ? 'Update' : 'Add'} livestock (${livestockForm.quantity})`,
              reset: closeFormModal,
            });
          }}
          className="form-grid"
        >
          <FormField label="Livestock Type">
            <SearchableSelect
              required
              value={livestockForm.livestockTypeId}
              onChange={(val) => setLivestockForm({ ...livestockForm, livestockTypeId: val })}
              placeholder="Select Type"
              searchPlaceholder="Search livestock type..."
              options={livestockTypes.map((lt) => ({ value: lt.id, label: lt.name }))}
            />
          </FormField>
          <FormField label="Quantity">
            <input className="form-input" type="number" min="1" value={livestockForm.quantity} onChange={(e) => setLivestockForm({ ...livestockForm, quantity: e.target.value })} required />
          </FormField>
          <FormField label="Breed">
            <input className="form-input" value={livestockForm.breed} onChange={(e) => setLivestockForm({ ...livestockForm, breed: e.target.value })} />
          </FormField>
          <FormField label="Unit Value (ETB)">
            <input className="form-input" type="number" step="0.01" value={livestockForm.unitValue} onChange={(e) => setLivestockForm({ ...livestockForm, unitValue: e.target.value })} />
          </FormField>
          <FormField label="Purpose">
            <input className="form-input" value={livestockForm.purpose} onChange={(e) => setLivestockForm({ ...livestockForm, purpose: e.target.value })} />
          </FormField>
          <FormField label="Condition">
            <input className="form-input" value={livestockForm.condition} onChange={(e) => setLivestockForm({ ...livestockForm, condition: e.target.value })} />
          </FormField>
          <ImageUploadField label={t('photo')} value={livestockForm.photoUrl} onChange={(val) => setLivestockForm({ ...livestockForm, photoUrl: val })} full />
        </form>
      </Modal>

      <Modal
        open={formModal.type === 'beehive'}
        title={formModal.editing ? 'Edit Beehive' : 'Add Beehive'}
        onClose={closeFormModal}
        footer={(
          <>
            <button type="button" className="btn btn-secondary" onClick={closeFormModal}>{t('cancel')}</button>
            <button type="submit" form="hive-modal-form" className="btn btn-primary" disabled={submittingModal}>{formModal.editing ? t('update') : t('save')}</button>
          </>
        )}
      >
        <ErrorAlert error={modalError} onDismiss={() => setModalError(null)} />
        <form
          id="hive-modal-form"
          onSubmit={(e) => {
            e.preventDefault();
            submitQueued({
              entityName: 'beehives',
              endpoint: formModal.editing ? `/api/beehives/${formModal.editing.id}` : `/api/farmers/${farmer.id}/beehives`,
              method: formModal.editing ? 'PUT' : 'POST',
              payload: {
                ...hiveForm,
                quantity: Number(hiveForm.quantity),
                unitValue: hiveForm.unitValue ? Number(hiveForm.unitValue) : null,
              },
              summary: `${formModal.editing ? 'Update' : 'Add'} beehive (${hiveForm.quantity})`,
              reset: closeFormModal,
            });
          }}
          className="form-grid"
        >
          <FormField label="Hive Type">
            <input className="form-input" value={hiveForm.hiveType} onChange={(e) => setHiveForm({ ...hiveForm, hiveType: e.target.value })} />
          </FormField>
          <FormField label="Quantity">
            <input className="form-input" type="number" min="1" value={hiveForm.quantity} onChange={(e) => setHiveForm({ ...hiveForm, quantity: e.target.value })} required />
          </FormField>
          <FormField label="Condition">
            <input className="form-input" value={hiveForm.condition} onChange={(e) => setHiveForm({ ...hiveForm, condition: e.target.value })} />
          </FormField>
          <FormField label="Unit Value">
            <input className="form-input" type="number" step="0.01" value={hiveForm.unitValue} onChange={(e) => setHiveForm({ ...hiveForm, unitValue: e.target.value })} />
          </FormField>
          <ImageUploadField label={t('photo')} value={hiveForm.photoUrl} onChange={(val) => setHiveForm({ ...hiveForm, photoUrl: val })} full />
        </form>
      </Modal>

      <Modal
        open={formModal.type === 'asset'}
        title={formModal.editing ? 'Edit Asset' : 'Add Asset'}
        onClose={closeFormModal}
        footer={(
          <>
            <button type="button" className="btn btn-secondary" onClick={closeFormModal}>{t('cancel')}</button>
            <button type="submit" form="asset-modal-form" className="btn btn-primary" disabled={submittingModal}>{formModal.editing ? t('update') : t('save')}</button>
          </>
        )}
      >
        <ErrorAlert error={modalError} onDismiss={() => setModalError(null)} />
        <form
          id="asset-modal-form"
          onSubmit={(e) => {
            e.preventDefault();
            submitQueued({
              entityName: 'other_assets',
              endpoint: formModal.editing ? `/api/other-assets/${formModal.editing.id}` : `/api/farmers/${farmer.id}/other-assets`,
              method: formModal.editing ? 'PUT' : 'POST',
              payload: {
                ...assetForm,
                quantity: assetForm.quantity ? Number(assetForm.quantity) : null,
                estimatedValue: assetForm.estimatedValue ? Number(assetForm.estimatedValue) : null,
              },
              summary: `${formModal.editing ? 'Update' : 'Add'} asset ${assetForm.assetName}`,
              reset: closeFormModal,
            });
          }}
          className="form-grid"
        >
          <FormField label="Asset Name">
            <input className="form-input" value={assetForm.assetName} onChange={(e) => setAssetForm({ ...assetForm, assetName: e.target.value })} required />
          </FormField>
          <FormField label="Category">
            <input className="form-input" value={assetForm.category} onChange={(e) => setAssetForm({ ...assetForm, category: e.target.value })} />
          </FormField>
          <FormField label="Quantity">
            <input className="form-input" type="number" value={assetForm.quantity} onChange={(e) => setAssetForm({ ...assetForm, quantity: e.target.value })} />
          </FormField>
          <FormField label="Estimated Value">
            <input className="form-input" type="number" step="0.01" value={assetForm.estimatedValue} onChange={(e) => setAssetForm({ ...assetForm, estimatedValue: e.target.value })} />
          </FormField>
          <FormField label="Condition">
            <input className="form-input" value={assetForm.condition} onChange={(e) => setAssetForm({ ...assetForm, condition: e.target.value })} />
          </FormField>
          <FormField label="Description">
            <input className="form-input" value={assetForm.description} onChange={(e) => setAssetForm({ ...assetForm, description: e.target.value })} />
          </FormField>
          <ImageUploadField label={t('photo')} value={assetForm.photoUrl} onChange={(val) => setAssetForm({ ...assetForm, photoUrl: val })} full />
        </form>
      </Modal>

      <Modal
        open={formModal.type === 'collateral'}
        title="Register Collateral"
        onClose={closeFormModal}
        footer={(
          <>
            <button type="button" className="btn btn-secondary" onClick={closeFormModal}>{t('cancel')}</button>
            <button type="submit" form="collateral-modal-form" className="btn btn-primary" disabled={submittingModal}>{t('save')}</button>
          </>
        )}
      >
        <ErrorAlert error={modalError} onDismiss={() => setModalError(null)} />
        <form
          id="collateral-modal-form"
          onSubmit={(e) => {
            e.preventDefault();
            submitQueued({
              entityName: 'collateral_assets',
              endpoint: `/api/farmers/${farmer.id}/collaterals`,
              payload: {
                assetType: collateralForm.assetType,
                assetId: collateralForm.assetId,
                estimatedValue: collateralForm.estimatedValue ? Number(collateralForm.estimatedValue) : null,
                currentValue: collateralForm.currentValue ? Number(collateralForm.currentValue) : null,
                photoUrl: collateralForm.photoUrl || null,
              },
              summary: `Register ${collateralForm.assetType} collateral`,
              reset: closeFormModal,
            });
          }}
          className="form-grid"
        >
          <FormField label="Asset Type">
            <SearchableSelect
              allowEmpty={false}
              searchable={false}
              value={collateralForm.assetType}
              onChange={(val) => setCollateralForm({ ...collateralForm, assetType: val, assetId: '' })}
              placeholder="Select Asset Type"
              options={['LAND', 'LIVESTOCK', 'BEEHIVE', 'HOUSE', 'OTHER']}
            />
          </FormField>
          <FormField label="Underlying Asset">
            <SearchableSelect
              required
              value={collateralForm.assetId}
              onChange={(val) => setCollateralForm({ ...collateralForm, assetId: val })}
              placeholder="Select Asset"
              searchPlaceholder="Search asset..."
              options={availableAssetsForCollateral.map((a) => ({ value: a.id, label: a.label }))}
            />
          </FormField>
          <FormField label="Estimated Value (ETB)">
            <input className="form-input" type="number" step="0.01" value={collateralForm.estimatedValue} onChange={(e) => setCollateralForm({ ...collateralForm, estimatedValue: e.target.value })} />
          </FormField>
          <FormField label="Current Value (ETB)">
            <input className="form-input" type="number" step="0.01" value={collateralForm.currentValue} onChange={(e) => setCollateralForm({ ...collateralForm, currentValue: e.target.value })} />
          </FormField>
          <ImageUploadField label={t('photo')} value={collateralForm.photoUrl} onChange={(val) => setCollateralForm({ ...collateralForm, photoUrl: val })} full />
        </form>
      </Modal>

      <RemoveWithReasonModal
        key={removeTarget ? `${removeTarget.kind}-${removeTarget.item?.id}` : 'none'}
        target={removeTarget}
        onClose={() => setRemoveTarget(null)}
        onConfirm={handleRemoveWithReason}
      />

      <LandCropsModal
        key={landCropsModal.plot?.id || 'none'}
        state={landCropsModal}
        onClose={() => setLandCropsModal({ open: false, plot: null, crops: [], canEdit: false })}
        onRefresh={async (plot) => {
          const crops = await landApi.listCrops(plot.id);
          setLandCropsModal({ open: true, plot, crops, canEdit });
        }}
      />

      <LivestockProductsModal
        key={livestockModal.livestock?.id || 'none'}
        state={livestockModal}
        onClose={() => setLivestockModal({ open: false, livestock: null, products: [], canEdit: false })}
        onRefresh={async (l) => {
          const products = await livestockApi.listProducts(l.id);
          setLivestockModal({ open: true, livestock: l, products, canEdit });
        }}
      />

      <BeehiveHoneyModal
        key={beehiveModal.beehive?.id || 'none'}
        state={beehiveModal}
        onClose={() => setBeehiveModal({ open: false, beehive: null, honey: [], canEdit: false })}
        onRefresh={async (b) => {
          const honey = await beekeepingApi.listHoney(b.id);
          setBeehiveModal({ open: true, beehive: b, honey, canEdit });
        }}
      />

      <UpdateCollateralValueModal
        key={updateCollateralTarget?.id || 'none'}
        collateral={updateCollateralTarget}
        onClose={() => setUpdateCollateralTarget(null)}
        onSuccess={loadAll}
      />

      <CreateLivestockTypeModal
        key={livestockTypeOpen ? 'open' : 'closed'}
        open={livestockTypeOpen}
        onClose={() => setLivestockTypeOpen(false)}
        onSuccess={loadAll}
      />

      <Modal open={historyOpen} title="Collateral Value History" onClose={() => setHistoryOpen(false)}>
        <DataTable
          rows={historyRows}
          columns={[
            { key: 'oldValue', label: 'Old Value', numeric: true },
            { key: 'newValue', label: 'New Value', numeric: true },
            { key: 'reason', label: 'Reason' },
            { key: 'changeDate', label: 'Date' },
          ]}
        />
      </Modal>

      <Modal
        open={landDocsModal.open}
        title={`Land Documents — ${landDocsModal.plot?.landName || 'Plot'}`}
        onClose={() => {
          setLandDocsModal({ open: false, plot: null, docs: [] });
          setSubModalError(null);
        }}
      >
        <ErrorAlert error={subModalError} onDismiss={() => setSubModalError(null)} />
        {canEdit && landDocsModal.plot && (
          <form
            onSubmit={async (e) => {
              e.preventDefault();
              setSubModalError(null);
              if (!landDocForm.filePath.trim()) {
                setSubModalError('Please upload a document image/PDF or enter a file URL.');
                return;
              }
              try {
                const res = await queueOrSend({
                  operationType: 'CREATE',
                  entityName: 'land_documents',
                  endpoint: `/api/land-plots/${landDocsModal.plot.id}/documents`,
                  method: 'POST',
                  payload: landDocForm,
                  summary: `Add land document (${landDocForm.documentType})`,
                  allowOffline: canEdit,
                });
                if (!res.queuedOffline) {
                  const docs = await landApi.listDocuments(landDocsModal.plot.id);
                  setLandDocsModal((prev) => ({ ...prev, docs }));
                  toast.success('Land document saved.');
                }
                setLandDocForm({ documentType: 'LAND_CERTIFICATE', filePath: '' });
              } catch (err) {
                setSubModalError(err);
              }
            }}
            className="form-grid"
            style={{ marginBottom: 14 }}
          >
            <FormField label="Document Type" full>
              <input className="form-input" value={landDocForm.documentType} onChange={(e) => setLandDocForm({ ...landDocForm, documentType: e.target.value })} />
            </FormField>
            <ImageUploadField
              label="Document Image / PDF"
              accept="image/*,.pdf"
              value={landDocForm.filePath}
              onChange={(val) => setLandDocForm({ ...landDocForm, filePath: val })}
              full
            />
            <div><button type="submit" className="btn btn-primary btn-sm">+ Add Document</button></div>
          </form>
        )}
        <DataTable
          rows={landDocsModal.docs}
          columns={[
            { key: 'filePath', label: 'Preview', render: (d) => <ImageThumb src={d.filePath} alt={d.documentType || 'Doc'} /> },
            { key: 'documentType', label: 'Type' },
            { key: 'uploadedAt', label: 'Uploaded' },
          ]}
        />
      </Modal>

      <Modal
        open={assetPhotosModal.open}
        title={`Asset Photos — ${assetPhotosModal.asset?.assetName || 'Asset'}`}
        onClose={() => {
          setAssetPhotosModal({ open: false, asset: null, photos: [] });
          setSubModalError(null);
        }}
      >
        <ErrorAlert error={subModalError} onDismiss={() => setSubModalError(null)} />
        {canEdit && assetPhotosModal.asset && (
          <form
            onSubmit={async (e) => {
              e.preventDefault();
              setSubModalError(null);
              if (!assetPhotoPath.trim()) {
                setSubModalError('Please upload an asset photo or enter a file URL.');
                return;
              }
              try {
                const res = await queueOrSend({
                  operationType: 'CREATE',
                  entityName: 'asset_photos',
                  endpoint: `/api/other-assets/${assetPhotosModal.asset.id}/photos`,
                  method: 'POST',
                  payload: { photoPath: assetPhotoPath },
                  summary: 'Add asset photo',
                  allowOffline: canEdit,
                });
                if (!res.queuedOffline) {
                  const photos = await assetsApi.listPhotos(assetPhotosModal.asset.id);
                  setAssetPhotosModal((prev) => ({ ...prev, photos }));
                  toast.success('Asset photo added.');
                }
                setAssetPhotoPath('');
              } catch (err) {
                setSubModalError(err);
              }
            }}
            className="form-grid"
            style={{ marginBottom: 14 }}
          >
            <ImageUploadField
              label="Asset Photo"
              value={assetPhotoPath}
              onChange={setAssetPhotoPath}
              full
            />
            <div><button type="submit" className="btn btn-primary btn-sm">+ Add Photo</button></div>
          </form>
        )}
        <DataTable
          rows={assetPhotosModal.photos}
          columns={[
            { key: 'photoPath', label: t('photo'), render: (p) => <ImageThumb src={p.photoPath} alt="Asset" size={48} /> },
            { key: 'uploadedAt', label: 'Uploaded' },
          ]}
        />
      </Modal>
    </div>
  );
}
