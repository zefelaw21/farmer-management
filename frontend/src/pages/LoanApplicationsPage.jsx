import { useCallback, useEffect, useMemo, useState } from 'react';
import { Link } from '../router';
import { bankApi, collateralApi, farmersApi, loanApi, repaymentApi } from '../services/api';
import { useAuth, useLanguage, useToast } from '../hooks/useApp';
import { ErrorAlert, FilterBar, FormField, LoadingState, PageHeader, StatusBadge } from '../components/CommonUi';
import { DataTable } from '../components/DataTable';
import { SearchIcon } from '../components/Icons';
import { ImageThumb } from '../components/ImageField';
import { ConfirmDialog, Modal } from '../components/Modal';
import { PropertyCollateralSelector } from '../components/PropertyCollateralSelector';
import { SearchableSelect } from '../components/SearchableSelect';
import { buildCollateralLocks, getPropertyKey } from '../utils/collateralUtils';
import { matchesQuery } from '../utils/filterUtils';

export function LoanApplicationsPage() {
  const { officerProfile, hasRole, hasAnyRole } = useAuth();
  const { t } = useLanguage();
  const toast = useToast();

  const isBankOfficer = hasAnyRole('BANK_SUPER_OFFICER', 'BANK_SUB_OFFICER');
  const isBankSuper = hasRole('BANK_SUPER_OFFICER');

  const [applications, setApplications] = useState([]);
  const [loans, setLoans] = useState([]);
  const [branches, setBranches] = useState([]);
  const [farmers, setFarmers] = useState([]);
  const [statusFilter, setStatusFilter] = useState('');
  const [appQuery, setAppQuery] = useState('');
  const [loading, setLoading] = useState(true);
  const [searchingFarmer, setSearchingFarmer] = useState(false);
  const [error, setError] = useState(null);
  const [modalError, setModalError] = useState(null);

  const [searchCode, setSearchCode] = useState('');
  const [searchResult, setSearchResult] = useState(null);
  const [applyForm, setApplyForm] = useState({ farmerId: '', branchId: '', requestedAmount: '', purpose: '' });

  const [approveTarget, setApproveTarget] = useState(null);
  const [rejectTarget, setRejectTarget] = useState(null);
  const [rejectionReason, setRejectionReason] = useState('');
  const [applyModalOpen, setApplyModalOpen] = useState(false);
  const [expandedReasons, setExpandedReasons] = useState({});

  const [createLoanApp, setCreateLoanApp] = useState(null);
  const [farmerProperties, setFarmerProperties] = useState([]);
  const [selectedCollateralValues, setSelectedCollateralValues] = useState({});
  const [createLoanForm, setCreateLoanForm] = useState({
    approvedAmount: '',
    interestRate: '12.0000',
    loanTermMonths: '12',
    disbursementDate: '',
  });

  const [viewApp, setViewApp] = useState(null);
  const [viewLoading, setViewLoading] = useState(false);
  const [viewTab, setViewTab] = useState('collaterals');
  const [viewDetails, setViewDetails] = useState({
    farmer: null,
    farmerCollaterals: [],
    loan: null,
    repayments: [],
  });

  const officerBankId = officerProfile?.bankId || '';
  const [refreshTick, setRefreshTick] = useState(0);
  const load = useCallback(() => setRefreshTick((n) => n + 1), []);

  const filteredApplications = useMemo(() => (
    applications.filter((a) => matchesQuery(a, appQuery, ['farmerFullName', 'branchName', 'purpose', 'rejectionReason', 'status']))
  ), [applications, appQuery]);

  const loansByAppId = useMemo(
    () => Object.fromEntries((loans || []).filter((l) => l.applicationId).map((l) => [l.applicationId, l])),
    [loans],
  );

  useEffect(() => {
    let active = true;
    Promise.resolve().then(async () => {
      if (!active) return;
      setLoading(true);
      setError(null);
      try {
        const [apps, loanList, br, farmerList] = await Promise.all([
          loanApi.listApplications(statusFilter ? { status: statusFilter } : {}),
          loanApi.listLoans({}).catch(() => []),
          officerBankId ? bankApi.listBranches(officerBankId).catch(() => []) : Promise.resolve([]),
          farmersApi.list().catch(() => []),
        ]);
        if (!active) return;
        setApplications(apps);
        setLoans(Array.isArray(loanList) ? loanList : []);
        setBranches(br);
        setFarmers(Array.isArray(farmerList) ? farmerList : []);
      } catch (err) {
        if (active) setError(err);
      } finally {
        if (active) setLoading(false);
      }
    });
    return () => { active = false; };
  }, [officerBankId, statusFilter, refreshTick]);

  const farmerOptions = useMemo(() => farmers
    .filter((f) => Boolean(f.currentFarmerCode))
    .map((f) => {
      const fullName = [f.firstName, f.middleName, f.lastName].filter(Boolean).join(' ');
      const phone = f.primaryPhone ? ` • ${f.primaryPhone}` : '';
      return {
        value: f.currentFarmerCode,
        label: `${fullName} (${f.currentFarmerCode})${phone}`,
        searchText: `${fullName} ${f.currentFarmerCode || ''} ${f.primaryPhone || ''} ${f.currentKebeleName || ''}`,
      };
    }), [farmers]);

  const lookupFarmer = async (code) => {
    const trimmed = (code || '').trim();
    if (!trimmed) {
      setSearchResult(null);
      setApplyForm((prev) => ({ ...prev, farmerId: '' }));
      return;
    }
    setModalError(null);
    setSearchingFarmer(true);
    try {
      const res = await loanApi.searchFarmer(trimmed);
      let allProps = res.collaterals || [];
      if (!res.lookup?.transferred && res.lookup?.farmerProfile) {
        allProps = await collateralApi.listAllProperties(res.lookup.farmerProfile.id).catch(() => allProps);
        setApplyForm((prev) => ({
          ...prev,
          farmerId: res.lookup.farmerProfile.id,
          branchId: officerProfile?.branchId || prev.branchId,
        }));
      }
      setSearchResult({ ...res, allProperties: Array.isArray(allProps) ? allProps : [] });
    } catch (err) {
      setSearchResult(null);
      setModalError(err);
    } finally {
      setSearchingFarmer(false);
    }
  };

  const handleSearchFarmer = async (e) => {
    e.preventDefault();
    await lookupFarmer(searchCode);
  };

  const handleSubmitApp = async (e) => {
    e.preventDefault();
    setModalError(null);
    try {
      await loanApi.submitApplication({
        farmerId: applyForm.farmerId,
        branchId: applyForm.branchId || null,
        requestedAmount: Number(applyForm.requestedAmount),
        purpose: applyForm.purpose || null,
      });
      toast.success('Loan application submitted.');
      setApplyForm({ farmerId: '', branchId: officerProfile?.branchId || '', requestedAmount: '', purpose: '' });
      setSearchResult(null);
      setSearchCode('');
      setApplyModalOpen(false);
      await load();
    } catch (err) {
      setModalError(err);
    }
  };

  const handleApprove = async () => {
    if (!approveTarget) return;
    try {
      await loanApi.approveApplication(approveTarget.id);
      toast.success('Application approved.');
      setApproveTarget(null);
      await load();
    } catch (err) {
      setError(err);
      setApproveTarget(null);
    }
  };

  const handleReject = async (e) => {
    e.preventDefault();
    if (!rejectTarget) return;
    setModalError(null);
    try {
      await loanApi.rejectApplication(rejectTarget.id, rejectionReason);
      toast.success('Application rejected.');
      setRejectTarget(null);
      setRejectionReason('');
      await load();
    } catch (err) {
      setModalError(err);
    }
  };

  const openAppDetails = async (app) => {
    setViewApp(app);
    setViewTab('collaterals');
    setViewLoading(true);
    setViewDetails({ farmer: null, farmerCollaterals: [], loan: null, repayments: [] });
    try {
      const [farmer, farmerCollaterals, farmerLoans] = await Promise.all([
        farmersApi.get(app.farmerId).catch(() => null),
        collateralApi.listByFarmer(app.farmerId).catch(() => []),
        loanApi.listLoans({ farmerId: app.farmerId }).catch(() => []),
      ]);
      const matchedLoan = (Array.isArray(farmerLoans) ? farmerLoans : []).find(
        (l) => l.applicationId === app.id
      ) || null;
      let fullLoan = matchedLoan;
      let repayments = [];
      if (matchedLoan) {
        const [loanDetail, repList] = await Promise.all([
          loanApi.getLoan(matchedLoan.id).catch(() => matchedLoan),
          repaymentApi.listByLoan(matchedLoan.id).catch(() => []),
        ]);
        fullLoan = loanDetail;
        repayments = Array.isArray(repList) ? repList : [];
      }
      setViewDetails({
        farmer,
        farmerCollaterals: Array.isArray(farmerCollaterals) ? farmerCollaterals : [],
        loan: fullLoan,
        repayments,
      });
    } catch (err) {
      setError(err);
    } finally {
      setViewLoading(false);
    }
  };

  const toggleReason = (id) => {
    setExpandedReasons((prev) => ({ ...prev, [id]: !prev[id] }));
  };

  const openCreateLoanModal = async (app) => {
    setError(null);
    setModalError(null);
    setCreateLoanApp(app);
    setCreateLoanForm({
      approvedAmount: app.requestedAmount != null ? String(app.requestedAmount) : '',
      interestRate: '12.0000',
      loanTermMonths: '12',
      disbursementDate: '',
    });
    setSelectedCollateralValues({});
    setFarmerProperties([]);
    try {
      const assets = await collateralApi.listAllProperties(app.farmerId);
      setFarmerProperties(Array.isArray(assets) ? assets : []);
    } catch {
      setFarmerProperties([]);
    }
  };

  const toggleCollateralSelection = (item) => {
    const key = getPropertyKey(item);
    setSelectedCollateralValues((prev) => {
      if (Object.prototype.hasOwnProperty.call(prev, key)) {
        const next = { ...prev };
        delete next[key];
        return next;
      }
      const def = item.currentValue ?? item.estimatedValue;
      return { ...prev, [key]: def != null && Number(def) > 0 ? String(def) : '' };
    });
  };

  const handleCollateralValueChange = (key, value) => {
    setSelectedCollateralValues((prev) => ({ ...prev, [key]: value }));
  };

  const handleCreateLoanSubmit = async (e) => {
    e.preventDefault();
    if (!createLoanApp) return;
    setModalError(null);
    try {
      await loanApi.createLoan({
        applicationId: createLoanApp.id,
        approvedAmount: Number(createLoanForm.approvedAmount),
        interestRate: Number(createLoanForm.interestRate),
        loanTermMonths: Number(createLoanForm.loanTermMonths),
        disbursementDate: createLoanForm.disbursementDate || null,
        collaterals: buildCollateralLocks(farmerProperties, selectedCollateralValues),
      });
      toast.success('Loan created and repayment schedule generated.');
      setCreateLoanApp(null);
      await load();
    } catch (err) {
      setModalError(err);
    }
  };

  return (
    <div>
      <PageHeader
        className="mobile-actions-right"
        title={t('loanApplications')}
        subtitle="Search farmer by ID, verify FREE/LOCKED collateral availability, and submit or review loan applications."
        actions={(
          <button
            type="button"
            className={`btn ${isBankOfficer ? 'btn-primary' : 'btn-secondary'}`}
            onClick={() => {
              setModalError(null);
              setSearchResult(null);
              setSearchCode('');
              setApplyForm({ farmerId: '', branchId: officerProfile?.branchId || '', requestedAmount: '', purpose: '' });
              setApplyModalOpen(true);
            }}
          >
            {isBankOfficer ? '+ New Application' : 'Check Collateral'}
          </button>
        )}
      />
      <ErrorAlert error={error} onDismiss={() => setError(null)} />

      <div className="card">
        <div className="card-header" style={{ flexWrap: 'wrap', gap: 10 }}>
          <h3 className="card-title">Applications ({filteredApplications.length})</h3>
          <FilterBar
            searchValue={appQuery}
            onSearchChange={setAppQuery}
            searchPlaceholder="Filter farmer, branch, purpose..."
            hasActiveFilter={Boolean(appQuery || statusFilter)}
            onClear={() => {
              setAppQuery('');
              setStatusFilter('');
            }}
            selects={[
              {
                key: 'status',
                ariaLabel: 'Application status filter',
                value: statusFilter,
                onChange: setStatusFilter,
                searchable: false,
                options: [
                  { value: '', label: t('allStatuses') },
                  { value: 'PENDING', label: 'PENDING' },
                  { value: 'APPROVED', label: 'APPROVED' },
                  { value: 'REJECTED', label: 'REJECTED' },
                ],
              },
            ]}
          />
        </div>
        <DataTable
          loading={loading}
          rows={filteredApplications}
          columns={[
            { key: 'farmerFullName', label: 'Farmer' },
            { key: 'branchName', label: 'Branch' },
            { key: 'requestedAmount', label: t('requestedAmount'), numeric: true },
            { key: 'purpose', label: t('purpose') },
            { key: 'applicationDate', label: 'Date' },
            { key: 'status', label: t('status'), render: (a) => <StatusBadge value={a.status} /> },
            {
              key: 'rejectionReason',
              label: t('rejectionReason'),
              render: (a) => {
                const reason = a.rejectionReason;
                if (!reason) return '—';
                if (reason.length <= 24) return reason;
                const isExpanded = Boolean(expandedReasons[a.id]);
                return (
                  <div style={{ maxWidth: 210, display: 'inline-flex', alignItems: 'flex-start', gap: 4 }}>
                    <span style={{ lineHeight: 1.35 }}>
                      {isExpanded ? reason : `${reason.slice(0, 22).trimEnd()}...`}
                    </span>
                    <button
                      type="button"
                      onClick={() => toggleReason(a.id)}
                      title={isExpanded ? 'Show less' : 'Show full reason'}
                      aria-label={isExpanded ? 'Collapse rejection reason' : 'Expand rejection reason'}
                      style={{
                        display: 'inline-flex',
                        alignItems: 'center',
                        justifyContent: 'center',
                        flexShrink: 0,
                        width: 18,
                        height: 18,
                        marginTop: 1,
                        padding: 0,
                        borderRadius: 5,
                        border: '1px solid var(--border-color)',
                        background: 'var(--bg-subtle)',
                        color: 'var(--text-secondary)',
                        fontSize: 10,
                        lineHeight: 1,
                        cursor: 'pointer',
                      }}
                    >
                      {isExpanded ? '▴' : '▾'}
                    </button>
                  </div>
                );
              },
            },
            {
              key: 'actions',
              label: t('actions'),
              render: (a) => {
                const canReviewApp = isBankSuper || (
                  isBankOfficer && (!officerProfile?.branchId || a.branchId === officerProfile.branchId)
                );
                return (
                  <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                    <button type="button" className="btn btn-sm btn-secondary" onClick={() => openAppDetails(a)}>
                      View
                    </button>
                    {canReviewApp && a.status === 'PENDING' && (
                      <>
                        <button type="button" className="btn btn-sm btn-primary" onClick={() => setApproveTarget(a)}>
                          {t('approve')}
                        </button>
                        <button type="button" className="btn btn-sm btn-danger" onClick={() => setRejectTarget(a)}>
                          {t('reject')}
                        </button>
                      </>
                    )}
                    {canReviewApp && a.status === 'APPROVED' && (
                      loansByAppId[a.id]
                        ? <StatusBadge value="ACTIVE" label="Loan Created" />
                        : (
                          <button
                            type="button"
                            className="btn btn-sm btn-primary"
                            onClick={() => openCreateLoanModal(a)}
                          >
                            Create Loan
                          </button>
                        )
                    )}
                  </div>
                );
              },
            },
          ]}
        />
      </div>

      <Modal
        open={applyModalOpen}
        onClose={() => {
          setModalError(null);
          setApplyModalOpen(false);
        }}
        title={isBankOfficer ? 'New Loan Application' : 'Check Farmer Collateral'}
        footer={(
          <button type="button" className="btn btn-secondary" onClick={() => setApplyModalOpen(false)}>
            {t('close')}
          </button>
        )}
      >
        <ErrorAlert error={modalError} onDismiss={() => setModalError(null)} />
        <form onSubmit={handleSearchFarmer} style={{ display: 'flex', gap: 6, flexWrap: 'wrap', alignItems: 'center' }}>
          <div style={{ flex: '1 1 240px', minWidth: 0 }}>
            <SearchableSelect
              required
              ariaLabel="Select farmer"
              value={searchCode}
              onChange={(val) => {
                setSearchCode(val);
                if (val) {
                  lookupFarmer(val);
                } else {
                  setSearchResult(null);
                  setApplyForm((prev) => ({ ...prev, farmerId: '' }));
                }
              }}
              placeholder="Select Farmer..."
              searchPlaceholder="Search farmer by name, phone, or ID..."
              options={farmerOptions}
            />
          </div>
          <button
            type="submit"
            className="btn search-icon-btn"
            disabled={!searchCode || searchingFarmer}
            aria-label={t('search')}
            title={t('search')}
          >
            {searchingFarmer ? <span className="spinner search-btn-spinner" /> : <SearchIcon size={17} />}
          </button>
        </form>

        {searchResult && (
          <div style={{ marginTop: 14 }}>
            {searchResult.lookup?.transferred ? (
              <div className="alert alert-warning" style={{ marginBottom: 0 }}>
                <span>{searchResult.lookup.message}</span>
                <StatusBadge value="TRANSFERRED" />
              </div>
            ) : (
              searchResult.lookup?.farmerProfile && (
                <div style={{ display: 'grid', gap: 14 }}>
                  <div style={{ padding: 12, borderRadius: 12, background: 'var(--brand-50)', display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 12 }}>
                    <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
                      <ImageThumb src={searchResult.lookup.farmerProfile.profilePhoto} alt={searchResult.lookup.farmerProfile.firstName} size={48} />
                      <div>
                        <div style={{ fontWeight: 700, fontSize: 15.5 }}>
                          {searchResult.lookup.farmerProfile.firstName} {searchResult.lookup.farmerProfile.lastName || ''}
                        </div>
                        <div style={{ fontSize: 12.5, color: 'var(--text-secondary)' }}>
                          {searchResult.lookup.farmerProfile.currentFarmerCode} • {searchResult.lookup.farmerProfile.currentKebeleName}
                        </div>
                      </div>
                    </div>
                    <Link to={`/farmers/${searchResult.lookup.farmerProfile.id}`} className="btn btn-secondary btn-sm">
                      View Permitted Profile
                    </Link>
                  </div>

                  <DataTable
                    rowKey={(r) => r.collateralAssetId || r.sourceAssetId}
                    rows={searchResult.allProperties || searchResult.collaterals || []}
                    emptyMessage="No property or collateral assets registered for this farmer."
                    columns={[
                      { key: 'photoUrl', label: t('photo'), render: (c) => <ImageThumb src={c.photoUrl} alt={c.label || c.assetType} /> },
                      { key: 'assetType', label: 'Property Type', render: (c) => <StatusBadge value={c.assetType} /> },
                      { key: 'label', label: 'Property Details', render: (c) => c.label || c.assetType },
                      { key: 'currentValue', label: 'Value (ETB)', numeric: true, render: (c) => c.currentValue ?? c.estimatedValue ?? '—' },
                      { key: 'status', label: 'Collateral Status', render: (c) => <StatusBadge value={c.status} /> },
                    ]}
                  />

                  {isBankOfficer && (
                    <form onSubmit={handleSubmitApp} className="form-grid" style={{ paddingTop: 12, borderTop: '1px solid var(--border-color)' }}>
                      <FormField label={t('requestedAmount')}>
                        <input
                          className="form-input"
                          type="number"
                          step="0.01"
                          min="0.01"
                          value={applyForm.requestedAmount}
                          onChange={(e) => setApplyForm({ ...applyForm, requestedAmount: e.target.value })}
                          required
                        />
                      </FormField>
                      {isBankSuper && branches.length > 0 && (
                        <FormField label="Branch">
                          <SearchableSelect
                            value={applyForm.branchId}
                            onChange={(val) => setApplyForm({ ...applyForm, branchId: val })}
                            placeholder={`Default (${officerProfile?.branchName})`}
                            searchPlaceholder="Search branch..."
                            options={branches.filter((b) => b.isActive).map((b) => ({
                              value: b.id,
                              label: b.branchName,
                              searchText: `${b.branchName} ${b.branchCode || ''}`,
                            }))}
                          />
                        </FormField>
                      )}
                      <FormField label={t('purpose')} full>
                        <input
                          className="form-input"
                          value={applyForm.purpose}
                          onChange={(e) => setApplyForm({ ...applyForm, purpose: e.target.value })}
                        />
                      </FormField>
                      <div>
                        <button type="submit" className="btn btn-primary">Submit Loan Application</button>
                      </div>
                    </form>
                  )}
                </div>
              )
            )}
          </div>
        )}
      </Modal>

      <Modal
        open={Boolean(createLoanApp)}
        onClose={() => {
          setModalError(null);
          setCreateLoanApp(null);
        }}
        title={createLoanApp ? `Create Loan — ${createLoanApp.farmerFullName}` : 'Create Loan from Approved Application'}
        footer={(
          <>
            <button type="button" className="btn btn-secondary" onClick={() => setCreateLoanApp(null)}>{t('cancel')}</button>
            <button type="submit" form="create-loan-app-form" className="btn btn-primary">{t('create')}</button>
          </>
        )}
      >
        {createLoanApp && (
          <form id="create-loan-app-form" onSubmit={handleCreateLoanSubmit} className="form-grid">
            <div className="form-field full">
              <ErrorAlert error={modalError} onDismiss={() => setModalError(null)} />
            </div>
            <div className="form-field full">
              <div className="bank-detail-summary" style={{ marginBottom: 0 }}>
                <div>
                  <div className="kv-label">Farmer</div>
                  <div className="kv-value">{createLoanApp.farmerFullName}</div>
                </div>
                <div>
                  <div className="kv-label">Branch</div>
                  <div className="kv-value">{createLoanApp.branchName || '—'}</div>
                </div>
                <div>
                  <div className="kv-label">{t('requestedAmount')}</div>
                  <div className="kv-value num">{createLoanApp.requestedAmount} ETB</div>
                </div>
                <div>
                  <div className="kv-label">{t('purpose')}</div>
                  <div className="kv-value">{createLoanApp.purpose || '—'}</div>
                </div>
              </div>
            </div>
            <FormField label={t('approvedAmount')}>
              <input
                className="form-input"
                type="number"
                step="0.01"
                min="0.01"
                value={createLoanForm.approvedAmount}
                onChange={(e) => setCreateLoanForm({ ...createLoanForm, approvedAmount: e.target.value })}
                required
              />
            </FormField>
            <FormField label={t('interestRate')}>
              <input
                className="form-input"
                type="number"
                step="0.01"
                min="0"
                value={createLoanForm.interestRate}
                onChange={(e) => setCreateLoanForm({ ...createLoanForm, interestRate: e.target.value })}
                required
              />
            </FormField>
            <FormField label={t('loanTermMonths')}>
              <input
                className="form-input"
                type="number"
                min="1"
                value={createLoanForm.loanTermMonths}
                onChange={(e) => setCreateLoanForm({ ...createLoanForm, loanTermMonths: e.target.value })}
                required
              />
            </FormField>
            <FormField label="Disbursement Date">
              <input
                className="form-input"
                type="date"
                value={createLoanForm.disbursementDate}
                onChange={(e) => setCreateLoanForm({ ...createLoanForm, disbursementDate: e.target.value })}
              />
            </FormField>
            <FormField label={`Farmer Properties & Collaterals (${farmerProperties.filter((p) => p.status !== 'LOCKED').length} free / ${farmerProperties.length} total)`} full>
              <PropertyCollateralSelector
                properties={farmerProperties}
                selectedValues={selectedCollateralValues}
                onToggle={toggleCollateralSelection}
                onValueChange={handleCollateralValueChange}
              />
            </FormField>
          </form>
        )}
      </Modal>

      <Modal
        open={Boolean(viewApp)}
        onClose={() => setViewApp(null)}
        title={viewApp ? `Loan Application — ${viewApp.farmerFullName}` : 'Loan Details'}
        panelClassName="modal-wide"
        footer={(
          <button type="button" className="btn btn-secondary" onClick={() => setViewApp(null)}>
            {t('close')}
          </button>
        )}
      >
        {viewApp && (
          <div style={{ display: 'grid', gap: 14 }}>
            <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', flexWrap: 'wrap', gap: 12, padding: 12, borderRadius: 12, background: 'var(--brand-50)' }}>
              <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
                <ImageThumb src={viewDetails.farmer?.profilePhoto} alt={viewApp.farmerFullName} size={52} />
                <div>
                  <div style={{ fontWeight: 700, fontSize: 15.5 }}>{viewApp.farmerFullName}</div>
                  <div className="muted" style={{ fontSize: 12.5 }}>
                    {viewDetails.farmer?.currentFarmerCode || viewApp.farmerId}
                    {viewDetails.farmer?.currentKebeleName ? ` • ${viewDetails.farmer.currentKebeleName}` : ''}
                    {(viewDetails.farmer?.primaryPhone || viewDetails.farmer?.phoneNumber)
                      ? ` • ${viewDetails.farmer?.primaryPhone || viewDetails.farmer?.phoneNumber}`
                      : ''}
                  </div>
                </div>
              </div>
              <Link to={`/farmers/${viewApp.farmerId}`} className="btn btn-secondary btn-sm">
                View Profile
              </Link>
            </div>

            <div>
              <h4 style={{ margin: '0 0 8px' }}>Application Information</h4>
              <div className="bank-detail-summary" style={{ marginBottom: 0 }}>
                <div>
                  <div className="kv-label">Bank</div>
                  <div className="kv-value">{viewApp.bankName || '—'}</div>
                </div>
                <div>
                  <div className="kv-label">Branch</div>
                  <div className="kv-value">{viewApp.branchName || '—'}</div>
                </div>
                <div>
                  <div className="kv-label">{t('requestedAmount')}</div>
                  <div className="kv-value num">{viewApp.requestedAmount ?? '—'} ETB</div>
                </div>
                <div>
                  <div className="kv-label">Application Date</div>
                  <div className="kv-value">{viewApp.applicationDate || '—'}</div>
                </div>
                <div>
                  <div className="kv-label">{t('status')}</div>
                  <div className="kv-value"><StatusBadge value={viewApp.status} /></div>
                </div>
                <div>
                  <div className="kv-label">Reviewed At</div>
                  <div className="kv-value">
                    {viewApp.reviewedAt ? String(viewApp.reviewedAt).replace('T', ' ').slice(0, 16) : '—'}
                  </div>
                </div>
                <div style={{ gridColumn: viewApp.rejectionReason ? undefined : '1 / -1' }}>
                  <div className="kv-label">{t('purpose')}</div>
                  <div className="kv-value">{viewApp.purpose || '—'}</div>
                </div>
                {viewApp.rejectionReason && (
                  <div>
                    <div className="kv-label">{t('rejectionReason')}</div>
                    <div className="kv-value">{viewApp.rejectionReason}</div>
                  </div>
                )}
              </div>
            </div>

            {viewLoading ? (
              <LoadingState />
            ) : (
              <>
                <div>
                  <h4 style={{ margin: '0 0 8px' }}>Disbursed Loan Information</h4>
                  {viewDetails.loan ? (
                    <div className="bank-detail-summary" style={{ marginBottom: 0 }}>
                      <div>
                        <div className="kv-label">Loan Status</div>
                        <div className="kv-value"><StatusBadge value={viewDetails.loan.status} /></div>
                      </div>
                      <div>
                        <div className="kv-label">{t('approvedAmount')}</div>
                        <div className="kv-value num">{viewDetails.loan.approvedAmount} ETB</div>
                      </div>
                      <div>
                        <div className="kv-label">{t('interestRate')}</div>
                        <div className="kv-value num">{viewDetails.loan.interestRate}%</div>
                      </div>
                      <div>
                        <div className="kv-label">{t('loanTermMonths')}</div>
                        <div className="kv-value">{viewDetails.loan.loanTermMonths} months</div>
                      </div>
                      <div>
                        <div className="kv-label">Disbursement Date</div>
                        <div className="kv-value">{viewDetails.loan.disbursementDate || '—'}</div>
                      </div>
                      <div>
                        <div className="kv-label">Due Date</div>
                        <div className="kv-value">{viewDetails.loan.dueDate || '—'}</div>
                      </div>
                      <div>
                        <div className="kv-label">Total Payable</div>
                        <div className="kv-value num">{viewDetails.loan.totalPayable} ETB</div>
                      </div>
                      <div>
                        <div className="kv-label">Paid Amount</div>
                        <div className="kv-value num">{viewDetails.loan.paidAmount} ETB</div>
                      </div>
                      <div>
                        <div className="kv-label">{t('outstandingBalance')}</div>
                        <div className="kv-value num">{viewDetails.loan.outstandingBalance} ETB</div>
                      </div>
                      <div>
                        <div className="kv-label">Originating Branch</div>
                        <div className="kv-value">{viewDetails.loan.originatingBranchName || '—'}</div>
                      </div>
                    </div>
                  ) : (
                    <div className="alert alert-info" style={{ marginBottom: 0 }}>
                      <span>
                        {viewApp.status === 'APPROVED'
                          ? 'Application is approved, but a loan has not been disbursed/created yet.'
                          : viewApp.status === 'REJECTED'
                            ? 'No loan was created because this application was rejected.'
                            : 'No loan has been created yet (application is pending review).'}
                      </span>
                    </div>
                  )}
                </div>

                <div className="bank-modal-tabs">
                  <button
                    type="button"
                    className={`btn btn-sm ${viewTab === 'collaterals' ? 'btn-primary' : 'btn-secondary'}`}
                    onClick={() => setViewTab('collaterals')}
                  >
                    Collaterals ({(viewDetails.loan?.collaterals?.length || viewDetails.farmerCollaterals.length)})
                  </button>
                  {viewDetails.loan && (
                    <>
                      <button
                        type="button"
                        className={`btn btn-sm ${viewTab === 'schedules' ? 'btn-primary' : 'btn-secondary'}`}
                        onClick={() => setViewTab('schedules')}
                      >
                        Schedule ({viewDetails.loan.schedules?.length || 0})
                      </button>
                      <button
                        type="button"
                        className={`btn btn-sm ${viewTab === 'repayments' ? 'btn-primary' : 'btn-secondary'}`}
                        onClick={() => setViewTab('repayments')}
                      >
                        Repayments ({viewDetails.repayments.length})
                      </button>
                    </>
                  )}
                </div>

                <div className={`card bank-modal-pane ${viewTab !== 'collaterals' ? 'is-hidden-mobile' : ''}`}>
                  <div className="card-header">
                    <h4 className="card-title">
                      {viewDetails.loan?.collaterals?.length
                        ? `Loan Locked Collaterals (${viewDetails.loan.collaterals.length})`
                        : `Farmer Collaterals (${viewDetails.farmerCollaterals.length})`}
                    </h4>
                  </div>
                  {viewDetails.loan?.collaterals?.length ? (
                    <DataTable
                      rows={viewDetails.loan.collaterals}
                      columns={[
                        { key: 'assetType', label: 'Asset Type' },
                        { key: 'lockedValue', label: 'Locked Value', numeric: true },
                        { key: 'lockedQuantity', label: 'Qty', numeric: true },
                        { key: 'status', label: t('status'), render: (c) => <StatusBadge value={c.status} /> },
                        { key: 'releasedAt', label: 'Released At' },
                      ]}
                    />
                  ) : (
                    <DataTable
                      rows={viewDetails.farmerCollaterals}
                      emptyMessage="No collateral assets registered for this farmer."
                      columns={[
                        { key: 'photoUrl', label: t('photo'), render: (c) => <ImageThumb src={c.photoUrl} alt={c.assetType} /> },
                        { key: 'assetType', label: 'Asset Type' },
                        { key: 'estimatedValue', label: 'Estimated Value', numeric: true },
                        { key: 'currentValue', label: 'Current Value', numeric: true },
                        { key: 'status', label: t('status'), render: (c) => <StatusBadge value={c.status} /> },
                      ]}
                    />
                  )}
                </div>

                {viewDetails.loan && (
                  <>
                    <div className={`card bank-modal-pane ${viewTab !== 'schedules' ? 'is-hidden-mobile' : ''}`}>
                      <div className="card-header">
                        <h4 className="card-title">Repayment Schedule ({viewDetails.loan.schedules?.length || 0})</h4>
                      </div>
                      <DataTable
                        rows={viewDetails.loan.schedules || []}
                        columns={[
                          { key: 'installmentNumber', label: '#', numeric: true },
                          { key: 'dueDate', label: 'Due Date' },
                          { key: 'principalAmount', label: 'Principal', numeric: true },
                          { key: 'interestAmount', label: 'Interest', numeric: true },
                          { key: 'totalAmount', label: 'Total', numeric: true },
                          { key: 'paidAmount', label: 'Paid', numeric: true },
                          { key: 'status', label: t('status'), render: (s) => <StatusBadge value={s.status} /> },
                        ]}
                      />
                    </div>

                    <div className={`card bank-modal-pane ${viewTab !== 'repayments' ? 'is-hidden-mobile' : ''}`}>
                      <div className="card-header">
                        <h4 className="card-title">Repayment History ({viewDetails.repayments.length})</h4>
                      </div>
                      <DataTable
                        rows={viewDetails.repayments}
                        columns={[
                          { key: 'paymentDate', label: 'Date' },
                          { key: 'receivedAtBranchName', label: 'Branch' },
                          { key: 'amount', label: 'Amount', numeric: true },
                          { key: 'paymentMethod', label: 'Method' },
                          { key: 'crossBranchRepayment', label: 'Cross-Branch', render: (r) => <StatusBadge value={r.crossBranchRepayment ? 'TRUE' : 'FALSE'} label={r.crossBranchRepayment ? 'Yes' : 'No'} /> },
                          { key: 'referenceNumber', label: 'Reference' },
                        ]}
                      />
                    </div>
                  </>
                )}
              </>
            )}
          </div>
        )}
      </Modal>

      <ConfirmDialog
        open={Boolean(approveTarget)}
        title="Approve Loan Application"
        message={`Approve loan application for ${approveTarget?.farmerFullName} (${approveTarget?.requestedAmount})?`}
        onConfirm={handleApprove}
        onCancel={() => setApproveTarget(null)}
      />

      <Modal
        open={Boolean(rejectTarget)}
        title="Reject Loan Application"
        onClose={() => {
          setModalError(null);
          setRejectionReason('');
          setRejectTarget(null);
        }}
        footer={(
          <>
            <button
              type="button"
              className="btn btn-secondary"
              onClick={() => {
                setModalError(null);
                setRejectionReason('');
                setRejectTarget(null);
              }}
            >
              {t('cancel')}
            </button>
            <button type="submit" form="reject-app-form" className="btn btn-danger">{t('reject')}</button>
          </>
        )}
      >
        <ErrorAlert error={modalError} onDismiss={() => setModalError(null)} />
        <form id="reject-app-form" onSubmit={handleReject}>
          <FormField label={t('rejectionReason')}>
            <textarea
              className="form-textarea"
              rows={3}
              value={rejectionReason}
              onChange={(e) => setRejectionReason(e.target.value)}
              required
            />
          </FormField>
        </form>
      </Modal>
    </div>
  );
}
