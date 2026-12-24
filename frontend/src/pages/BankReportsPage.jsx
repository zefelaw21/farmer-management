import { useEffect, useMemo, useState } from 'react';
import { bankApi } from '../services/api';
import { useAuth, useLanguage } from '../hooks/useApp';
import { ErrorAlert, FilterBar, LoadingState, PageHeader, StatCard, StatusBadge } from '../components/CommonUi';
import { BankIcon, ChartIcon, WalletIcon } from '../components/Icons';
import { SearchableSelect } from '../components/SearchableSelect';
import { matchesQuery } from '../utils/filterUtils';

function fmtEtb(amount) {
  return `${Number(amount || 0).toLocaleString()} ETB`;
}

function PortfolioDonutChart({ paid, outstanding, disbursed, title }) {
  const paidNum = Math.max(0, Number(paid || 0));
  const outNum = Math.max(0, Number(outstanding || 0));
  const total = paidNum + outNum;
  const pct = total > 0 ? Math.round((paidNum / total) * 100) : 0;
  const radius = 54;
  const circumference = 2 * Math.PI * radius;
  const paidArc = total > 0 ? (paidNum / total) * circumference : 0;

  return (
    <div className="card report-chart-card">
      <div className="card-header" style={{ marginBottom: 0 }}>
        <h3 className="card-title">{title}</h3>
        <StatusBadge value={pct >= 50 ? 'ACTIVE' : 'PENDING'} label={`${pct}% Repaid`} />
      </div>
      <div className="report-donut-layout">
        <svg viewBox="0 0 148 148" className="report-donut-svg" role="img" aria-label={title}>
          <circle
            cx="74"
            cy="74"
            r={radius}
            fill="none"
            stroke="#fde68a"
            strokeWidth="18"
          />
          {total > 0 && (
            <circle
              cx="74"
              cy="74"
              r={radius}
              fill="none"
              stroke="#15803d"
              strokeWidth="18"
              strokeDasharray={`${paidArc} ${circumference}`}
              strokeLinecap="round"
              transform="rotate(-90 74 74)"
            />
          )}
          <text x="74" y="70" textAnchor="middle" fontSize="20" fontWeight="700" fill="#111c17">
            {pct}%
          </text>
          <text x="74" y="88" textAnchor="middle" fontSize="11" fill="#4b5e54">
            Collected
          </text>
        </svg>

        <div className="report-legend">
          <div className="report-legend-row">
            <span><span className="report-dot" style={{ background: '#15803d' }} />Repaid Amount</span>
            <strong className="num">{fmtEtb(paidNum)}</strong>
          </div>
          <div className="report-legend-row">
            <span><span className="report-dot" style={{ background: '#d97706' }} />Outstanding Balance</span>
            <strong className="num">{fmtEtb(outNum)}</strong>
          </div>
          <div className="report-legend-row" style={{ borderTop: '1px solid var(--border-color)', paddingTop: 6 }}>
            <span>Total Disbursed</span>
            <strong className="num">{fmtEtb(disbursed)}</strong>
          </div>
        </div>
      </div>
    </div>
  );
}

function StatusPipelineChart({ summary, title }) {
  const rows = [
    { label: 'Pending Applications', value: Number(summary?.pendingApplications || 0), color: '#d97706' },
    { label: 'Approved Applications', value: Number(summary?.approvedApplications || 0), color: '#15803d' },
    { label: 'Rejected Applications', value: Number(summary?.rejectedApplications || 0), color: '#dc2626' },
    { label: 'Active Loans', value: Number(summary?.activeLoans || 0), color: '#0284c7' },
    { label: 'Paid Loans', value: Number(summary?.paidLoans || 0), color: '#16a34a' },
    { label: 'Defaulted Loans', value: Number(summary?.defaultedLoans || 0), color: '#b91c1c' },
  ];
  const maxVal = Math.max(1, ...rows.map((r) => r.value));

  return (
    <div className="card report-chart-card">
      <div className="card-header" style={{ marginBottom: 0 }}>
        <h3 className="card-title">{title}</h3>
      </div>
      <div className="report-hbar-list">
        {rows.map((row) => (
          <div key={row.label}>
            <div className="report-hbar-head">
              <span>{row.label}</span>
              <strong className="num">{row.value}</strong>
            </div>
            <div className="report-hbar-track">
              <div
                className="report-hbar-fill"
                style={{
                  width: `${row.value > 0 ? Math.max(4, Math.round((row.value / maxVal) * 100)) : 0}%`,
                  background: row.color,
                }}
              />
            </div>
          </div>
        ))}
      </div>
    </div>
  );
}

