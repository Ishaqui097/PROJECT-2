'use client';

import Link from 'next/link';
import { useEffect, useMemo, useState } from 'react';
import DealForm, { DEAL_STAGES } from './deal-form';
import { crmRequest } from '../../lib/crm-client';
import { getCategoryOptions, useCrmSettings } from '../../lib/crm-settings';

function formatMoney(value, currency = 'USD') {
  return new Intl.NumberFormat(undefined, { style: 'currency', currency, maximumFractionDigits: 0 }).format(Number(value || 0));
}

export default function PipelinesWorkspace() {
  const settings = useCrmSettings();
  const currency = settings?.workspaceSettings?.defaultCurrency || 'USD';
  const defaultPipeline = settings?.workspaceSettings?.defaultPipelineName || 'Sales Pipeline';

  const stageColumns = useMemo(() => {
    const dynamic = getCategoryOptions(settings, 'DEAL_STAGE', []).map((s) => ({
      value: s.optionKey,
      label: s.label,
      prob: s.probability ?? 20,
    }));
    return dynamic.length ? dynamic : DEAL_STAGES;
  }, [settings]);

  const [deals, setDeals] = useState([]);
  const [companies, setCompanies] = useState([]);
  const [contacts, setContacts] = useState([]);
  const [subject, setSubject] = useState('');
  const [selectedPipeline, setSelectedPipeline] = useState('');
  const [customPipelines, setCustomPipelines] = useState([]);
  const [newPipelineName, setNewPipelineName] = useState('');
  const [draggingId, setDraggingId] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [toast, setToast] = useState('');
  const [dialogOpen, setDialogOpen] = useState(false);
  const [refreshKey, setRefreshKey] = useState(0);

  useEffect(() => {
    const controller = new AbortController();
    crmRequest('deals/board', { signal: controller.signal })
      .then((data) => { setDeals(Array.isArray(data) ? data : []); setError(''); })
      .catch((err) => { if (err.name !== 'AbortError') setError(err.message); })
      .finally(() => { if (!controller.signal.aborted) setLoading(false); });
    return () => controller.abort();
  }, [refreshKey]);

  useEffect(() => {
    Promise.all([
      crmRequest('companies?page=0&size=100&sort=name&direction=asc').catch(() => ({ content: [] })),
      crmRequest('contacts?page=0&size=100&sort=lastName&direction=asc').catch(() => ({ content: [] })),
      crmRequest('session').catch(() => ({ subject: '' })),
    ]).then(([co, ct, sess]) => {
      setCompanies(co.content || []);
      setContacts(ct.content || []);
      setSubject(sess.subject || '');
    });
  }, []);

  useEffect(() => {
    if (toast) { const t = setTimeout(() => setToast(''), 2800); return () => clearTimeout(t); }
  }, [toast]);

  const pipelineNames = useMemo(() => {
    const set = new Set([defaultPipeline, ...customPipelines]);
    for (const d of deals) {
      if (d.pipelineName) set.add(d.pipelineName);
    }
    return Array.from(set);
  }, [deals, defaultPipeline, customPipelines]);

  const activePipeline = selectedPipeline || pipelineNames[0] || defaultPipeline;
  const pipelineDeals = deals.filter((d) => (d.pipelineName || defaultPipeline) === activePipeline);

  const openValue = pipelineDeals
    .filter((d) => d.stage !== 'CLOSED_WON' && d.stage !== 'CLOSED_LOST')
    .reduce((sum, d) => sum + Number(d.amount || 0), 0);
  const weightedValue = pipelineDeals
    .filter((d) => d.stage !== 'CLOSED_WON' && d.stage !== 'CLOSED_LOST')
    .reduce((sum, d) => sum + Number(d.weightedAmount || 0), 0);
  const wonValue = pipelineDeals
    .filter((d) => d.stage === 'CLOSED_WON')
    .reduce((sum, d) => sum + Number(d.amount || 0), 0);

  async function moveStage(dealId, nextStage) {
    setError('');
    try {
      await crmRequest(`deals/${dealId}/stage`, {
        method: 'POST',
        body: JSON.stringify({ stage: nextStage }),
      });
      setToast(`Deal moved to ${nextStage.replace('_', ' ')}.`);
      setRefreshKey((v) => v + 1);
    } catch (err) {
      setError(err.message);
    }
  }

  function handleAddPipeline(e) {
    e.preventDefault();
    const trimmed = newPipelineName.trim();
    if (!trimmed) return;
    if (!customPipelines.includes(trimmed)) {
      setCustomPipelines((prev) => [...prev, trimmed]);
    }
    setSelectedPipeline(trimmed);
    setNewPipelineName('');
    setToast(`Switched to pipeline "${trimmed}". Add a deal to persist it.`);
  }

  return (
    <section className="crm-page" aria-labelledby="pipelines-heading">
      <div className="crm-page-heading">
        <div>
          <p className="eyebrow">SALES PIPELINES</p>
          <h1 id="pipelines-heading">{activePipeline}</h1>
          <p className="muted">
            {pipelineDeals.length} deal{pipelineDeals.length === 1 ? '' : 's'} · Open {formatMoney(openValue, currency)} · Weighted {formatMoney(weightedValue, currency)} · Won {formatMoney(wonValue, currency)}
          </p>
        </div>
        <div style={{ display: 'flex', gap: '8px', flexWrap: 'wrap' }}>
          <Link className="secondary-button" href="/settings">Configure stages</Link>
          <button className="primary-button" type="button" onClick={() => setDialogOpen(true)}>＋ New deal</button>
        </div>
      </div>

      <div className="toolbar-card" style={{ flexWrap: 'wrap' }}>
        <label className="filter-label">
          Active pipeline
          <select value={activePipeline} onChange={(e) => setSelectedPipeline(e.target.value)}>
            {pipelineNames.map((name) => <option key={name} value={name}>{name}</option>)}
          </select>
        </label>
        <form onSubmit={handleAddPipeline} style={{ display: 'flex', gap: '8px', alignItems: 'end', marginLeft: 'auto' }}>
          <label className="filter-label">
            New pipeline
            <input maxLength={80} placeholder="e.g. Enterprise Pipeline" value={newPipelineName} onChange={(e) => setNewPipelineName(e.target.value)} />
          </label>
          <button className="secondary-button" type="submit" disabled={!newPipelineName.trim()}>Create pipeline</button>
        </form>
      </div>

      {toast && <p className="success-banner" role="status">{toast}</p>}
      {error && <div className="error-banner" role="alert">{error}</div>}

      {loading ? (
        <div className="table-card"><div className="loading-state" role="status"><span className="spinner" />Loading pipeline board…</div></div>
      ) : (
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(220px, 1fr))', gap: '12px', alignItems: 'start' }}>
          {stageColumns.map((stage) => {
            const stageDeals = pipelineDeals.filter((d) => d.stage === stage.value);
            const stageSum = stageDeals.reduce((sum, d) => sum + Number(d.amount || 0), 0);
            return (
              <div
                key={stage.value}
                className="detail-card"
                style={{ padding: '14px', display: 'grid', gap: '10px', minHeight: '220px' }}
                onDragOver={(e) => e.preventDefault()}
                onDrop={() => {
                  if (draggingId) {
                    moveStage(draggingId, stage.value);
                    setDraggingId(null);
                  }
                }}
              >
                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'baseline', borderBottom: '1px solid #eef2f4', paddingBottom: '8px' }}>
                  <strong style={{ fontSize: '12px' }}>{stage.label} ({stage.prob}%)</strong>
                  <span className="muted" style={{ fontSize: '11px' }}>{stageDeals.length} · {formatMoney(stageSum, currency)}</span>
                </div>
                {stageDeals.length ? stageDeals.map((deal) => (
                  <div
                    key={deal.id}
                    draggable
                    onDragStart={() => setDraggingId(deal.id)}
                    onDragEnd={() => setDraggingId(null)}
                    style={{
                      padding: '10px',
                      border: '1px solid #e4eaed',
                      borderRadius: '8px',
                      background: '#fff',
                      display: 'grid',
                      gap: '6px',
                      cursor: 'grab',
                    }}
                  >
                    <Link className="record-primary" href={`/deals/${deal.id}`}>{deal.title}</Link>
                    <div className="muted" style={{ fontSize: '12px' }}>
                      {formatMoney(deal.amount, deal.currency)} · {deal.probability}%
                    </div>
                    {deal.companyName && <div className="muted" style={{ fontSize: '11px' }}>{deal.companyName}</div>}
                    <select
                      aria-label={`Move ${deal.title} stage`}
                      value={deal.stage}
                      onChange={(e) => moveStage(deal.id, e.target.value)}
                      style={{ fontSize: '11px', padding: '4px 6px', borderRadius: '5px', border: '1px solid #dfe4e7' }}
                    >
                      {stageColumns.map((opt) => <option key={opt.value} value={opt.value}>{opt.label}</option>)}
                    </select>
                  </div>
                )) : (
                  <p className="muted" style={{ fontSize: '12px', margin: 0 }}>Drop a deal here</p>
                )}
              </div>
            );
          })}
        </div>
      )}

      {dialogOpen && (
        <DealForm
          initial={{ pipelineName: activePipeline }}
          companies={companies}
          contacts={contacts}
          currentSubject={subject}
          onClose={() => setDialogOpen(false)}
          onSaved={(rec, msg) => {
            setDialogOpen(false);
            setToast(msg);
            setRefreshKey((v) => v + 1);
          }}
        />
      )}
    </section>
  );
}
