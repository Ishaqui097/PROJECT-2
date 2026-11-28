'use client';

import Link from 'next/link';
import { useEffect, useState } from 'react';
import DealForm, { DEAL_STAGES } from './deal-form';
import { crmRequest, formatDate } from '../../lib/crm-client';

function formatMoney(value, currency = 'USD') {
  return new Intl.NumberFormat(undefined, { style: 'currency', currency, maximumFractionDigits: 0 }).format(Number(value || 0));
}

export default function DealsWorkspace() {
  const [view, setView] = useState('board'); // 'board' | 'list'
  const [boardDeals, setBoardDeals] = useState([]);
  const [result, setResult] = useState(null);
  const [companies, setCompanies] = useState([]);
  const [contacts, setContacts] = useState([]);
  const [subject, setSubject] = useState('');
  const [searchText, setSearchText] = useState('');
  const [query, setQuery] = useState('');
  const [stageFilter, setStageFilter] = useState('');
  const [page, setPage] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [toast, setToast] = useState('');
  const [dialog, setDialog] = useState(null);
  const [refreshKey, setRefreshKey] = useState(0);

  useEffect(() => {
    const controller = new AbortController();
    const params = new URLSearchParams({ page: String(page), size: '20', sort: 'updatedAt', direction: 'desc' });
    if (query) params.set('q', query);
    if (stageFilter) params.set('stage', stageFilter);
    Promise.all([
      crmRequest('deals/board', { signal: controller.signal }),
      crmRequest(`deals?${params}`, { signal: controller.signal }),
    ])
      .then(([board, paged]) => {
        setBoardDeals(Array.isArray(board) ? board : []);
        setResult(paged);
        setError('');
      })
      .catch((err) => { if (err.name !== 'AbortError') setError(err.message); })
      .finally(() => { if (!controller.signal.aborted) setLoading(false); });
    return () => controller.abort();
  }, [page, query, stageFilter, refreshKey]);

  useEffect(() => {
    Promise.all([
      crmRequest('companies?page=0&size=100&sort=name&direction=asc'),
      crmRequest('contacts?page=0&size=100&sort=lastName&direction=asc'),
      crmRequest('session'),
    ]).then(([co, ct, sess]) => {
      setCompanies(co.content || []);
      setContacts(ct.content || []);
      setSubject(sess.subject || '');
    }).catch(() => {});
  }, []);

  useEffect(() => {
    if (toast) { const t = setTimeout(() => setToast(''), 2800); return () => clearTimeout(t); }
  }, [toast]);

  function applySearch(e) {
    e.preventDefault();
    const next = searchText.trim();
    if (next === query && page === 0) return;
    setLoading(true);
    setPage(0);
    setQuery(next);
  }

  function saved(record, msg) {
    setDialog(null);
    setToast(msg);
    setLoading(true);
    setRefreshKey((v) => v + 1);
  }

  async function moveStage(deal, nextStage) {
    setError('');
    try {
      await crmRequest(`deals/${deal.id}/stage`, {
        method: 'POST',
        body: JSON.stringify({ stage: nextStage }),
      });
      setToast(`Moved "${deal.title}" to ${nextStage.replace('_', ' ')}.`);
      setRefreshKey((v) => v + 1);
    } catch (err) {
      setError(err.message);
    }
  }

  async function remove(deal) {
    if (!window.confirm(`Delete deal "${deal.title}"? This action cannot be undone.`)) return;
    setError('');
    try {
      await crmRequest(`deals/${deal.id}`, { method: 'DELETE' });
      setToast('Deal deleted.');
      setLoading(true);
      setRefreshKey((v) => v + 1);
    } catch (err) {
      setError(err.message);
    }
  }

  const totalOpenValue = boardDeals
    .filter((d) => d.stage !== 'CLOSED_WON' && d.stage !== 'CLOSED_LOST')
    .reduce((acc, d) => acc + Number(d.amount || 0), 0);

  return (
    <section className="crm-page" aria-labelledby="deals-heading">
      <div className="crm-page-heading">
        <div>
          <p className="eyebrow">OPPORTUNITIES</p>
          <h1 id="deals-heading">Deals &amp; Pipeline</h1>
          <p className="muted">
            Track revenue opportunities across stages. · {boardDeals.length} deal{boardDeals.length === 1 ? '' : 's'} · Open pipeline {formatMoney(totalOpenValue)}
          </p>
        </div>
        <div style={{ display: 'flex', gap: '8px', alignItems: 'center' }}>
          <button className={view === 'board' ? 'secondary-button' : 'quiet-button'} type="button" onClick={() => setView('board')}>Pipeline board</button>
          <button className={view === 'list' ? 'secondary-button' : 'quiet-button'} type="button" onClick={() => setView('list')}>List view</button>
          <button className="primary-button" type="button" onClick={() => setDialog({ initial: null })}>＋ New deal</button>
        </div>
      </div>

      <div className="toolbar-card">
        <form className="search-form" onSubmit={applySearch}>
          <label className="sr-only" htmlFor="deal-search">Search deals</label>
          <input id="deal-search" type="search" placeholder="Search deal title, company, or contact…" value={searchText} onChange={(e) => setSearchText(e.target.value)} />
          <button className="secondary-button" type="submit">Search</button>
        </form>
        <label className="filter-label">
          Stage
          <select value={stageFilter} onChange={(e) => { setLoading(true); setStageFilter(e.target.value); setPage(0); }}>
            <option value="">All stages</option>
            {DEAL_STAGES.map((s) => <option key={s.value} value={s.value}>{s.label}</option>)}
          </select>
        </label>
      </div>

      {toast && <p className="success-banner" role="status">{toast}</p>}
      {error && <div className="error-banner" role="alert">{error}</div>}

      {loading ? (
        <div className="table-card"><div className="loading-state" role="status"><span className="spinner" />Loading deals…</div></div>
      ) : view === 'board' ? (
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(220px, 1fr))', gap: '12px', alignItems: 'start' }}>
          {DEAL_STAGES.map((stage) => {
            const stageDeals = boardDeals.filter((d) => d.stage === stage.value && (!query || d.title.toLowerCase().includes(query.toLowerCase())));
            const stageSum = stageDeals.reduce((sum, d) => sum + Number(d.amount || 0), 0);
            return (
              <div key={stage.value} className="detail-card" style={{ padding: '14px', display: 'grid', gap: '10px' }}>
                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'baseline', borderBottom: '1px solid #eef2f4', paddingBottom: '8px' }}>
                  <strong style={{ fontSize: '12px' }}>{stage.label}</strong>
                  <span className="muted" style={{ fontSize: '11px' }}>{stageDeals.length} · {formatMoney(stageSum)}</span>
                </div>
                {stageDeals.length ? stageDeals.map((deal) => (
                  <div key={deal.id} style={{ padding: '10px', border: '1px solid #e4eaed', borderRadius: '8px', background: '#fff', display: 'grid', gap: '6px' }}>
                    <Link className="record-primary" href={`/deals/${deal.id}`}>{deal.title}</Link>
                    <div className="muted" style={{ fontSize: '12px' }}>
                      {formatMoney(deal.amount, deal.currency)} · {deal.probability}%
                    </div>
                    {deal.companyName && <div className="muted" style={{ fontSize: '11px' }}>{deal.companyName}</div>}
                    <select
                      aria-label={`Stage for ${deal.title}`}
                      value={deal.stage}
                      onChange={(e) => moveStage(deal, e.target.value)}
                      style={{ fontSize: '11px', padding: '4px 6px', borderRadius: '5px', border: '1px solid #dfe4e7' }}
                    >
                      {DEAL_STAGES.map((opt) => <option key={opt.value} value={opt.value}>{opt.label}</option>)}
                    </select>
                  </div>
                )) : <p className="muted" style={{ fontSize: '12px', margin: 0 }}>No deals</p>}
              </div>
            );
          })}
        </div>
      ) : (
        <div className="table-card">
          {result?.content?.length ? (
            <>
              <div className="table-scroll">
                <table>
                  <thead>
                    <tr>
                      <th>Deal</th><th>Company</th><th>Stage</th><th>Amount</th><th>Weighted</th><th>Close date</th><th>Owner</th><th><span className="sr-only">Actions</span></th>
                    </tr>
                  </thead>
                  <tbody>
                    {result.content.map((deal) => (
                      <tr key={deal.id}>
                        <td><Link className="record-primary" href={`/deals/${deal.id}`}>{deal.title}</Link><span className="record-secondary">{deal.contactName || 'No primary contact'}</span></td>
                        <td>{deal.companyId ? <Link className="text-link" href={`/companies/${deal.companyId}`}>{deal.companyName}</Link> : <span className="muted">—</span>}</td>
                        <td><span className={`status-tag ${deal.stage === 'CLOSED_LOST' ? 'status-inactive' : 'status-active'}`}>{deal.stage.replace('_', ' ')}</span></td>
                        <td>{formatMoney(deal.amount, deal.currency)}</td>
                        <td className="muted">{formatMoney(deal.weightedAmount, deal.currency)} ({deal.probability}%)</td>
                        <td className="muted">{deal.expectedCloseDate || '—'}</td>
                        <td>{deal.ownerSubject || <span className="muted">Unassigned</span>}</td>
                        <td><div className="row-actions"><Link className="quiet-button" href={`/deals/${deal.id}`}>View</Link><button className="quiet-button" type="button" onClick={() => setDialog({ initial: deal })}>Edit</button><button className="quiet-button danger-text" type="button" onClick={() => remove(deal)}>Delete</button></div></td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
              <footer className="pagination">
                <span>{result.totalElements} deal{result.totalElements === 1 ? '' : 's'}</span>
                <div>
                  <button className="secondary-button" disabled={result.first} onClick={() => { setLoading(true); setPage((v) => Math.max(0, v - 1)); }}>Previous</button>
                  <span>Page {result.page + 1} of {Math.max(1, result.totalPages)}</span>
                  <button className="secondary-button" disabled={result.last} onClick={() => { setLoading(true); setPage((v) => v + 1); }}>Next</button>
                </div>
              </footer>
            </>
          ) : (
            <div className="empty-state">
              <span className="empty-icon">↗</span>
              <h2>No deals yet</h2>
              <p>Create your first deal to track pipeline value and close dates.</p>
              <button className="primary-button" onClick={() => setDialog({ initial: null })}>Create first deal</button>
            </div>
          )}
        </div>
      )}

      {dialog && (
        <DealForm
          initial={dialog.initial}
          companies={companies}
          contacts={contacts}
          currentSubject={subject}
          onClose={() => setDialog(null)}
          onSaved={saved}
        />
      )}
    </section>
  );
}
