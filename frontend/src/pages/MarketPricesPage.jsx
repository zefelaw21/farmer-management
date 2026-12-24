import { useCallback, useEffect, useMemo, useState } from 'react';
import { locationsApi, marketApi } from '../services/api';
import { useAuth, useLanguage, useOffline, useToast } from '../hooks/useApp';
import { ErrorAlert, FilterBar, FormField, PageHeader, StatusBadge } from '../components/CommonUi';
import { DataTable } from '../components/DataTable';
import { Modal } from '../components/Modal';
import { SearchableSelect } from '../components/SearchableSelect';
import { matchesQuery } from '../utils/filterUtils';
import { loadCachedData, saveCachedData } from '../utils/offlineDb';

export function MarketPricesPage() {
  const { hasRole, hasAnyRole } = useAuth();
  const { t } = useLanguage();
  const { queueOrSend } = useOffline();
  const toast = useToast();

  const isSuperAdmin = hasRole('SUPER_ADMIN');
  const canSuggest = hasAnyRole('SUPER_ADMIN', 'DA');

  const [prices, setPrices] = useState([]);
  const [suggestions, setSuggestions] = useState([]);
  const [regions, setRegions] = useState([]);
  const [zones, setZones] = useState([]);
  const [woredas, setWoredas] = useState([]);
  const [kebeles, setKebeles] = useState([]);
  const [history, setHistory] = useState([]);
  const [historyTitle, setHistoryTitle] = useState('');
  const [historyOpen, setHistoryOpen] = useState(false);

  const [reviewTarget, setReviewTarget] = useState(null);
  const [reviewStatus, setReviewStatus] = useState('APPROVED');
  const [reviewComment, setReviewComment] = useState('');
  const [reviewSaving, setReviewSaving] = useState(false);
  const [suggestionQuery, setSuggestionQuery] = useState('');
  const [suggestionStatusFilter, setSuggestionStatusFilter] = useState('');

  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [modalError, setModalError] = useState(null);

  const [priceModalOpen, setPriceModalOpen] = useState(false);
  const [editingPrice, setEditingPrice] = useState(null);
  const [priceForm, setPriceForm] = useState({
    itemName: '', category: 'GRAIN', unit: 'kg', price: '', currency: 'ETB', regionId: '', zoneId: '', woredaId: '', reason: '',
  });
  const [priceAnalysis, setPriceAnalysis] = useState(null);
  const [priceAnalyzing, setPriceAnalyzing] = useState(false);
  const [priceDecision, setPriceDecision] = useState('');

  const [suggestOpen, setSuggestOpen] = useState(false);
  const [suggestForm, setSuggestForm] = useState({
    itemName: '', category: 'GRAIN', unit: 'kg', suggestedPrice: '', regionId: '', zoneId: '', woredaId: '', kebeleId: '',
  });
  const [suggestAnalysis, setSuggestAnalysis] = useState(null);
  const [suggestAnalyzing, setSuggestAnalyzing] = useState(false);
  const [suggestDecision, setSuggestDecision] = useState('');

  const [priceQuery, setPriceQuery] = useState('');
  const [categoryFilter, setCategoryFilter] = useState('');

  const [refreshTick, setRefreshTick] = useState(0);
  const load = useCallback(() => setRefreshTick((n) => n + 1), []);

  const categories = useMemo(() => (
    Array.from(new Set(prices.map((p) => p.category).filter(Boolean))).sort()
  ), [prices]);

  const filteredPrices = useMemo(() => prices.filter((p) => {
    if (categoryFilter && p.category !== categoryFilter) return false;
    return matchesQuery(p, priceQuery, ['itemName', 'category', 'unit', 'currency']);
  }), [prices, categoryFilter, priceQuery]);

  const filteredSuggestions = useMemo(() => suggestions.filter((s) => {
    if (suggestionStatusFilter && s.status !== suggestionStatusFilter) return false;
    return matchesQuery(s, suggestionQuery, ['itemName', 'category', 'unit', 'status', 'adminComment']);
  }), [suggestions, suggestionStatusFilter, suggestionQuery]);

  useEffect(() => {
    let active = true;
    Promise.resolve().then(async () => {
      if (!active) return;
      setLoading(true);
      setError(null);
      try {
        const [p, s, r, z, w, k] = await Promise.all([
          marketApi.listPrices(),
          canSuggest ? marketApi.listSuggestions().catch(() => []) : Promise.resolve([]),
          locationsApi.listRegions().catch(() => []),
          locationsApi.listZones().catch(() => []),
          locationsApi.listWoredas().catch(() => []),
          locationsApi.listKebeles().catch(() => []),
        ]);
        if (!active) return;
        setPrices(p);
        setSuggestions(Array.isArray(s) ? s : []);
        setRegions(r);
        setZones(z);
        setWoredas(w);
        setKebeles(k);
        saveCachedData('market_prices_list', p).catch(() => null);
        if (Array.isArray(s) && s.length) saveCachedData('price_suggestions_list', s).catch(() => null);
        if (r.length) saveCachedData('regions_list', r).catch(() => null);
        if (z.length) saveCachedData('zones_list', z).catch(() => null);
        if (w.length) saveCachedData('woredas_list', w).catch(() => null);
        if (k.length) saveCachedData('kebeles_list', k).catch(() => null);
      } catch (err) {
        if (!active) return;
        if (err.isNetworkError || !navigator.onLine) {
          const [cp, cs, cr, cz, cw, ck] = await Promise.all([
            loadCachedData('market_prices_list').catch(() => null),
            loadCachedData('price_suggestions_list').catch(() => null),
            loadCachedData('regions_list').catch(() => null),
            loadCachedData('zones_list').catch(() => null),
            loadCachedData('woredas_list').catch(() => null),
            loadCachedData('kebeles_list').catch(() => null),
          ]);
          if (!active) return;
          if (cp) {
            setPrices(cp);
            if (cs) setSuggestions(cs);
            if (cr) setRegions(cr);
            if (cz) setZones(cz);
            if (cw) setWoredas(cw);
            if (ck) setKebeles(ck);
          } else {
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
  }, [canSuggest, refreshTick]);

  const openHistory = async (priceRow) => {
    try {
      const rows = await marketApi.listHistory(priceRow.id);
      setHistory(rows);
      setHistoryTitle(`${priceRow.itemName} (${priceRow.unit})`);
      setHistoryOpen(true);
    } catch (err) {
      setError(err);
    }
  };

  const handleAnalyzeOfficialPrice = async () => {
    const itemName = editingPrice ? editingPrice.itemName : priceForm.itemName.trim();
    const unit = editingPrice ? editingPrice.unit : priceForm.unit.trim();
    if (!itemName || !unit) {
      setModalError('Enter item name and unit first before requesting system market suggestion.');
      return;
    }
    setModalError(null);
    setPriceAnalyzing(true);
    setPriceDecision('');
    try {
      const analysis = await marketApi.analyzePrice({
        marketPriceId: editingPrice ? editingPrice.id : null,
        itemName,
        category: editingPrice ? editingPrice.category : (priceForm.category || null),
        unit,
        regionId: editingPrice ? editingPrice.regionId : (priceForm.regionId || null),
        zoneId: editingPrice ? null : (priceForm.zoneId || null),
        woredaId: editingPrice ? editingPrice.woredaId : (priceForm.woredaId || null),
        currentPrice: editingPrice ? Number(editingPrice.price) : (priceForm.price ? Number(priceForm.price) : null),
      });
      setPriceAnalysis(analysis);
    } catch (err) {
      setModalError(err);
    } finally {
      setPriceAnalyzing(false);
    }
  };

  const handleAnalyzeSuggestion = async () => {
    if (!suggestForm.itemName.trim() || !suggestForm.unit.trim()) {
      setModalError('Enter item name and unit first before requesting system market suggestion.');
      return;
    }
    setModalError(null);
    setSuggestAnalyzing(true);
    setSuggestDecision('');
    try {
      const analysis = await marketApi.analyzePrice({
        itemName: suggestForm.itemName.trim(),
        category: suggestForm.category || null,
        unit: suggestForm.unit.trim(),
        regionId: suggestForm.regionId || null,
        zoneId: suggestForm.zoneId || null,
        woredaId: suggestForm.woredaId || null,
        currentPrice: suggestForm.suggestedPrice ? Number(suggestForm.suggestedPrice) : null,
      });
      setSuggestAnalysis(analysis);
    } catch (err) {
      setModalError(err);
    } finally {
      setSuggestAnalyzing(false);
    }
  };

  const handleReviewSuggestion = async (e) => {
    e.preventDefault();
    if (!reviewTarget || reviewSaving) return;
    setReviewSaving(true);
    setModalError(null);
    try {
      await marketApi.reviewSuggestion(reviewTarget.id, {
        status: reviewStatus,
        adminComment: reviewComment.trim() || null,
      });
      toast.success(`Price suggestion ${reviewStatus.toLowerCase()}.`);
      setReviewTarget(null);
      setReviewComment('');
      await load();
    } catch (err) {
      setModalError(err);
    } finally {
      setReviewSaving(false);
    }
  };

  const zonesForRegion = (regionId) => (
    regionId ? zones.filter((z) => z.regionId === regionId) : zones
  );

  const woredasForLocation = (regionId, zoneId) => {
    if (zoneId) return woredas.filter((w) => w.zoneId === zoneId);
    if (regionId) {
      const zIds = new Set(zonesForRegion(regionId).map((z) => z.id));
      return woredas.filter((w) => zIds.has(w.zoneId));
    }
    return woredas;
  };

  const handleSavePrice = async (e) => {
    e.preventDefault();
    setModalError(null);
    try {
      if (editingPrice) {
        await marketApi.updatePrice(editingPrice.id, {
          newPrice: Number(priceForm.price),
          reason: priceForm.reason || (priceDecision === 'APPROVED' ? 'Approved system market analysis suggestion' : null),
        });
        toast.success('Market price updated.');
      } else {
        await marketApi.createPrice({
          itemName: priceForm.itemName,
          category: priceForm.category || null,
          unit: priceForm.unit,
          price: Number(priceForm.price),
          currency: priceForm.currency || 'ETB',
          regionId: priceForm.regionId || null,
          woredaId: priceForm.woredaId || null,
        });
        toast.success('Market price created.');
      }
      setPriceModalOpen(false);
      setEditingPrice(null);
      setPriceAnalysis(null);
      setPriceDecision('');
      await load();
    } catch (err) {
      setModalError(err);
    }
  };

  const handleSubmitSuggestion = async (e) => {
    e.preventDefault();
    setModalError(null);
    try {
      const res = await queueOrSend({
        operationType: 'CREATE',
        entityName: 'price_suggestions',
        endpoint: '/api/price-suggestions',
        method: 'POST',
        payload: {
          itemName: suggestForm.itemName,
          category: suggestForm.category || null,
          unit: suggestForm.unit,
          suggestedPrice: Number(suggestForm.suggestedPrice),
          kebeleId: suggestForm.kebeleId || null,
        },
        summary: `Suggest price for ${suggestForm.itemName}: ${suggestForm.suggestedPrice}`,
        allowOffline: true,
      });
      if (!res.queuedOffline) {
        toast.success('Price suggestion submitted.');
        await load();
      }
      setSuggestOpen(false);
      setSuggestForm({ itemName: '', category: 'GRAIN', unit: 'kg', suggestedPrice: '', regionId: '', zoneId: '', woredaId: '', kebeleId: '' });
      setSuggestAnalysis(null);
      setSuggestDecision('');
    } catch (err) {
      setModalError(err);
    }
  };

  return (
    <div>
      <PageHeader
        className="mobile-actions-right"
        title={t('marketPrices')}
        subtitle="Official regional/woreda market prices, price change history, and DA price suggestions."
        actions={(
          <div className="market-header-actions">
            {!isSuperAdmin && canSuggest && (
              <button
                type="button"
                className="btn btn-secondary btn-sm"
                onClick={() => {
                  setSuggestForm({ itemName: '', category: 'GRAIN', unit: 'kg', suggestedPrice: '', regionId: '', zoneId: '', woredaId: '', kebeleId: '' });
                  setSuggestAnalysis(null);
                  setSuggestDecision('');
                  setModalError(null);
                  setSuggestOpen(true);
                }}
              >
                + Suggest Price
              </button>
            )}
            {isSuperAdmin && (
              <button
                type="button"
                className="btn btn-primary btn-sm"
                onClick={() => {
                  setEditingPrice(null);
                  setPriceForm({ itemName: '', category: 'GRAIN', unit: 'kg', price: '', currency: 'ETB', regionId: '', zoneId: '', woredaId: '', reason: '' });
                  setPriceAnalysis(null);
                  setPriceDecision('');
                  setModalError(null);
                  setPriceModalOpen(true);
                }}
              >
                + Add Official Price
              </button>
            )}
          </div>
        )}
      />

      <ErrorAlert error={error} onDismiss={() => setError(null)} />

      <div className="card" style={{ marginBottom: 18 }}>
        <div className="card-header" style={{ flexWrap: 'wrap', gap: 10 }}>
          <h3 className="card-title">Official Market Prices ({filteredPrices.length})</h3>
          <FilterBar
            searchValue={priceQuery}
            onSearchChange={setPriceQuery}
            searchPlaceholder="Filter item, category, unit..."
            hasActiveFilter={Boolean(priceQuery || categoryFilter)}
            onClear={() => {
              setPriceQuery('');
              setCategoryFilter('');
            }}
            selects={[
              {
                key: 'category',
                ariaLabel: 'Category filter',
                value: categoryFilter,
                onChange: setCategoryFilter,
                searchable: false,
                options: [
                  { value: '', label: 'All Categories' },
                  ...categories.map((c) => ({ value: c, label: c })),
                ],
              },
            ]}
          />
        </div>
        <DataTable
          loading={loading}
          rows={filteredPrices}
          columns={[
            { key: 'itemName', label: 'Item' },
            { key: 'category', label: 'Category' },
            { key: 'unit', label: 'Unit' },
            { key: 'price', label: 'Price', numeric: true, render: (r) => `${r.price} ${r.currency}` },
            { key: 'updatedAt', label: 'Updated' },
            {
              key: 'actions',
              label: t('actions'),
              render: (r) => (
                <div style={{ display: 'flex', gap: 6 }}>
                  <button type="button" className="btn btn-sm btn-secondary" onClick={() => openHistory(r)}>History</button>
                  {isSuperAdmin && (
                    <button
                      type="button"
                      className="btn btn-sm btn-primary"
                      onClick={() => {
                        setEditingPrice(r);
                        setPriceForm({
                          itemName: r.itemName || '',
                          category: r.category || '',
                          unit: r.unit || 'kg',
                          price: String(r.price),
                          currency: r.currency || 'ETB',
                          regionId: r.regionId || '',
                          zoneId: '',
                          woredaId: r.woredaId || '',
                          reason: '',
                        });
                        setPriceAnalysis(null);
                        setPriceDecision('');
                        setModalError(null);
                        setPriceModalOpen(true);
                      }}
                    >
                      {t('update')}
                    </button>
                  )}
                </div>
              ),
            },
          ]}
        />
      </div>

      {canSuggest && (
        <div className="card" style={{ marginBottom: 18 }}>
          <div className="card-header" style={{ flexWrap: 'wrap', gap: 10 }}>
            <h3 className="card-title">DA Price Suggestions ({filteredSuggestions.length})</h3>
            <FilterBar
              searchValue={suggestionQuery}
              onSearchChange={setSuggestionQuery}
              searchPlaceholder="Filter item, category, comment..."
              hasActiveFilter={Boolean(suggestionQuery || suggestionStatusFilter)}
              onClear={() => {
                setSuggestionQuery('');
                setSuggestionStatusFilter('');
              }}
              selects={[
                {
                  key: 'suggestionStatus',
                  ariaLabel: 'Suggestion status filter',
                  value: suggestionStatusFilter,
                  onChange: setSuggestionStatusFilter,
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
            rows={filteredSuggestions}
            columns={[
              { key: 'itemName', label: 'Item' },
              { key: 'category', label: 'Category' },
              { key: 'unit', label: 'Unit' },
              { key: 'suggestedPrice', label: 'Suggested Price', numeric: true },
              { key: 'status', label: t('status'), render: (s) => <StatusBadge value={s.status} /> },
              { key: 'adminComment', label: 'Admin Comment' },
              { key: 'createdAt', label: 'Submitted' },
              ...(isSuperAdmin ? [{
                key: 'actions',
                label: t('actions'),
                render: (s) => (s.status === 'PENDING' ? (
                  <div style={{ display: 'flex', gap: 6 }}>
                    <button
                      type="button"
                      className="btn btn-sm btn-primary"
                      onClick={() => {
                        setModalError(null);
                        setReviewTarget(s);
                        setReviewStatus('APPROVED');
                        setReviewComment('');
                      }}
                    >
                      {t('approve')}
                    </button>
                    <button
                      type="button"
                      className="btn btn-sm btn-danger"
                      onClick={() => {
                        setModalError(null);
                        setReviewTarget(s);
                        setReviewStatus('REJECTED');
                        setReviewComment('');
                      }}
                    >
                      {t('reject')}
                    </button>
                  </div>
                ) : '—'),
              }] : []),
            ]}
          />
        </div>
      )}

      <Modal
        open={Boolean(reviewTarget)}
        title={`${reviewStatus === 'APPROVED' ? 'Approve' : 'Reject'} Suggestion — ${reviewTarget?.itemName || ''}`}
        onClose={() => {
          setModalError(null);
          setReviewTarget(null);
          setReviewComment('');
        }}
        footer={(
          <>
            <button
              type="button"
              className="btn btn-secondary"
              onClick={() => {
                setModalError(null);
                setReviewTarget(null);
                setReviewComment('');
              }}
            >
              {t('cancel')}
            </button>
            <button
              type="submit"
              form="review-suggestion-form"
              className={`btn ${reviewStatus === 'APPROVED' ? 'btn-primary' : 'btn-danger'}`}
              disabled={reviewSaving}
            >
              {reviewSaving ? t('loading') : (reviewStatus === 'APPROVED' ? t('approve') : t('reject'))}
            </button>
          </>
        )}
      >
        <ErrorAlert error={modalError} onDismiss={() => setModalError(null)} />
        <form id="review-suggestion-form" onSubmit={handleReviewSuggestion} className="form-grid">
          <div className="form-field full" style={{ fontSize: 13 }}>
            Suggested Price: <strong>{reviewTarget?.suggestedPrice} ETB / {reviewTarget?.unit}</strong>
          </div>
          <FormField label="Admin Comment (Optional)" full>
            <textarea
              className="form-textarea"
              rows={3}
              value={reviewComment}
              onChange={(e) => setReviewComment(e.target.value)}
            />
          </FormField>
        </form>
      </Modal>

      <Modal
        open={priceModalOpen}
        title={editingPrice ? `Update Price — ${editingPrice.itemName}` : 'Create Official Market Price'}
        onClose={() => {
          setPriceModalOpen(false);
          setPriceAnalysis(null);
          setPriceDecision('');
          setModalError(null);
        }}
        footer={(
          <>
            <button type="button" className="btn btn-secondary" onClick={() => setPriceModalOpen(false)}>{t('cancel')}</button>
            <button type="submit" form="price-form" className="btn btn-primary">{t('save')}</button>
          </>
        )}
      >
        <ErrorAlert error={modalError} onDismiss={() => setModalError(null)} />
        <form id="price-form" onSubmit={handleSavePrice} className="form-grid">
          {!editingPrice && (
            <>
              <FormField label="Item Name">
                <input
                  className="form-input"
                  value={priceForm.itemName}
                  onChange={(e) => {
                    setPriceForm({ ...priceForm, itemName: e.target.value });
                    setPriceAnalysis(null);
                  }}
                  placeholder="e.g. White Teff, Maize..."
                  required
                />
              </FormField>
              <FormField label="Category">
                <SearchableSelect
                  allowEmpty={false}
                  searchable={false}
                  value={priceForm.category}
                  onChange={(val) => {
                    setPriceForm({ ...priceForm, category: val });
                    setPriceAnalysis(null);
                  }}
                  placeholder="Select Category"
                  options={['GRAIN', 'CASH_CROP', 'LIVESTOCK', 'BEEKEEPING', 'VEGETABLE', 'DAIRY', 'OTHER']}
                />
              </FormField>
              <FormField label="Unit">
                <input
                  className="form-input"
                  value={priceForm.unit}
                  onChange={(e) => {
                    setPriceForm({ ...priceForm, unit: e.target.value });
                    setPriceAnalysis(null);
                  }}
                  placeholder="kg, quintal, liter, head..."
                  required
                />
              </FormField>
              <FormField label="Currency">
                <input className="form-input" value={priceForm.currency} onChange={(e) => setPriceForm({ ...priceForm, currency: e.target.value })} />
              </FormField>
              <FormField label="Region">
                <SearchableSelect
                  value={priceForm.regionId}
                  onChange={(val) => {
                    setPriceForm({ ...priceForm, regionId: val, zoneId: '', woredaId: '' });
                    setPriceAnalysis(null);
                  }}
                  placeholder="National (All Regions)"
                  searchPlaceholder="Search region..."
                  options={regions.map((r) => ({ value: r.id, label: r.name }))}
                />
              </FormField>
              <FormField label="Zone">
                <SearchableSelect
                  value={priceForm.zoneId}
                  onChange={(val) => {
                    setPriceForm({ ...priceForm, zoneId: val, woredaId: '' });
                    setPriceAnalysis(null);
                  }}
                  placeholder="All Zones"
                  searchPlaceholder="Search zone..."
                  options={zonesForRegion(priceForm.regionId).map((z) => ({ value: z.id, label: z.name }))}
                />
              </FormField>
              <FormField label="Woreda" full>
                <SearchableSelect
                  value={priceForm.woredaId}
                  onChange={(val) => {
                    setPriceForm({ ...priceForm, woredaId: val });
                    setPriceAnalysis(null);
                  }}
                  placeholder="All Woredas"
                  searchPlaceholder="Search woreda..."
                  options={woredasForLocation(priceForm.regionId, priceForm.zoneId).map((w) => ({ value: w.id, label: w.name }))}
                />
              </FormField>
            </>
          )}

          {editingPrice && (
            <div className="full" style={{ padding: 10, borderRadius: 10, background: 'var(--bg-subtle)', fontSize: 13 }}>
              <strong>{editingPrice.itemName}</strong> ({editingPrice.category || 'General'}) • Unit: <strong>{editingPrice.unit}</strong> • Current: <strong>{editingPrice.price} {editingPrice.currency}</strong>
            </div>
          )}

          <div className="full market-suggest-trigger">
            <button
              type="button"
              className="btn btn-secondary btn-sm"
              onClick={handleAnalyzeOfficialPrice}
              disabled={priceAnalyzing}
            >
              {priceAnalyzing ? 'Analyzing Ethiopian market...' : 'Get System Market Suggestion'}
            </button>
          </div>

          {priceAnalysis && (
            <div className="full market-analysis-card">
              <div className="market-analysis-head">
                <div>
                  <div style={{ fontSize: 12, color: 'var(--text-secondary)' }}>System Ethiopian Market Suggestion</div>
                  <div style={{ fontSize: 20, fontWeight: 700, color: 'var(--brand-700)' }}>
                    {Number(priceAnalysis.suggestedPrice).toLocaleString()} {priceAnalysis.currency}
                  </div>
                  <div style={{ fontSize: 12, color: 'var(--text-muted)' }}>
                    Range: {Number(priceAnalysis.minEstimate).toLocaleString()} – {Number(priceAnalysis.maxEstimate).toLocaleString()} {priceAnalysis.currency}
                  </div>
                </div>
                <StatusBadge value={priceAnalysis.confidence === 'HIGH' ? 'ACTIVE' : 'PENDING'} label={`${priceAnalysis.confidence} CONFIDENCE`} />
              </div>
              <p style={{ margin: '8px 0 6px', fontSize: 12.5, color: 'var(--text-primary)' }}>{priceAnalysis.analysisSummary}</p>
              {priceAnalysis.factors?.length > 0 && (
                <ul className="market-analysis-factors">
                  {priceAnalysis.factors.map((f, idx) => <li key={idx}>{f}</li>)}
                </ul>
              )}
              <div className="market-analysis-actions">
                <button
                  type="button"
                  className="btn btn-primary btn-sm"
                  onClick={() => {
                    setPriceForm((prev) => ({
                      ...prev,
                      price: String(priceAnalysis.suggestedPrice),
                      reason: prev.reason || 'Approved system Ethiopian market analysis',
                    }));
                    setPriceDecision('APPROVED');
                    toast.success('System suggested price applied.');
                  }}
                >
                  {priceDecision === 'APPROVED' ? 'Approved & Applied ✓' : 'Approve & Use Price'}
                </button>
                <button
                  type="button"
                  className="btn btn-secondary btn-sm"
                  onClick={() => {
                    setPriceAnalysis(null);
                    setPriceDecision('REJECTED');
                  }}
                >
                  Reject & Enter Own
                </button>
              </div>
            </div>
          )}

          <FormField label="Price (ETB)" full>
            <input
              className="form-input"
              type="number"
              step="0.01"
              min="0.01"
              value={priceForm.price}
              onChange={(e) => setPriceForm({ ...priceForm, price: e.target.value })}
              placeholder={priceDecision === 'REJECTED' ? 'Enter your own custom price...' : 'Enter price or click Get System Market Suggestion'}
              required
            />
          </FormField>
          {editingPrice && (
            <FormField label="Reason" full>
              <input className="form-input" value={priceForm.reason} onChange={(e) => setPriceForm({ ...priceForm, reason: e.target.value })} />
            </FormField>
          )}
        </form>
      </Modal>

      <Modal
        open={suggestOpen}
        title="Suggest Market Price"
        onClose={() => {
          setSuggestOpen(false);
          setSuggestAnalysis(null);
          setSuggestDecision('');
          setModalError(null);
        }}
        footer={(
          <>
            <button type="button" className="btn btn-secondary" onClick={() => setSuggestOpen(false)}>{t('cancel')}</button>
            <button type="submit" form="suggest-form" className="btn btn-primary">{t('save')}</button>
          </>
        )}
      >
        <ErrorAlert error={modalError} onDismiss={() => setModalError(null)} />
        <form id="suggest-form" onSubmit={handleSubmitSuggestion} className="form-grid">
          <FormField label="Item Name">
            <input
              className="form-input"
              value={suggestForm.itemName}
              onChange={(e) => {
                setSuggestForm({ ...suggestForm, itemName: e.target.value });
                setSuggestAnalysis(null);
              }}
              placeholder="e.g. Red Teff, Honey..."
              required
            />
          </FormField>
          <FormField label="Category">
            <SearchableSelect
              allowEmpty={false}
              searchable={false}
              value={suggestForm.category}
              onChange={(val) => {
                setSuggestForm({ ...suggestForm, category: val });
                setSuggestAnalysis(null);
              }}
              placeholder="Select Category"
              options={['GRAIN', 'CASH_CROP', 'LIVESTOCK', 'BEEKEEPING', 'VEGETABLE', 'DAIRY', 'OTHER']}
            />
          </FormField>
          <FormField label="Unit">
            <input
              className="form-input"
              value={suggestForm.unit}
              onChange={(e) => {
                setSuggestForm({ ...suggestForm, unit: e.target.value });
                setSuggestAnalysis(null);
              }}
              required
            />
          </FormField>
          <FormField label="Region">
            <SearchableSelect
              value={suggestForm.regionId}
              onChange={(val) => {
                setSuggestForm({ ...suggestForm, regionId: val, zoneId: '', woredaId: '', kebeleId: '' });
                setSuggestAnalysis(null);
              }}
              placeholder="National (All Regions)"
              searchPlaceholder="Search region..."
              options={regions.map((r) => ({ value: r.id, label: r.name }))}
            />
          </FormField>
          <FormField label="Zone">
            <SearchableSelect
              value={suggestForm.zoneId}
              onChange={(val) => {
                setSuggestForm({ ...suggestForm, zoneId: val, woredaId: '', kebeleId: '' });
                setSuggestAnalysis(null);
              }}
              placeholder="All Zones"
              searchPlaceholder="Search zone..."
              options={zonesForRegion(suggestForm.regionId).map((z) => ({ value: z.id, label: z.name }))}
            />
          </FormField>
          <FormField label="Woreda">
            <SearchableSelect
              value={suggestForm.woredaId}
              onChange={(val) => {
                setSuggestForm({ ...suggestForm, woredaId: val, kebeleId: '' });
                setSuggestAnalysis(null);
              }}
              placeholder="All Woredas"
              searchPlaceholder="Search woreda..."
              options={woredasForLocation(suggestForm.regionId, suggestForm.zoneId).map((w) => ({ value: w.id, label: w.name }))}
            />
          </FormField>
          <FormField label="Kebele (Optional)" full>
            <SearchableSelect
              value={suggestForm.kebeleId}
              onChange={(val) => setSuggestForm({ ...suggestForm, kebeleId: val })}
              placeholder="Any Kebele"
              searchPlaceholder="Search kebele name or code..."
              options={(suggestForm.woredaId ? kebeles.filter((k) => k.woredaId === suggestForm.woredaId) : kebeles)
                .map((k) => ({ value: k.id, label: `${k.name} (${k.kebeleCode})` }))}
            />
          </FormField>

          <div className="full market-suggest-trigger">
            <button
              type="button"
              className="btn btn-secondary btn-sm"
              onClick={handleAnalyzeSuggestion}
              disabled={suggestAnalyzing}
            >
              {suggestAnalyzing ? 'Analyzing Ethiopian market...' : 'Get System Market Suggestion'}
            </button>
          </div>

          {suggestAnalysis && (
            <div className="full market-analysis-card">
              <div className="market-analysis-head">
                <div>
                  <div style={{ fontSize: 12, color: 'var(--text-secondary)' }}>System Ethiopian Market Suggestion</div>
                  <div style={{ fontSize: 20, fontWeight: 700, color: 'var(--brand-700)' }}>
                    {Number(suggestAnalysis.suggestedPrice).toLocaleString()} {suggestAnalysis.currency}
                  </div>
                  <div style={{ fontSize: 12, color: 'var(--text-muted)' }}>
                    Range: {Number(suggestAnalysis.minEstimate).toLocaleString()} – {Number(suggestAnalysis.maxEstimate).toLocaleString()} {suggestAnalysis.currency}
                  </div>
                </div>
                <StatusBadge value={suggestAnalysis.confidence === 'HIGH' ? 'ACTIVE' : 'PENDING'} label={`${suggestAnalysis.confidence} CONFIDENCE`} />
              </div>
              <p style={{ margin: '8px 0 6px', fontSize: 12.5, color: 'var(--text-primary)' }}>{suggestAnalysis.analysisSummary}</p>
              {suggestAnalysis.factors?.length > 0 && (
                <ul className="market-analysis-factors">
                  {suggestAnalysis.factors.map((f, idx) => <li key={idx}>{f}</li>)}
                </ul>
              )}
              <div className="market-analysis-actions">
                <button
                  type="button"
                  className="btn btn-primary btn-sm"
                  onClick={() => {
                    setSuggestForm((prev) => ({ ...prev, suggestedPrice: String(suggestAnalysis.suggestedPrice) }));
                    setSuggestDecision('APPROVED');
                    toast.success('System suggested price applied.');
                  }}
                >
                  {suggestDecision === 'APPROVED' ? 'Approved & Applied ✓' : 'Approve & Use Price'}
                </button>
                <button
                  type="button"
                  className="btn btn-secondary btn-sm"
                  onClick={() => {
                    setSuggestAnalysis(null);
                    setSuggestDecision('REJECTED');
                  }}
                >
                  Reject & Enter Own
                </button>
              </div>
            </div>
          )}

          <FormField label="Suggested Price (ETB)" full>
            <input
              className="form-input"
              type="number"
              step="0.01"
              min="0.01"
              value={suggestForm.suggestedPrice}
              onChange={(e) => setSuggestForm({ ...suggestForm, suggestedPrice: e.target.value })}
              placeholder={suggestDecision === 'REJECTED' ? 'Enter your own suggested price...' : 'Enter price or click Get System Market Suggestion'}
              required
            />
          </FormField>
        </form>
      </Modal>

      <Modal open={historyOpen} title={`Price History — ${historyTitle}`} onClose={() => setHistoryOpen(false)}>
        <DataTable
          rows={history}
          columns={[
            { key: 'oldPrice', label: 'Old Price', numeric: true },
            { key: 'newPrice', label: 'New Price', numeric: true },
            { key: 'reason', label: 'Reason' },
            { key: 'changedAt', label: 'Changed At' },
          ]}
        />
      </Modal>
    </div>
  );
}
