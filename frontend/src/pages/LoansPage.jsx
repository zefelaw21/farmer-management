import { useCallback, useEffect, useMemo, useState } from 'react';
import { Link } from '../router';
import { bankApi, collateralApi, farmersApi, loanApi, repaymentApi } from '../services/api';
import { useAuth, useLanguage, useToast } from '../hooks/useApp';
import { ErrorAlert, FilterBar, FormField, LoadingState, PageHeader, StatusBadge } from '../components/CommonUi';
import { DataTable } from '../components/DataTable';
import { ImageThumb } from '../components/ImageField';
import { Modal } from '../components/Modal';
import { PropertyCollateralSelector } from '../components/PropertyCollateralSelector';
import { SearchableSelect } from '../components/SearchableSelect';
import { buildCollateralLocks, getPropertyKey } from '../utils/collateralUtils';
import { matchesQuery } from '../utils/filterUtils';

export function LoansPage() {
  const { officerProfile, hasRole, hasAnyRole } = useAuth();
  const { t } = useLanguage();
  const toast = useToast();

  const isBankSuper = hasRole('BANK_SUPER_OFFICER');
  const isBankOfficer = hasAnyRole('BANK_SUPER_OFFICER', 'BANK_SUB_OFFICER');

  const [loans, setLoans] = useState([]);
  const [approvedApps, setApprovedApps] = useState([]);
  const [branches, setBranches] = useState([]);
  const [statusFilter, setStatusFilter] = useState('');
  const [loanQuery, setLoanQuery] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [modalError, setModalError] = useState(null);

  const [createOpen, setCreateOpen] = useState(false);
  const [farmerProperties, setFarmerProperties] = useState([]);
  const [selectedCollateralValues, setSelectedCollateralValues] = useState({});
  const [loanForm, setLoanForm] = useState({
    applicationId: '',
    approvedAmount: '',
    interestRate: '12.0000',
    loanTermMonths: '12',
    disbursementDate: '',
  });

  const [detailLoan, setDetailLoan] = useState(null);
  const [detailLoading, setDetailLoading] = useState(false);
  const [detailTab, setDetailTab] = useState('collaterals');
  const [detailExtra, setDetailExtra] = useState({ farmer: null, application: null });
  const [loanRepayments, setLoanRepayments] = useState([]);

  const [repayLoan, setRepayLoan] = useState(null);
  const [repayForm, setRepayForm] = useState({
    receivedAtBranchId: '',
    amount: '',
    paymentMethod: 'CASH',
    referenceNumber: '',
    notes: '',
  });

  const officerBankId = officerProfile?.bankId || '';
  const [refreshTick, setRefreshTick] = useState(0);
  const load = useCallback(() => setRefreshTick((n) => n + 1), []);

  useEffect(() => {
    let active = true;
    Promise.resolve().then(async () => {
      if (!active) return;
      setLoading(true);
      setError(null);
      try {
        const [loanList, allLoans, apps, br] = await Promise.all([
          loanApi.listLoans(statusFilter ? { status: statusFilter } : {}),
          isBankOfficer ? loanApi.listLoans({}).catch(() => []) : Promise.resolve([]),
          isBankOfficer ? loanApi.listApplications({ status: 'APPROVED' }).catch(() => []) : Promise.resolve([]),
          officerBankId ? bankApi.listBranches(officerBankId).catch(() => []) : Promise.resolve([]),
        ]);
        if (!active) return;
        setLoans(loanList);
        const existingAppIds = new Set((Array.isArray(allLoans) ? allLoans : []).map((l) => l.applicationId));
        const scopedApps = (Array.isArray(apps) ? apps : [])
          .filter((a) => isBankSuper || !officerProfile?.branchId || a.branchId === officerProfile.branchId)
          .map((a) => ({ ...a, hasLoan: existingAppIds.has(a.id) }))
          .sort((a, b) => Number(a.hasLoan) - Number(b.hasLoan));
        setApprovedApps(scopedApps);
        setBranches(br);
      } catch (err) {
        if (active) setError(err);
      } finally {
        if (active) setLoading(false);
      }
    });
    return () => { active = false; };
  }, [isBankOfficer, isBankSuper, officerProfile?.branchId, officerBankId, statusFilter, refreshTick]);

  const handleSelectApprovedApp = async (applicationId) => {
    const app = approvedApps.find((a) => a.id === applicationId);
    setLoanForm((prev) => ({
      ...prev,
      applicationId,
      approvedAmount: app ? String(app.requestedAmount) : '',
    }));
    setSelectedCollateralValues({});
    if (app) {
      try {
        const assets = await collateralApi.listAllProperties(app.farmerId);
        setFarmerProperties(Array.isArray(assets) ? assets : []);
      } catch {
        setFarmerProperties([]);
      }
    } else {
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

  const handleCreateLoan = async (e) => {
    e.preventDefault();
    setModalError(null);
    try {
      await loanApi.createLoan({
        applicationId: loanForm.applicationId,
        approvedAmount: Number(loanForm.approvedAmount),
        interestRate: Number(loanForm.interestRate),
        loanTermMonths: Number(loanForm.loanTermMonths),
        disbursementDate: loanForm.disbursementDate || null,
        collaterals: buildCollateralLocks(farmerProperties, selectedCollateralValues),
      });
      toast.success('Loan created and repayment schedule generated.');
      setCreateOpen(false);
      setLoanForm({
        applicationId: '',
        approvedAmount: '',
        interestRate: '12.0000',
        loanTermMonths: '12',
        disbursementDate: '',
      });
      setFarmerProperties([]);
      setSelectedCollateralValues({});
      await load();
    } catch (err) {
      setModalError(err);
    }
  };

  const openDetails = async (loan) => {
    setError(null);
    setDetailLoan(loan);
    setDetailTab('collaterals');
    setDetailLoading(true);
    setDetailExtra({ farmer: null, application: null });
    setLoanRepayments([]);
    try {
      const [full, reps, farmer, application] = await Promise.all([
        loanApi.getLoan(loan.id),
        repaymentApi.listByLoan(loan.id),
        loan.farmerId ? farmersApi.get(loan.farmerId).catch(() => null) : Promise.resolve(null),
        loan.applicationId ? loanApi.getApplication(loan.applicationId).catch(() => null) : Promise.resolve(null),
      ]);
      setDetailLoan(full);
      setLoanRepayments(Array.isArray(reps) ? reps : []);
      setDetailExtra({ farmer, application });
    } catch (err) {
      setError(err);
    } finally {
      setDetailLoading(false);
    }
  };

  const handleRecordRepayment = async (e) => {
    e.preventDefault();
    if (!repayLoan) return;
    setModalError(null);
    try {
      const res = await repaymentApi.record({
        loanId: repayLoan.id,
        receivedAtBranchId: repayForm.receivedAtBranchId || null,
        amount: Number(repayForm.amount),
        paymentMethod: repayForm.paymentMethod || null,
        referenceNumber: repayForm.referenceNumber || null,
        notes: repayForm.notes || null,
      });
      toast.success(res.collateralReleased
        ? 'Loan fully repaid and collateral released!'
        : `Repayment recorded. Outstanding: ${res.updatedLoanOutstandingBalance}`);
      setRepayLoan(null);
      await load();
      if (detailLoan && detailLoan.id === repayLoan.id) {
        await openDetails(repayLoan);
      }
    } catch (err) {
      setModalError(err);
    }
  };

  const filteredLoans = useMemo(() => (
    loans.filter((l) => matchesQuery(l, loanQuery, ['farmerFullName', 'originatingBranchName', 'bankName', 'status']))
  ), [loans, loanQuery]);

  return (
    <div>
      <PageHeader
        className="mobile-actions-right"
        title={t('loans')}
        subtitle="Create loans from approved applications, lock FREE collaterals, inspect repayment schedules, and record repayments (including cross-branch)."
        actions={isBankOfficer && (
          <button
            type="button"
            className="btn btn-primary"
            onClick={() => {
              setModalError(null);
              setLoanForm({
                applicationId: '',
                approvedAmount: '',
                interestRate: '12.0000',
                loanTermMonths: '12',
                disbursementDate: '',
              });
              setFarmerProperties([]);
              setSelectedCollateralValues({});
              setCreateOpen(true);
            }}
          >
            + Create Loan
          </button>
        )}
      />

      <ErrorAlert error={error} onDismiss={() => setError(null)} />

      <div className="card">
        <div className="card-header" style={{ flexWrap: 'wrap', gap: 10 }}>
          <h3 className="card-title">Loans ({filteredLoans.length})</h3>
          <FilterBar
            searchValue={loanQuery}
            onSearchChange={setLoanQuery}
            searchPlaceholder="Filter farmer, branch, status..."
            hasActiveFilter={Boolean(loanQuery || statusFilter)}
            onClear={() => {
              setLoanQuery('');
              setStatusFilter('');
            }}
            selects={[
              {
                key: 'status',
                ariaLabel: 'Loan status filter',
                value: statusFilter,
                onChange: setStatusFilter,
                searchable: false,
                options: [
                  { value: '', label: t('allStatuses') },
                  { value: 'ACTIVE', label: 'ACTIVE' },
                  { value: 'PAID', label: 'PAID' },
                  { value: 'DEFAULTED', label: 'DEFAULTED' },
                ],
              },
            ]}
          />
        </div>

        <DataTable
          loading={loading}
          rows={filteredLoans}
          columns={[
            { key: 'farmerFullName', label: 'Farmer' },
            { key: 'originatingBranchName', label: 'Branch' },
            { key: 'approvedAmount', label: 'Approved', numeric: true },
            { key: 'paidAmount', label: 'Paid', numeric: true },
            { key: 'outstandingBalance', label: 'Balance', numeric: true },
            { key: 'dueDate', label: 'Due Date' },
            { key: 'status', label: t('status'), render: (l) => <StatusBadge value={l.status} /> },
            {
              key: 'actions',
              label: t('actions'),
              render: (l) => (
                <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                  <button type="button" className="btn btn-sm btn-secondary" onClick={() => openDetails(l)}>
                    View
                  </button>
                  {isBankOfficer && l.status !== 'PAID' && (
                    <button
                      type="button"
                      className="btn btn-sm btn-primary"
                      onClick={() => {
                        setModalError(null);
                        setRepayLoan(l);
                        setRepayForm({
                          receivedAtBranchId: officerProfile?.branchId || '',
                          amount: '',
                          paymentMethod: 'CASH',
                          referenceNumber: '',
                          notes: '',
                        });
                      }}
                    >
                      Repay
                    </button>
                  )}
                </div>
              ),
            },
          ]}
        />
      </div>

      <Modal
        open={createOpen}
        title="Create Loan from Approved Application"
        onClose={() => {
          setModalError(null);
          setLoanForm({
            applicationId: '',
            approvedAmount: '',
            interestRate: '12.0000',
            loanTermMonths: '12',
            disbursementDate: '',
          });
          setFarmerProperties([]);
          setSelectedCollateralValues({});
          setCreateOpen(false);
        }}
        footer={(() => {
          const selectedApp = approvedApps.find((a) => a.id === loanForm.applicationId);
          return (
            <>
              <button
                type="button"
                className="btn btn-secondary"
                onClick={() => {
                  setModalError(null);
                  setLoanForm({
                    applicationId: '',
                    approvedAmount: '',
                    interestRate: '12.0000',
                    loanTermMonths: '12',
                    disbursementDate: '',
                  });
                  setFarmerProperties([]);
                  setSelectedCollateralValues({});
                  setCreateOpen(false);
                }}
              >
                {t('cancel')}
              </button>
              <button
                type="submit"
                form="create-loan-form"
                className="btn btn-primary"
                disabled={Boolean(selectedApp?.hasLoan)}
              >
                {t('create')}
              </button>
            </>
          );
        })()}
      >
        <ErrorAlert error={modalError} onDismiss={() => setModalError(null)} />
        <form id="create-loan-form" onSubmit={handleCreateLoan} className="form-grid">
          <FormField label={`Approved Application (${approvedApps.length})`} full>
            <SearchableSelect
              required
              value={loanForm.applicationId}
              onChange={(val) => handleSelectApprovedApp(val)}
              placeholder="Select Approved Application"
              searchPlaceholder="Search farmer, branch, amount..."
              options={approvedApps.map((a) => ({
                value: a.id,
                label: `${a.farmerFullName} — ${a.requestedAmount} (${a.branchName})${a.hasLoan ? ' • Loan Created' : ''}`,
                searchText: `${a.farmerFullName} ${a.branchName} ${a.requestedAmount} ${a.hasLoan ? 'Loan Created' : ''}`,
              }))}
            />
          </FormField>
          {approvedApps.find((a) => a.id === loanForm.applicationId)?.hasLoan && (
            <div className="form-field full">
              <div className="alert alert-warning" style={{ marginBottom: 0 }}>
                A loan has already been created for this approved application. Select an application without &quot;Loan Created&quot; to disburse a new loan.
              </div>
            </div>
          )}
          <FormField label={t('approvedAmount')}>
            <input className="form-input" type="number" step="0.01" min="0.01" value={loanForm.approvedAmount} onChange={(e) => setLoanForm({ ...loanForm, approvedAmount: e.target.value })} required />
          </FormField>
          <FormField label={t('interestRate')}>
            <input className="form-input" type="number" step="0.01" min="0" value={loanForm.interestRate} onChange={(e) => setLoanForm({ ...loanForm, interestRate: e.target.value })} required />
          </FormField>
          <FormField label={t('loanTermMonths')}>
            <input className="form-input" type="number" min="1" value={loanForm.loanTermMonths} onChange={(e) => setLoanForm({ ...loanForm, loanTermMonths: e.target.value })} required />
          </FormField>
          <FormField label="Disbursement Date">
            <input className="form-input" type="date" value={loanForm.disbursementDate} onChange={(e) => setLoanForm({ ...loanForm, disbursementDate: e.target.value })} />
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
      </Modal>

      <Modal
        open={Boolean(detailLoan)}
        title={`Loan Details — ${detailLoan?.farmerFullName}`}
        onClose={() => setDetailLoan(null)}
        panelClassName="modal-wide"
        footer={(
          <>
            {isBankOfficer && detailLoan && detailLoan.status !== 'PAID' && (
              <button
                type="button"
                className="btn btn-primary"
                onClick={() => {
                  const target = detailLoan;
                  setModalError(null);
                  setRepayLoan(target);
                  setRepayForm({
                    receivedAtBranchId: officerProfile?.branchId || '',
                    amount: '',
                    paymentMethod: 'CASH',
                    referenceNumber: '',
                    notes: '',
                  });
                }}
              >
                Record Repayment
              </button>
            )}
            <button type="button" className="btn btn-secondary" onClick={() => setDetailLoan(null)}>
              {t('close')}
            </button>
          </>
        )}
      >
        {detailLoan && (
          <div style={{ display: 'grid', gap: 14 }}>
            <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', flexWrap: 'wrap', gap: 12, padding: 12, borderRadius: 12, background: 'var(--brand-50)' }}>
              <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
                <ImageThumb src={detailExtra.farmer?.profilePhoto} alt={detailLoan.farmerFullName} size={52} />
                <div>
                  <div style={{ fontWeight: 700, fontSize: 15.5 }}>{detailLoan.farmerFullName}</div>
                  <div className="muted" style={{ fontSize: 12.5 }}>
                    {detailExtra.farmer?.currentFarmerCode || detailLoan.farmerId}
                    {detailExtra.farmer?.currentKebeleName ? ` • ${detailExtra.farmer.currentKebeleName}` : ''}
                    {(detailExtra.farmer?.primaryPhone || detailExtra.farmer?.phoneNumber)
                      ? ` • ${detailExtra.farmer?.primaryPhone || detailExtra.farmer?.phoneNumber}`
                      : ''}
                  </div>
                </div>
              </div>
              {detailLoan.farmerId && (
                <Link to={`/farmers/${detailLoan.farmerId}`} className="btn btn-secondary btn-sm">
                  View Profile
                </Link>
              )}
            </div>

            <div className="bank-detail-summary" style={{ marginBottom: 0 }}>
              <div>
                <div className="kv-label">Bank</div>
                <div className="kv-value">{detailLoan.bankName || '—'}</div>
              </div>
              <div>
                <div className="kv-label">Originating Branch</div>
                <div className="kv-value">{detailLoan.originatingBranchName || '—'}</div>
              </div>
              <div>
                <div className="kv-label">{t('status')}</div>
                <div className="kv-value"><StatusBadge value={detailLoan.status} /></div>
              </div>
              <div>
                <div className="kv-label">{t('approvedAmount')}</div>
                <div className="kv-value num">{detailLoan.approvedAmount} ETB</div>
              </div>
              <div>
                <div className="kv-label">Total Payable</div>
                <div className="kv-value num">{detailLoan.totalPayable} ETB</div>
              </div>
              <div>
                <div className="kv-label">Paid Amount</div>
                <div className="kv-value num">{detailLoan.paidAmount} ETB</div>
              </div>
              <div>
                <div className="kv-label">{t('outstandingBalance')}</div>
                <div className="kv-value num">{detailLoan.outstandingBalance} ETB</div>
              </div>
              <div>
                <div className="kv-label">{t('interestRate')}</div>
                <div className="kv-value num">{detailLoan.interestRate}%</div>
              </div>
              <div>
                <div className="kv-label">{t('loanTermMonths')}</div>
                <div className="kv-value">{detailLoan.loanTermMonths} months</div>
              </div>
              <div>
                <div className="kv-label">Disbursement Date</div>
                <div className="kv-value">{detailLoan.disbursementDate || '—'}</div>
              </div>
              <div>
                <div className="kv-label">Due Date</div>
                <div className="kv-value">{detailLoan.dueDate || '—'}</div>
              </div>
              <div>
                <div className="kv-label">{t('purpose')}</div>
                <div className="kv-value">{detailExtra.application?.purpose || '—'}</div>
              </div>
            </div>

            {detailLoading ? (
              <LoadingState />
            ) : (
              <>
                <div className="bank-modal-tabs">
                  <button
                    type="button"
                    className={`btn btn-sm ${detailTab === 'collaterals' ? 'btn-primary' : 'btn-secondary'}`}
                    onClick={() => setDetailTab('collaterals')}
                  >
                    Collaterals ({detailLoan.collaterals?.length || 0})
                  </button>
                  <button
                    type="button"
                    className={`btn btn-sm ${detailTab === 'schedules' ? 'btn-primary' : 'btn-secondary'}`}
                    onClick={() => setDetailTab('schedules')}
                  >
                    Schedule ({detailLoan.schedules?.length || 0})
                  </button>
                  <button
                    type="button"
                    className={`btn btn-sm ${detailTab === 'repayments' ? 'btn-primary' : 'btn-secondary'}`}
                    onClick={() => setDetailTab('repayments')}
                  >
                    Repayments ({loanRepayments.length})
                  </button>
                </div>

                <div className={`card bank-modal-pane ${detailTab !== 'collaterals' ? 'is-hidden-mobile' : ''}`}>
                  <div className="card-header">
                    <h4 className="card-title">Collaterals ({detailLoan.collaterals?.length || 0})</h4>
                  </div>
                  <DataTable
                    rows={detailLoan.collaterals || []}
                    columns={[
                      { key: 'assetType', label: 'Type' },
                      { key: 'lockedValue', label: 'Locked Value', numeric: true },
                      { key: 'lockedQuantity', label: 'Qty', numeric: true },
                      { key: 'status', label: t('status'), render: (c) => <StatusBadge value={c.status} /> },
                      { key: 'releasedAt', label: 'Released At' },
                    ]}
                  />
                </div>

                <div className={`card bank-modal-pane ${detailTab !== 'schedules' ? 'is-hidden-mobile' : ''}`}>
                  <div className="card-header">
                    <h4 className="card-title">Repayment Schedule ({detailLoan.schedules?.length || 0})</h4>
                  </div>
                  <DataTable
                    rows={detailLoan.schedules || []}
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

                <div className={`card bank-modal-pane ${detailTab !== 'repayments' ? 'is-hidden-mobile' : ''}`}>
                  <div className="card-header">
                    <h4 className="card-title">Repayments ({loanRepayments.length})</h4>
                  </div>
                  <DataTable
                    rows={loanRepayments}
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
          </div>
        )}
      </Modal>

      <Modal
        open={Boolean(repayLoan)}
        title={`Record Repayment — ${repayLoan?.farmerFullName}`}
        onClose={() => {
          setModalError(null);
          setRepayLoan(null);
        }}
        footer={(
          <>
            <button
              type="button"
              className="btn btn-secondary"
              onClick={() => {
                setModalError(null);
                setRepayLoan(null);
              }}
            >
              {t('cancel')}
            </button>
            <button type="submit" form="repay-form" className="btn btn-primary">{t('save')}</button>
          </>
        )}
      >
        <ErrorAlert error={modalError} onDismiss={() => setModalError(null)} />
        <form id="repay-form" onSubmit={handleRecordRepayment} className="form-grid">
          <div className="form-field full">
            <div className="alert alert-info" style={{ marginBottom: 0 }}>
              Outstanding Balance: <strong>{repayLoan?.outstandingBalance}</strong> • Originating Branch: <strong>{repayLoan?.originatingBranchName}</strong>
            </div>
          </div>
          <FormField label={t('paymentAmount')}>
            <input
              className="form-input"
              type="number"
              step="0.01"
              min="0.01"
              max={repayLoan?.outstandingBalance}
              value={repayForm.amount}
              onChange={(e) => setRepayForm({ ...repayForm, amount: e.target.value })}
              required
            />
          </FormField>
          <FormField label={t('receivingBranch')}>
            <SearchableSelect
              value={repayForm.receivedAtBranchId}
              onChange={(val) => setRepayForm({ ...repayForm, receivedAtBranchId: val })}
              disabled={!isBankSuper}
              placeholder={`Assigned Branch (${officerProfile?.branchName})`}
              searchPlaceholder="Search branch..."
              options={branches.filter((b) => b.isActive).map((b) => ({
                value: b.id,
                label: b.branchName,
                searchText: `${b.branchName} ${b.branchCode || ''}`,
              }))}
            />
          </FormField>
          <FormField label={t('paymentMethod')}>
            <input className="form-input" value={repayForm.paymentMethod} onChange={(e) => setRepayForm({ ...repayForm, paymentMethod: e.target.value })} />
          </FormField>
          <FormField label={t('referenceNumber')}>
            <input className="form-input" value={repayForm.referenceNumber} onChange={(e) => setRepayForm({ ...repayForm, referenceNumber: e.target.value })} />
          </FormField>
          <FormField label={t('notes')} full>
            <input className="form-input" value={repayForm.notes} onChange={(e) => setRepayForm({ ...repayForm, notes: e.target.value })} />
          </FormField>
        </form>
      </Modal>
    </div>
  );
}
