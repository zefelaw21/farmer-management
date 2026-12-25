import { useCallback, useEffect, useMemo, useState } from 'react';
import { Link } from '../router';
import { bankApi, usersApi } from '../services/api';
import { useAuth, useLanguage, useToast } from '../hooks/useApp';
import { ErrorAlert, FilterBar, FormField, PageHeader, StatusBadge } from '../components/CommonUi';
import { DataTable } from '../components/DataTable';
import { ImageThumb } from '../components/ImageField';
import { Modal } from '../components/Modal';
import { SearchableSelect } from '../components/SearchableSelect';
import { matchesQuery } from '../utils/filterUtils';

export function BanksPage() {
  const { user, officerProfile, hasRole, hasAnyRole } = useAuth();
  const { t } = useLanguage();
  const toast = useToast();

  const isSuperAdmin = hasRole('SUPER_ADMIN');
  const canManageBank = hasAnyRole('SUPER_ADMIN', 'BANK_SUPER_OFFICER');
  const allowedOfficerType = isSuperAdmin ? 'SUPER_OFFICER' : 'SUB_OFFICER';

  const [banks, setBanks] = useState([]);
  const [selectedBankId, setSelectedBankId] = useState('');
  const [branches, setBranches] = useState([]);
  const [officers, setOfficers] = useState([]);
  const [candidateUsers, setCandidateUsers] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [modalError, setModalError] = useState(null);
  const [editingBank, setEditingBank] = useState(null);
  const [editingBranch, setEditingBranch] = useState(null);
  const [bankQuery, setBankQuery] = useState('');
  const [bankStatusFilter, setBankStatusFilter] = useState('');
  const [branchQuery, setBranchQuery] = useState('');
  const [officerQuery, setOfficerQuery] = useState('');
  const [usersById, setUsersById] = useState({});
  const [bankViewOpen, setBankViewOpen] = useState(false);
  const [bankModalTab, setBankModalTab] = useState('branches');
  const [viewBranch, setViewBranch] = useState(null);
  const [viewOfficer, setViewOfficer] = useState(null);

  const [bankModal, setBankModal] = useState(false);
  const [branchModal, setBranchModal] = useState(false);
  const [officerModal, setOfficerModal] = useState(false);

  const [bankForm, setBankForm] = useState({ bankName: '', bankCode: '', address: '', phoneNumber: '' });
  const [branchForm, setBranchForm] = useState({ branchName: '', branchCode: '', address: '', phoneNumber: '' });
  const [officerForm, setOfficerForm] = useState({ userId: '', branchId: '' });

  const [banksTick, setBanksTick] = useState(0);
  const [detailsTick, setDetailsTick] = useState(0);
  const [detailsLoading, setDetailsLoading] = useState(false);
  const loadBanks = useCallback(() => setBanksTick((n) => n + 1), []);
  const loadBankDetails = useCallback(() => setDetailsTick((n) => n + 1), []);

  const filteredBanks = useMemo(() => banks.filter((b) => {
    if (bankStatusFilter === 'ACTIVE' && !b.isActive) return false;
    if (bankStatusFilter === 'INACTIVE' && b.isActive) return false;
    return matchesQuery(b, bankQuery, ['bankName', 'bankCode', 'phoneNumber', 'address']);
  }), [banks, bankStatusFilter, bankQuery]);

  const filteredBranches = useMemo(() => (
    branches.filter((br) => matchesQuery(br, branchQuery, ['branchName', 'branchCode', 'phoneNumber', 'address']))
  ), [branches, branchQuery]);

  const filteredOfficers = useMemo(() => (
    officers.filter((o) => matchesQuery(o, officerQuery, ['fullName', 'username', 'branchName', 'officerType']))
  ), [officers, officerQuery]);

  useEffect(() => {
    let active = true;
    Promise.resolve().then(async () => {
      if (!active) return;
      setLoading(true);
      setError(null);
      try {
        const list = await bankApi.listBanks();
        if (!active) return;
        setBanks(list);
        setSelectedBankId((prev) => prev || (list[0]?.id ?? ''));
        if (isSuperAdmin) {
          const usersList = await usersApi.list().catch(() => []);
          if (active) {
            const map = {};
            (Array.isArray(usersList) ? usersList : []).forEach((u) => {
              map[u.id] = u;
            });
            setUsersById(map);
          }
        }
      } catch (err) {
        if (active) setError(err);
      } finally {
        if (active) setLoading(false);
      }
    });
    return () => { active = false; };
  }, [isSuperAdmin, banksTick]);

  useEffect(() => {
    if (!selectedBankId) return undefined;
    let active = true;
    Promise.resolve().then(async () => {
      if (!active) return;
      setDetailsLoading(true);
      try {
        const [br, off, candidates] = await Promise.all([
          bankApi.listBranches(selectedBankId),
          bankApi.listOfficers(selectedBankId),
          canManageBank ? bankApi.listAvailableCandidates().catch(() => []) : Promise.resolve([]),
        ]);
        if (!active) return;
        setBranches(br);
        setOfficers(off);
        if (canManageBank) setCandidateUsers(candidates);
      } catch (err) {
        if (active) setError(err);
      } finally {
        if (active) setDetailsLoading(false);
      }
    });
    return () => { active = false; };
  }, [selectedBankId, detailsTick, canManageBank]);

  const handleCreateBank = async (e) => {
    e.preventDefault();
    setModalError(null);
    try {
      if (editingBank) {
        await bankApi.updateBank(editingBank.id, bankForm);
        toast.success('Bank updated.');
      } else {
        const created = await bankApi.createBank(bankForm);
        toast.success('Bank registered.');
        setSelectedBankId(created.id);
      }
      setBankModal(false);
      setEditingBank(null);
      setBankForm({ bankName: '', bankCode: '', address: '', phoneNumber: '' });
      await loadBanks();
    } catch (err) {
      setModalError(err);
    }
  };

  const handleCreateBranch = async (e) => {
    e.preventDefault();
    setModalError(null);
    try {
      if (editingBranch) {
        await bankApi.updateBranch(editingBranch.id, branchForm);
        toast.success('Branch updated.');
      } else {
        await bankApi.createBranch(selectedBankId, branchForm);
        toast.success('Branch registered.');
      }
      setBranchModal(false);
      setEditingBranch(null);
      setBranchForm({ branchName: '', branchCode: '', address: '', phoneNumber: '' });
      await loadBankDetails();
    } catch (err) {
      setModalError(err);
    }
  };

  const handleAssignOfficer = async (e) => {
    e.preventDefault();
    setModalError(null);
    try {
      await bankApi.assignOfficer({
        userId: officerForm.userId,
        bankId: selectedBankId,
        branchId: officerForm.branchId,
        officerType: allowedOfficerType,
      });
      toast.success(isSuperAdmin ? 'Bank Super Officer assigned.' : 'Bank Sub-Officer assigned to branch.');
      setOfficerModal(false);
      setOfficerForm({ userId: '', branchId: '' });
      await loadBankDetails();
    } catch (err) {
      setModalError(err);
    }
  };

  const selectedBank = useMemo(
    () => banks.find((b) => b.id === selectedBankId) || null,
    [banks, selectedBankId]
  );

  const availableBranchesForAssignment = useMemo(() => {
    const activeBranches = branches.filter((b) => b.isActive);
    if (isSuperAdmin) return activeBranches;
    const occupiedBranchIds = new Set(
      officers
        .filter((o) => o.isActive && o.officerType === 'SUB_OFFICER' && o.branchId)
        .map((o) => o.branchId),
    );
    return activeBranches.filter((b) => !occupiedBranchIds.has(b.id));
  }, [branches, officers, isSuperAdmin]);

  const openBankView = (bank) => {
    setSelectedBankId(bank.id);
    setBankModalTab('branches');
    setBankViewOpen(true);
  };

  const renderBranchActions = (br) => {
    const isOwnBranch = !isSuperAdmin && officerProfile?.branchId === br.id;
    return (
      <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
        <button
          type="button"
          className="btn btn-sm btn-secondary"
          onClick={() => setViewBranch(br)}
        >
          View
        </button>
        {canManageBank && (
          <>
            <button
              type="button"
              className="btn btn-sm btn-secondary"
              onClick={() => {
                setModalError(null);
                setEditingBranch(br);
                setBranchForm({
                  branchName: br.branchName || '',
                  branchCode: br.branchCode || '',
                  address: br.address || '',
                  phoneNumber: br.phoneNumber || '',
                });
                setBranchModal(true);
              }}
            >
              {t('edit')}
            </button>
            {!isOwnBranch && (
              <button
                type="button"
                className="btn btn-sm btn-secondary"
                onClick={async () => {
                  try {
                    await bankApi.updateBranchStatus(br.id, !br.isActive);
                    await loadBankDetails();
                  } catch (err) {
                    setError(err);
                  }
                }}
              >
                {br.isActive ? t('deactivate') : t('activate')}
              </button>
            )}
          </>
        )}
      </div>
    );
  };

  const renderOfficerActions = (o) => {
    const isSelf = o.userId === user?.userId;
    const isProtectedOfficer = !isSuperAdmin && (isSelf || o.officerType === 'SUPER_OFFICER');
    return (
      <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap', alignItems: 'center' }}>
        <button
          type="button"
          className="btn btn-sm btn-secondary"
          onClick={() => setViewOfficer(o)}
        >
          View
        </button>
        {isProtectedOfficer && isSelf && (
          <Link to="/security" className="btn btn-sm btn-primary">
            {t('editProfile')}
          </Link>
        )}
        {canManageBank && !isProtectedOfficer && (
          <button
            type="button"
            className="btn btn-sm btn-secondary"
            onClick={async () => {
              try {
                await bankApi.updateOfficerStatus(o.id, !o.isActive);
                await loadBankDetails();
              } catch (err) {
                setError(err);
              }
            }}
          >
            {o.isActive ? t('deactivate') : t('activate')}
          </button>
        )}
      </div>
    );
  };

  return (
    <div>
      <PageHeader
        className="mobile-actions-right"
        title={t('banks')}
        subtitle="Manage registered banks, branches, and bank officer profiles."
        actions={(
          <div className="market-header-actions">
            {isSuperAdmin && (
              <button
                type="button"
                className="btn btn-primary btn-sm"
                onClick={() => {
                  setModalError(null);
                  setEditingBank(null);
                  setBankForm({ bankName: '', bankCode: '', address: '', phoneNumber: '' });
                  setBankModal(true);
                }}
              >
                + Register Bank
              </button>
            )}
            {canManageBank && selectedBankId && (
              <button
                type="button"
                className="btn btn-secondary btn-sm"
                onClick={() => {
                  setModalError(null);
                  setOfficerForm({ userId: '', branchId: '' });
                  setOfficerModal(true);
                }}
              >
                {isSuperAdmin ? '+ Assign Super Officer' : '+ Assign Sub-Officer'}
              </button>
            )}
          </div>
        )}
      />

      <ErrorAlert error={error} onDismiss={() => setError(null)} />

      {isSuperAdmin ? (
        <div className="card" style={{ marginBottom: 18 }}>
          <div className="card-header" style={{ flexWrap: 'wrap', gap: 10 }}>
            <h3 className="card-title">Banks ({filteredBanks.length})</h3>
            <FilterBar
              searchValue={bankQuery}
              onSearchChange={setBankQuery}
              searchPlaceholder="Filter bank name, code..."
              hasActiveFilter={Boolean(bankQuery || bankStatusFilter)}
              onClear={() => {
                setBankQuery('');
                setBankStatusFilter('');
              }}
              selects={[
                {
                  key: 'bankStatus',
                  ariaLabel: 'Bank status filter',
                  value: bankStatusFilter,
                  onChange: setBankStatusFilter,
                  searchable: false,
                  options: [
                    { value: '', label: t('allStatuses') },
                    { value: 'ACTIVE', label: t('active') },
                    { value: 'INACTIVE', label: t('inactive') },
                  ],
                },
              ]}
            />
          </div>
          <DataTable
            loading={loading}
            rows={filteredBanks}
            columns={[
              { key: 'bankName', label: 'Bank Name' },
              { key: 'bankCode', label: 'Code' },
              { key: 'phoneNumber', label: t('phoneNumber') },
              {
                key: 'isActive',
                label: t('status'),
                render: (b) => <StatusBadge value={b.isActive ? 'ACTIVE' : 'INACTIVE'} label={b.isActive ? t('active') : t('inactive')} />,
              },
              {
                key: 'actions',
                label: t('actions'),
                render: (b) => (
                  <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                    <button
                      type="button"
                      className={`btn btn-sm ${bankViewOpen && selectedBankId === b.id ? 'btn-primary' : 'btn-secondary'}`}
                      onClick={() => openBankView(b)}
                    >
                      View
                    </button>
                    <button
                      type="button"
                      className="btn btn-sm btn-secondary"
                      onClick={() => {
                        setModalError(null);
                        setEditingBank(b);
                        setBankForm({
                          bankName: b.bankName || '',
                          bankCode: b.bankCode || '',
                          address: b.address || '',
                          phoneNumber: b.phoneNumber || '',
                        });
                        setBankModal(true);
                      }}
                    >
                      {t('edit')}
                    </button>
                    <button
                      type="button"
                      className="btn btn-sm btn-secondary"
                      onClick={async () => {
                        try {
                          await bankApi.updateBankStatus(b.id, !b.isActive);
                          await loadBanks();
                        } catch (err) {
                          setError(err);
                        }
                      }}
                    >
                      {b.isActive ? t('deactivate') : t('activate')}
                    </button>
                  </div>
                ),
              },
            ]}
          />
        </div>
      ) : (
        <div style={{ display: 'grid', gap: 16 }}>
          {selectedBank && (
            <div className="card">
              <div className="card-header" style={{ flexWrap: 'wrap', gap: 8 }}>
                <h3 className="card-title">{selectedBank.bankName} ({selectedBank.bankCode})</h3>
                <StatusBadge value={selectedBank.isActive ? 'ACTIVE' : 'INACTIVE'} label={selectedBank.isActive ? t('active') : t('inactive')} />
              </div>
              <div className="bank-detail-summary" style={{ marginBottom: 0 }}>
                <div>
                  <div className="kv-label">Bank Code</div>
                  <div className="kv-value">{selectedBank.bankCode || '—'}</div>
                </div>
                <div>
                  <div className="kv-label">{t('phoneNumber')}</div>
                  <div className="kv-value">{selectedBank.phoneNumber || '—'}</div>
                </div>
                <div style={{ gridColumn: '1 / -1' }}>
                  <div className="kv-label">Address</div>
                  <div className="kv-value">{selectedBank.address || '—'}</div>
                </div>
              </div>
            </div>
          )}

          <div className="bank-modal-tabs">
            <button
              type="button"
              className={`btn btn-sm ${bankModalTab === 'branches' ? 'btn-primary' : 'btn-secondary'}`}
              onClick={() => setBankModalTab('branches')}
            >
              Branches ({filteredBranches.length})
            </button>
            <button
              type="button"
              className={`btn btn-sm ${bankModalTab === 'officers' ? 'btn-primary' : 'btn-secondary'}`}
              onClick={() => setBankModalTab('officers')}
            >
              Bank Officers ({filteredOfficers.length})
            </button>
          </div>

          <div className={`card bank-modal-pane ${bankModalTab !== 'branches' ? 'is-hidden-mobile' : ''}`}>
            <div className="card-header" style={{ flexWrap: 'wrap', gap: 10 }}>
              <h3 className="card-title">Branches ({filteredBranches.length})</h3>
              <div style={{ display: 'flex', alignItems: 'center', gap: 8, flexWrap: 'wrap', maxWidth: '100%' }}>
                <FilterBar
                  searchValue={branchQuery}
                  onSearchChange={setBranchQuery}
                  searchPlaceholder="Filter branch name, code..."
                  hasActiveFilter={Boolean(branchQuery)}
                  onClear={() => setBranchQuery('')}
                />
                {canManageBank && (
                  <button
                    type="button"
                    className="btn btn-primary btn-sm modal-plus-btn"
                    title="Add Branch"
                    aria-label="Add Branch"
                    onClick={() => {
                      setModalError(null);
                      setEditingBranch(null);
                      setBranchForm({ branchName: '', branchCode: '', address: '', phoneNumber: '' });
                      setBranchModal(true);
                    }}
                  >
                    +
                  </button>
                )}
              </div>
            </div>
            <DataTable
              loading={loading || detailsLoading}
              rows={filteredBranches}
              columns={[
                { key: 'branchName', label: 'Branch Name' },
                { key: 'branchCode', label: 'Code' },
                { key: 'phoneNumber', label: t('phoneNumber') },
                { key: 'address', label: 'Address' },
                {
                  key: 'isActive',
                  label: t('status'),
                  render: (br) => <StatusBadge value={br.isActive ? 'ACTIVE' : 'INACTIVE'} />,
                },
                {
                  key: 'actions',
                  label: t('actions'),
                  render: renderBranchActions,
                },
              ]}
            />
          </div>

          <div className={`card bank-modal-pane ${bankModalTab !== 'officers' ? 'is-hidden-mobile' : ''}`}>
            <div className="card-header" style={{ flexWrap: 'wrap', gap: 10 }}>
              <h3 className="card-title">Bank Officers ({filteredOfficers.length})</h3>
              <div style={{ display: 'flex', alignItems: 'center', gap: 8, flexWrap: 'wrap', maxWidth: '100%' }}>
                <FilterBar
                  searchValue={officerQuery}
                  onSearchChange={setOfficerQuery}
                  searchPlaceholder="Filter officer, branch, role..."
                  hasActiveFilter={Boolean(officerQuery)}
                  onClear={() => setOfficerQuery('')}
                />
                {canManageBank && (
                  <button
                    type="button"
                    className="btn btn-primary btn-sm modal-plus-btn"
                    title="Assign Sub-Officer"
                    aria-label="Assign Sub-Officer"
                    onClick={() => {
                      setModalError(null);
                      setOfficerForm({ userId: '', branchId: '' });
                      setOfficerModal(true);
                    }}
                  >
                    +
                  </button>
                )}
              </div>
            </div>
            <DataTable
              loading={loading}
              rows={filteredOfficers}
              columns={[
                { key: 'fullName', label: t('fullName') },
                { key: 'username', label: t('username') },
                { key: 'branchName', label: 'Branch' },
                { key: 'officerType', label: 'Role', render: (o) => <StatusBadge value={o.officerType} /> },
                {
                  key: 'isActive',
                  label: t('status'),
                  render: (o) => <StatusBadge value={o.isActive ? 'ACTIVE' : 'INACTIVE'} />,
                },
                {
                  key: 'actions',
                  label: t('actions'),
                  render: renderOfficerActions,
                },
              ]}
            />
          </div>
        </div>
      )}

      <Modal
        open={bankViewOpen && Boolean(selectedBank)}
        onClose={() => setBankViewOpen(false)}
        title={selectedBank ? `${selectedBank.bankName} (${selectedBank.bankCode})` : 'Bank Details'}
        panelClassName="modal-wide"
        footer={(
          <button type="button" className="btn btn-secondary" onClick={() => setBankViewOpen(false)}>
            {t('close')}
          </button>
        )}
      >
        {selectedBank && (
          <div>
            <div className="bank-detail-summary">
              <div>
                <div className="kv-label">Bank Code</div>
                <div className="kv-value">{selectedBank.bankCode || '—'}</div>
              </div>
              <div>
                <div className="kv-label">{t('phoneNumber')}</div>
                <div className="kv-value">{selectedBank.phoneNumber || '—'}</div>
              </div>
              <div>
                <div className="kv-label">Address</div>
                <div className="kv-value">{selectedBank.address || '—'}</div>
              </div>
              <div>
                <div className="kv-label">{t('status')}</div>
                <div className="kv-value">
                  <StatusBadge value={selectedBank.isActive ? 'ACTIVE' : 'INACTIVE'} />
                </div>
              </div>
            </div>

            <div className="bank-modal-tabs">
              <button
                type="button"
                className={`btn btn-sm ${bankModalTab === 'branches' ? 'btn-primary' : 'btn-secondary'}`}
                onClick={() => setBankModalTab('branches')}
              >
                Branches ({branches.length})
              </button>
              <button
                type="button"
                className={`btn btn-sm ${bankModalTab === 'officers' ? 'btn-primary' : 'btn-secondary'}`}
                onClick={() => setBankModalTab('officers')}
              >
                Bank Officers ({officers.length})
              </button>
            </div>

            <div className="bank-modal-grid">
              <div className={`card bank-modal-pane ${bankModalTab !== 'branches' ? 'is-hidden-mobile' : ''}`}>
                <div className="card-header bank-modal-pane-header">
                  <h4 className="card-title">Branches ({branches.length})</h4>
                  {canManageBank && (
                    <button
                      type="button"
                      className="btn btn-primary btn-sm modal-plus-btn"
                      title="Add Branch"
                      aria-label="Add Branch"
                      onClick={() => {
                        setModalError(null);
                        setEditingBranch(null);
                        setBranchForm({ branchName: '', branchCode: '', phoneNumber: '', address: '' });
                        setBranchModal(true);
                      }}
                    >
                      +
                    </button>
                  )}
                </div>
                <DataTable
                  rows={branches}
                  columns={[
                    { key: 'branchName', label: 'Branch Name' },
                    { key: 'branchCode', label: 'Code' },
                    { key: 'phoneNumber', label: t('phoneNumber') },
                    {
                      key: 'isActive',
                      label: t('status'),
                      render: (br) => <StatusBadge value={br.isActive ? 'ACTIVE' : 'INACTIVE'} />,
                    },
                    {
                      key: 'actions',
                      label: t('actions'),
                      render: renderBranchActions,
                    },
                  ]}
                />
              </div>

              <div className={`card bank-modal-pane ${bankModalTab !== 'officers' ? 'is-hidden-mobile' : ''}`}>
                <div className="card-header bank-modal-pane-header">
                  <h4 className="card-title">Bank Officers ({officers.length})</h4>
                  {canManageBank && (
                    <button
                      type="button"
                      className="btn btn-primary btn-sm modal-plus-btn"
                      title={isSuperAdmin ? 'Assign Super Officer' : 'Assign Sub-Officer'}
                      aria-label={isSuperAdmin ? 'Assign Super Officer' : 'Assign Sub-Officer'}
                      onClick={() => {
                        setModalError(null);
                        setOfficerForm({ userId: '', branchId: '' });
                        setOfficerModal(true);
                      }}
                    >
                      +
                    </button>
                  )}
                </div>
                <DataTable
                  rows={officers}
                  columns={[
                    { key: 'fullName', label: t('fullName') },
                    { key: 'username', label: t('username') },
                    { key: 'branchName', label: 'Branch' },
                    { key: 'officerType', label: 'Role', render: (o) => <StatusBadge value={o.officerType} /> },
                    {
                      key: 'isActive',
                      label: t('status'),
                      render: (o) => <StatusBadge value={o.isActive ? 'ACTIVE' : 'INACTIVE'} />,
                    },
                    {
                      key: 'actions',
                      label: t('actions'),
                      render: renderOfficerActions,
                    },
                  ]}
                />
              </div>
            </div>
          </div>
        )}
      </Modal>

      <Modal
        open={Boolean(viewBranch)}
        onClose={() => setViewBranch(null)}
        title={viewBranch ? `${viewBranch.branchName} (${viewBranch.branchCode})` : 'Branch Details'}
        panelClassName="modal-branch"
        footer={(
          <button type="button" className="btn btn-secondary" onClick={() => setViewBranch(null)}>
            {t('close')}
          </button>
        )}
      >
        {viewBranch && (() => {
          const branchOfficers = officers.filter((o) => o.branchId === viewBranch.id);
          return (
            <div>
              <div className="bank-detail-summary">
                <div>
                  <div className="kv-label">Bank</div>
                  <div className="kv-value">{viewBranch.bankName || selectedBank?.bankName || '—'}</div>
                </div>
                <div>
                  <div className="kv-label">Branch Code</div>
                  <div className="kv-value">{viewBranch.branchCode || '—'}</div>
                </div>
                <div>
                  <div className="kv-label">{t('phoneNumber')}</div>
                  <div className="kv-value">{viewBranch.phoneNumber || '—'}</div>
                </div>
                <div>
                  <div className="kv-label">{t('status')}</div>
                  <div className="kv-value">
                    <StatusBadge value={viewBranch.isActive ? 'ACTIVE' : 'INACTIVE'} />
                  </div>
                </div>
                <div style={{ gridColumn: '1 / -1' }}>
                  <div className="kv-label">Address</div>
                  <div className="kv-value">{viewBranch.address || '—'}</div>
                </div>
              </div>

              <h4 style={{ margin: '12px 0 8px' }}>Assigned Officers ({branchOfficers.length})</h4>
              <DataTable
                rows={branchOfficers}
                columns={[
                  { key: 'fullName', label: t('fullName') },
                  { key: 'username', label: t('username') },
                  { key: 'officerType', label: 'Role', render: (o) => <StatusBadge value={o.officerType} /> },
                  {
                    key: 'isActive',
                    label: t('status'),
                    render: (o) => <StatusBadge value={o.isActive ? 'ACTIVE' : 'INACTIVE'} />,
                  },
                  {
                    key: 'actions',
                    label: t('actions'),
                    render: (o) => (
                      <button
                        type="button"
                        className="btn btn-sm btn-secondary"
                        onClick={() => setViewOfficer(o)}
                      >
                        View
                      </button>
                    ),
                  },
                ]}
              />
            </div>
          );
        })()}
      </Modal>

      <Modal
        open={Boolean(viewOfficer)}
        onClose={() => setViewOfficer(null)}
        title={viewOfficer ? `Officer Profile — ${viewOfficer.fullName}` : 'Officer Profile'}
        footer={(
          <button type="button" className="btn btn-secondary" onClick={() => setViewOfficer(null)}>
            {t('close')}
          </button>
        )}
      >
        {viewOfficer && (() => {
          const userProfile = usersById[viewOfficer.userId] || null;
          const officerBranch = branches.find((br) => br.id === viewOfficer.branchId) || null;
          const photo = viewOfficer.profilePhoto || userProfile?.profilePhoto;
          const phone = viewOfficer.phoneNumber || userProfile?.phoneNumber;
          const email = viewOfficer.email || userProfile?.email;
          return (
            <div>
              <div style={{ display: 'flex', alignItems: 'center', gap: 14, flexWrap: 'wrap', marginBottom: 14 }}>
                <ImageThumb
                  src={photo}
                  alt={viewOfficer.fullName}
                  size={64}
                />
                <div style={{ flex: 1, minWidth: 180 }}>
                  <h4 style={{ margin: 0 }}>{viewOfficer.fullName}</h4>
                  <div className="muted" style={{ fontSize: 13 }}>@{viewOfficer.username}</div>
                  <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap', marginTop: 6 }}>
                    <StatusBadge value={viewOfficer.officerType} />
                    <StatusBadge value={viewOfficer.isActive ? 'ACTIVE' : 'INACTIVE'} />
                  </div>
                </div>
              </div>

              <div className="bank-detail-summary">
                <div>
                  <div className="kv-label">Bank</div>
                  <div className="kv-value">{viewOfficer.bankName || selectedBank?.bankName || '—'}</div>
                </div>
                <div>
                  <div className="kv-label">Branch</div>
                  <div className="kv-value">{viewOfficer.branchName || 'Head Office / All Branches'}</div>
                </div>
                <div>
                  <div className="kv-label">Branch Code</div>
                  <div className="kv-value">{officerBranch?.branchCode || '—'}</div>
                </div>
                <div>
                  <div className="kv-label">Branch Phone</div>
                  <div className="kv-value">{officerBranch?.phoneNumber || '—'}</div>
                </div>
                <div>
                  <div className="kv-label">{t('phoneNumber')}</div>
                  <div className="kv-value">{phone || '—'}</div>
                </div>
                <div>
                  <div className="kv-label">{t('email')}</div>
                  <div className="kv-value">{email || '—'}</div>
                </div>
                {officerBranch?.address && (
                  <div style={{ gridColumn: '1 / -1' }}>
                    <div className="kv-label">Branch Address</div>
                    <div className="kv-value">{officerBranch.address}</div>
                  </div>
                )}
              </div>
            </div>
          );
        })()}
      </Modal>

      <Modal
        open={bankModal}
        title={editingBank ? `Edit Bank — ${editingBank.bankName}` : 'Register Bank'}
        onClose={() => {
          setModalError(null);
          setEditingBank(null);
          setBankModal(false);
        }}
        footer={(
          <>
            <button
              type="button"
              className="btn btn-secondary"
              onClick={() => {
                setModalError(null);
                setEditingBank(null);
                setBankModal(false);
              }}
            >
              {t('cancel')}
            </button>
            <button type="submit" form="bank-form" className="btn btn-primary">{editingBank ? t('update') : t('save')}</button>
          </>
        )}
      >
        <ErrorAlert error={modalError} onDismiss={() => setModalError(null)} />
        <form id="bank-form" onSubmit={handleCreateBank} className="form-grid">
          <FormField label="Bank Name">
            <input className="form-input" value={bankForm.bankName} onChange={(e) => setBankForm({ ...bankForm, bankName: e.target.value })} required />
          </FormField>
          <FormField label="Bank Code">
            <input className="form-input" value={bankForm.bankCode} onChange={(e) => setBankForm({ ...bankForm, bankCode: e.target.value })} />
          </FormField>
          <FormField label={t('phoneNumber')}>
            <input className="form-input" value={bankForm.phoneNumber} onChange={(e) => setBankForm({ ...bankForm, phoneNumber: e.target.value })} />
          </FormField>
          <FormField label="Address">
            <input className="form-input" value={bankForm.address} onChange={(e) => setBankForm({ ...bankForm, address: e.target.value })} />
          </FormField>
        </form>
      </Modal>

      <Modal
        open={branchModal}
        title={editingBranch ? `Edit Branch — ${editingBranch.branchName}` : 'Add Bank Branch'}
        onClose={() => {
          setModalError(null);
          setEditingBranch(null);
          setBranchModal(false);
        }}
        footer={(
          <>
            <button
              type="button"
              className="btn btn-secondary"
              onClick={() => {
                setModalError(null);
                setEditingBranch(null);
                setBranchModal(false);
              }}
            >
              {t('cancel')}
            </button>
            <button type="submit" form="branch-form" className="btn btn-primary">{editingBranch ? t('update') : t('save')}</button>
          </>
        )}
      >
        <ErrorAlert error={modalError} onDismiss={() => setModalError(null)} />
        <form id="branch-form" onSubmit={handleCreateBranch} className="form-grid">
          <FormField label="Branch Name">
            <input className="form-input" value={branchForm.branchName} onChange={(e) => setBranchForm({ ...branchForm, branchName: e.target.value })} required />
          </FormField>
          <FormField label="Branch Code">
            <input className="form-input" value={branchForm.branchCode} onChange={(e) => setBranchForm({ ...branchForm, branchCode: e.target.value })} />
          </FormField>
          <FormField label={t('phoneNumber')}>
            <input className="form-input" value={branchForm.phoneNumber} onChange={(e) => setBranchForm({ ...branchForm, phoneNumber: e.target.value })} />
          </FormField>
          <FormField label="Address">
            <input className="form-input" value={branchForm.address} onChange={(e) => setBranchForm({ ...branchForm, address: e.target.value })} />
          </FormField>
        </form>
      </Modal>

      <Modal
        open={officerModal}
        title={isSuperAdmin ? 'Assign Bank Super Officer' : 'Assign Branch Sub-Officer'}
        onClose={() => {
          setModalError(null);
          setOfficerModal(false);
        }}
        footer={(
          <>
            <button
              type="button"
              className="btn btn-secondary"
              onClick={() => {
                setModalError(null);
                setOfficerModal(false);
              }}
            >
              {t('cancel')}
            </button>
            <button
              type="submit"
              form="officer-form"
              className="btn btn-primary"
              disabled={candidateUsers.length === 0 || availableBranchesForAssignment.length === 0}
            >
              {t('save')}
            </button>
          </>
        )}
      >
        <ErrorAlert error={modalError} onDismiss={() => setModalError(null)} />
        <form id="officer-form" onSubmit={handleAssignOfficer} className="form-grid">
          <FormField
            label={isSuperAdmin ? 'Free Bank Super Officer' : 'Free Bank Sub-Officer'}
            full
          >
            <SearchableSelect
              required
              disabled={candidateUsers.length === 0}
              value={officerForm.userId}
              onChange={(val) => setOfficerForm({ ...officerForm, userId: val })}
              placeholder={candidateUsers.length === 0
                ? (isSuperAdmin
                  ? 'No unassigned Bank Super Officers available'
                  : 'No unassigned Bank Sub-Officers available')
                : (isSuperAdmin ? 'Select Free Bank Super Officer' : 'Select Free Bank Sub-Officer')}
              searchPlaceholder="Search officer name, username, phone..."
              options={candidateUsers.map((u) => ({
                value: u.id,
                label: `${u.fullName} (${u.username})${u.phoneNumber ? ` • ${u.phoneNumber}` : ''}`,
                searchText: `${u.fullName} ${u.username} ${u.phoneNumber || ''} ${u.email || ''}`,
              }))}
            />
          </FormField>
          <FormField label={isSuperAdmin ? 'Branch' : 'Branch (Free 1-to-1 only)'}>
            <SearchableSelect
              required
              disabled={availableBranchesForAssignment.length === 0}
              value={officerForm.branchId}
              onChange={(val) => setOfficerForm({ ...officerForm, branchId: val })}
              placeholder={availableBranchesForAssignment.length === 0
                ? (isSuperAdmin
                  ? 'No active branches available'
                  : 'No free branches available (all assigned)')
                : 'Select Branch'}
              searchPlaceholder="Search branch name, code..."
              options={availableBranchesForAssignment.map((b) => ({
                value: b.id,
                label: `${b.branchName}${b.branchCode ? ` (${b.branchCode})` : ''}`,
                searchText: `${b.branchName} ${b.branchCode || ''} ${b.address || ''} ${b.phoneNumber || ''}`,
              }))}
            />
          </FormField>
          <FormField label="Officer Type">
            <input className="form-input" value={allowedOfficerType} disabled />
          </FormField>
          <div className="form-field full" style={{ fontSize: 12.5, color: 'var(--text-secondary)' }}>
            {isSuperAdmin
              ? 'Super Admin only assigns Bank Super Officers to a bank. Sub-Officers are assigned to branches by the Bank Super Officer.'
              : 'Showing only unassigned Bank Sub-Officers and branches without an active Sub-Officer (1-to-1 per branch).'}
          </div>
        </form>
      </Modal>
    </div>
  );
}