function ComparisonBarChart({ title, items }) {
  const maxVal = Math.max(
    1,
    ...items.flatMap((it) => [Number(it.primary || 0), Number(it.secondary || 0)]),
  );

  return (
    <div className="card report-chart-card" style={{ marginBottom: 18 }}>
      <div className="card-header" style={{ marginBottom: 0, flexWrap: 'wrap', gap: 8 }}>
        <h3 className="card-title">{title}</h3>
        <div style={{ display: 'flex', gap: 14, fontSize: 12, color: 'var(--text-secondary)' }}>
          <span><span className="report-dot" style={{ background: '#15803d' }} />Disbursed (ETB)</span>
          <span><span className="report-dot" style={{ background: '#d97706' }} />Outstanding (ETB)</span>
        </div>
      </div>

      {items.length === 0 ? (
        <p style={{ margin: 0, fontSize: 13, color: 'var(--text-muted)' }}>No chart data matches current filters.</p>
      ) : (
        <div className="report-col-chart">
          {items.map((item) => {
            const pVal = Number(item.primary || 0);
            const sVal = Number(item.secondary || 0);
            const pHeight = pVal > 0 ? Math.max(6, Math.round((pVal / maxVal) * 124)) : 4;
            const sHeight = sVal > 0 ? Math.max(6, Math.round((sVal / maxVal) * 124)) : 4;
            return (
              <div key={item.key} className="report-col-item" title={`${item.label}: Disbursed ${fmtEtb(pVal)} • Outstanding ${fmtEtb(sVal)}`}>
                <div style={{ fontSize: 10.5, color: 'var(--text-muted)' }} className="num">
                  {pVal >= 1000 ? `${Math.round(pVal / 1000)}k` : pVal}
                </div>
                <div className="report-col-bars">
                  <div className="report-col-bar" style={{ height: pHeight, background: '#15803d' }} />
                  <div className="report-col-bar" style={{ height: sHeight, background: '#d97706' }} />
                </div>
                <div className="report-col-label">{item.label}</div>
                {item.meta && (
                  <div style={{ fontSize: 10.5, color: 'var(--text-muted)', textAlign: 'center' }}>
                    {item.meta}
                  </div>
                )}
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
}

export function BankReportsPage() {
  const { officerProfile, hasRole } = useAuth();
  const { t } = useLanguage();
  const isSuperAdmin = hasRole('SUPER_ADMIN');
  const isSuperOfficer = hasRole('BANK_SUPER_OFFICER');
  const isSubOfficer = hasRole('BANK_SUB_OFFICER') && !isSuperOfficer && !isSuperAdmin;

  const [overview, setOverview] = useState(null);
  const [selectedBankId, setSelectedBankId] = useState('');
  const [summary, setSummary] = useState(null);
  const [branchesReport, setBranchesReport] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [branchQuery, setBranchQuery] = useState('');
  const [branchScopeFilter, setBranchScopeFilter] = useState('');

  const officerBankId = officerProfile?.bankId || '';
  const ownBranchId = officerProfile?.branchId || '';

  useEffect(() => {
    if (!isSuperAdmin) return undefined;
    let active = true;
    bankApi.allBanksOverview()
      .then((ov) => {
        if (!active) return;
        setOverview(ov);
      })
      .catch((err) => {
        if (active) {
          setError(err);
          setLoading(false);
        }
      });
    return () => { active = false; };
  }, [isSuperAdmin]);

  useEffect(() => {
    let active = true;
    Promise.resolve().then(async () => {
      if (!active) return;
      if (isSuperAdmin) {
        if (!selectedBankId) {
          if (overview) {
            setSummary(overview.totals);
            setBranchesReport(null);
            setLoading(false);
          } else {
            setLoading(true);
          }
          return;
        }
        setLoading(true);
        setError(null);
        try {
          const [sum, br] = await Promise.all([
            bankApi.portfolioSummary(selectedBankId),
            bankApi.branchesReport(selectedBankId),
          ]);
          if (!active) return;
          setSummary(sum);
          setBranchesReport(br);
        } catch (err) {
          if (active) setError(err);
        } finally {
          if (active) setLoading(false);
        }
        return;
      }

      if (!officerBankId) {
        setLoading(false);
        return;
      }

      setLoading(true);
      setError(null);
      try {
        const [sum, br] = await Promise.all([
          bankApi.portfolioSummary(),
          bankApi.branchesReport(),
        ]);
        if (!active) return;
        setSummary(sum);
        setBranchesReport(br);
      } catch (err) {
        if (active) setError(err);
      } finally {
        if (active) setLoading(false);
      }
    });
    return () => { active = false; };
  }, [isSuperAdmin, selectedBankId, officerBankId, overview]);

  const allBanksList = useMemo(() => overview?.banks || [], [overview]);

  const rawBranchRows = useMemo(() => {
    if (isSuperAdmin && !selectedBankId) {
      return overview?.branches || [];
    }
    return branchesReport?.branches || [];
  }, [isSuperAdmin, selectedBankId, overview, branchesReport]);

  const filteredBranchRows = useMemo(() => rawBranchRows.filter((br) => {
    if (isSuperOfficer && branchScopeFilter === 'MAIN' && br.branchId !== ownBranchId) return false;
    if (isSuperOfficer && branchScopeFilter === 'SUB' && br.branchId === ownBranchId) return false;
    if (branchScopeFilter === 'ACTIVE_LOANS' && Number(br.activeLoansCount || 0) <= 0) return false;
    return matchesQuery(br, branchQuery, ['bankName', 'bankCode', 'branchName', 'branchCode']);
  }), [rawBranchRows, isSuperOfficer, branchScopeFilter, ownBranchId, branchQuery]);

  const chartItems = useMemo(() => {
    if (isSuperAdmin && !selectedBankId && !branchQuery && !branchScopeFilter) {
      return allBanksList
        .map((b) => ({
          key: b.bankId,
          label: b.bankName,
          primary: b.totalDisbursedAmount,
          secondary: b.totalOutstandingBalance,
          meta: `${b.activeLoans} active • ${b.totalBranches} br`,
        }));
    }
    if (isSubOfficer) {
      const onlyBranch = filteredBranchRows[0];
      if (!onlyBranch) return [];
      return [
        { key: 'disbursed', label: 'Disbursed', primary: summary?.totalDisbursedAmount || 0, secondary: 0 },
        { key: 'paid', label: 'Repaid', primary: summary?.totalPaidAmount || 0, secondary: 0 },
        { key: 'outstanding', label: 'Outstanding', primary: 0, secondary: summary?.totalOutstandingBalance || 0 },
        { key: 'received', label: 'Branch Receipts', primary: onlyBranch.totalRepaymentsReceivedAmount || 0, secondary: 0 },
      ];
    }
    return filteredBranchRows.map((br) => ({
      key: `${br.bankId || ''}-${br.branchId}`,
      label: `${isSuperAdmin && !selectedBankId && br.bankCode ? `${br.bankCode} • ` : ''}${br.branchName}${isSuperOfficer && br.branchId === ownBranchId ? ' (Main)' : ''}`,
      primary: br.totalDisbursedAmount,
      secondary: br.totalOutstandingBalance,
      meta: `${br.activeLoansCount} active • ${br.originatingLoansCount} loans`,
    }));
  }, [isSuperAdmin, selectedBankId, branchQuery, branchScopeFilter, allBanksList, isSubOfficer, filteredBranchRows, summary, isSuperOfficer, ownBranchId]);

  const hasBranchFilter = !isSubOfficer && Boolean(branchQuery || branchScopeFilter);

  const chartFinancials = useMemo(() => {
    if (!hasBranchFilter) {
      return {
        paid: summary?.totalPaidAmount || 0,
        outstanding: summary?.totalOutstandingBalance || 0,
        disbursed: summary?.totalDisbursedAmount || 0,
      };
    }
    return filteredBranchRows.reduce((acc, br) => ({
      paid: acc.paid + Number(br.totalRepaymentsReceivedAmount || 0),
      outstanding: acc.outstanding + Number(br.totalOutstandingBalance || 0),
      disbursed: acc.disbursed + Number(br.totalDisbursedAmount || 0),
    }), { paid: 0, outstanding: 0, disbursed: 0 });
  }, [hasBranchFilter, summary, filteredBranchRows]);

  const bankSelectOptions = useMemo(() => (
    allBanksList.map((b) => ({
      value: b.bankId,
      label: b.bankName,
      searchText: b.bankName,
    }))
  ), [allBanksList]);

  const pageSubtitle = isSuperAdmin
    ? 'Compare all registered banks and branches, filter by bank or branch, and inspect visual analytics.'
    : isSuperOfficer
      ? `${officerProfile?.bankName || 'Your Bank'} — analyze your main branch and sub-branches with filters and charts.`
      : `${officerProfile?.bankName || ''} • ${officerProfile?.branchName || 'Assigned Branch'} — branch-only loan & repayment analytics.`;

  return (
    <div>
      <PageHeader
        title={t('bankReports')}
        subtitle={pageSubtitle}
      />

      <ErrorAlert error={error} onDismiss={() => setError(null)} />

      {!loading && !isSuperAdmin && !officerBankId && (
        <div className="alert alert-info">
          No active bank officer profile is assigned to your user yet.
        </div>
      )}

      {loading ? <LoadingState /> : (
        <>
          {summary && (
            <div className="grid-stats">
              <StatCard label={t('pendingApplications')} value={summary.pendingApplications} icon={<BankIcon />} />
              <StatCard label={t('approvedApplications')} value={summary.approvedApplications} icon={<BankIcon />} />
              <StatCard label={t('rejectedApplications')} value={summary.rejectedApplications} icon={<BankIcon />} />
              <StatCard label={t('totalActiveLoans')} value={summary.activeLoans} icon={<WalletIcon />} />
              <StatCard label={t('paidLoans')} value={summary.paidLoans} icon={<WalletIcon />} />
              <StatCard label={t('defaultedLoans')} value={summary.defaultedLoans} icon={<WalletIcon />} />
              <StatCard label={t('totalDisbursed')} value={Number(summary.totalDisbursedAmount || 0).toLocaleString()} icon={<ChartIcon />} />
              <StatCard label={t('totalPaid')} value={Number(summary.totalPaidAmount || 0).toLocaleString()} icon={<ChartIcon />} />
              <StatCard label={t('outstandingBalance')} value={Number(summary.totalOutstandingBalance || 0).toLocaleString()} icon={<ChartIcon />} />
            </div>
          )}

          {summary && !isSubOfficer && (
            <div className="card" style={{ marginBottom: 18 }}>
              <div className="card-header" style={{ flexWrap: 'wrap', gap: 10, marginBottom: 0 }}>
                <h3 className="card-title">
                  {isSuperAdmin && !selectedBankId
                    ? `Filter Banks & Branches (${filteredBranchRows.length})`
                    : `Filter Branches — ${branchesReport?.bankName || summary.bankName} (${filteredBranchRows.length})`}
                </h3>
                <div style={{ display: 'flex', flexWrap: 'wrap', gap: 8, alignItems: 'center' }}>
                  {isSuperAdmin && allBanksList.length > 0 && (
                    <SearchableSelect
                      className="filter-select"
                      value={selectedBankId}
                      onChange={setSelectedBankId}
                      placeholder="All Banks"
                      searchPlaceholder="Search bank..."
                      options={bankSelectOptions}
                    />
                  )}
                  <FilterBar
                    searchValue={branchQuery}
                    onSearchChange={setBranchQuery}
                    searchPlaceholder={isSuperAdmin && !selectedBankId ? 'Search bank, branch, or code...' : 'Search branch name or code...'}
                    hasActiveFilter={Boolean(branchQuery || branchScopeFilter || (isSuperAdmin && selectedBankId))}
                    onClear={() => {
                      setBranchQuery('');
                      setBranchScopeFilter('');
                      if (isSuperAdmin) setSelectedBankId('');
                    }}
                    selects={[
                      {
                        key: 'branchScope',
                        ariaLabel: 'Branch scope filter',
                        value: branchScopeFilter,
                        onChange: setBranchScopeFilter,
                        searchable: false,
                        options: [
                          { value: '', label: 'All Branches' },
                          ...(isSuperOfficer ? [
                            { value: 'MAIN', label: 'My Main Branch' },
                            { value: 'SUB', label: 'Sub-Branches Only' },
                          ] : []),
                          { value: 'ACTIVE_LOANS', label: 'With Active Loans' },
                        ],
                      },
                    ]}
                  />
                </div>
              </div>
            </div>
          )}

          {summary && (
            <div className="reports-charts-grid">
              <PortfolioDonutChart
                title={
                  isSubOfficer
                    ? `Repayment Progress — ${officerProfile?.branchName || 'Branch'}`
                    : hasBranchFilter
                      ? `Repayment Collection (Filtered: ${filteredBranchRows.length})`
                      : `Repayment Collection (${summary.bankName})`
                }
                paid={chartFinancials.paid}
                outstanding={chartFinancials.outstanding}
                disbursed={chartFinancials.disbursed}
              />
              <StatusPipelineChart
                summary={summary}
                title={isSubOfficer ? 'Branch Application & Loan Breakdown' : 'Application & Loan Pipeline'}
              />
            </div>
          )}

          {summary && (
            <ComparisonBarChart
              title={
                isSuperAdmin && !selectedBankId && !branchQuery && !branchScopeFilter
                  ? 'All Banks — Disbursed vs. Outstanding'
                  : isSubOfficer
                    ? `${officerProfile?.branchName || 'My Branch'} — Financial Chart`
                    : `Branch Comparison (${branchesReport?.bankName || summary.bankName})`
              }
              items={chartItems}
            />
          )}
        </>
      )}
    </div>
  );
}
