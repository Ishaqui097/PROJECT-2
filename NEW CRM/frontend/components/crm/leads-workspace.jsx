'use client';

import Link from 'next/link';
import { useEffect, useState } from 'react';
import LeadForm from './lead-form';
import { crmRequest, formatDate } from '../../lib/crm-client';

const STATUS_LABELS = {
  NEW: 'New',
  CONTACTED: 'Contacted',
  QUALIFIED: 'Qualified',
  UNQUALIFIED: 'Unqualified',
  CONVERTED: 'Converted',
};

export default function LeadsWorkspace() {
  const [result, setResult] = useState(null);
  const [companies, setCompanies] = useState([]);
  const [subject, setSubject] = useState('');
  const [searchText, setSearchText] = useState('');
  const [query, setQuery] = useState('');
  const [status, setStatus] = useState('');
  const [priority, setPriority] = useState('');
  const [page, setPage] = useState(0);
  const [sort, setSort] = useState('updatedAt');
  const [direction, setDirection] = useState('desc');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [toast, setToast] = useState('');
  const [dialog, setDialog] = useState(null);
  const [refreshKey, setRefreshKey] = useState(0);

  useEffect(() => {
    const controller = new AbortController();
    const params = new URLSearchParams({ page: String(page), size: '20', sort, direction });
    if (query) params.set('q', query);
    if (status) params.set('status', status);
    if (priority) params.set('priority', priority);
    crmRequest(`leads?${params}`, { signal: controller.signal })
      .then((data) => { setResult(data); setError(''); })
      .catch((requestError) => { if (requestError.name !== 'AbortError') { setError(requestError.message); setResult(null); } })
      .finally(() => { if (!controller.signal.aborted) setLoading(false); });
    return () => controller.abort();
  }, [page, query, status, priority, sort, direction, refreshKey]);

  useEffect(() => {
    let active = true;
    Promise.all([
      crmRequest('companies?page=0&size=100&sort=name&direction=asc'),
      crmRequest('session'),
    ]).then(([companyPage, session]) => {
      if (active) { setCompanies(companyPage.content || []); setSubject(session.subject || ''); }
    }).catch(() => {});
    return () => { active = false; };
  }, []);

  useEffect(() => {
    if (toast) {
      const timer = setTimeout(() => setToast(''), 2800);
      return () => clearTimeout(timer);
    }
  }, [toast]);

  function applySearch(event) {
    event.preventDefault();
    const nextQuery = searchText.trim();
    if (nextQuery === query && page === 0) return;
    setLoading(true);
    setPage(0);
    setQuery(nextQuery);
  }

  function sortBy(field) {
    setLoading(true);
    setDirection(sort === field && direction === 'asc' ? 'desc' : 'asc');
    setSort(field);
    setPage(0);
  }

  function saved(record, message) {
    setDialog(null);
    setToast(message);
    setLoading(true);
    setRefreshKey((value) => value + 1);
  }

  async function remove(lead) {
    if (!window.confirm(`Delete lead ${lead.fullName}? This action cannot be undone.`)) return;
    setError('');
    try {
      await crmRequest(`leads/${lead.id}`, { method: 'DELETE' });
      setToast('Lead deleted.');
      setLoading(true);
      setRefreshKey((value) => value + 1);
    } catch (requestError) {
      setError(requestError.message);
    }
  }

  return (
    <section className="crm-page" aria-labelledby="leads-heading">
      <div className="crm-page-heading">
        <div>
          <p className="eyebrow">PIPELINE ENTRY</p>
          <h1 id="leads-heading">Leads</h1>
          <p className="muted">
            Qualify prospects and convert them into contacts and companies.
            {result ? ` · ${result.totalElements} lead${result.totalElements === 1 ? '' : 's'}` : ''}
          </p>
        </div>
        <button className="primary-button" type="button" onClick={() => setDialog({ initial: null })}>
          ＋ New lead
        </button>
      </div>

      <div className="toolbar-card">
        <form className="search-form" onSubmit={applySearch}>
          <label className="sr-only" htmlFor="lead-search">Search leads</label>
          <input
            id="lead-search"
            type="search"
            placeholder="Search name, email, phone, company…"
            value={searchText}
            onChange={(e) => setSearchText(e.target.value)}
          />
          <button className="secondary-button" type="submit">Search</button>
        </form>
        <label className="filter-label">
          Status
          <select value={status} onChange={(e) => { setLoading(true); setStatus(e.target.value); setPage(0); }}>
            <option value="">All statuses</option>
            <option value="NEW">New</option>
            <option value="CONTACTED">Contacted</option>
            <option value="QUALIFIED">Qualified</option>
            <option value="UNQUALIFIED">Unqualified</option>
            <option value="CONVERTED">Converted</option>
          </select>
        </label>
        <label className="filter-label">
          Priority
          <select value={priority} onChange={(e) => { setLoading(true); setPriority(e.target.value); setPage(0); }}>
            <option value="">All priorities</option>
            <option value="LOW">Low</option>
            <option value="MEDIUM">Medium</option>
            <option value="HIGH">High</option>
            <option value="URGENT">Urgent</option>
          </select>
        </label>
      </div>

      {toast && <p className="success-banner" role="status">{toast}</p>}
      {error && <div className="error-banner" role="alert">{error}</div>}

      <div className="table-card">
        {loading ? (
          <div className="loading-state" role="status"><span className="spinner" />Loading leads…</div>
        ) : result?.content?.length ? (
          <>
            <div className="table-scroll">
              <table>
                <thead>
                  <tr>
                    <th><button className="sort-button" onClick={() => sortBy('lastName')}>Name {sort === 'lastName' ? (direction === 'asc' ? '↑' : '↓') : ''}</button></th>
                    <th>Company</th>
                    <th>Contact details</th>
                    <th><button className="sort-button" onClick={() => sortBy('score')}>Score {sort === 'score' ? (direction === 'asc' ? '↑' : '↓') : ''}</button></th>
                    <th><button className="sort-button" onClick={() => sortBy('priority')}>Priority {sort === 'priority' ? (direction === 'asc' ? '↑' : '↓') : ''}</button></th>
                    <th><button className="sort-button" onClick={() => sortBy('status')}>Status {sort === 'status' ? (direction === 'asc' ? '↑' : '↓') : ''}</button></th>
                    <th>Owner</th>
                    <th><button className="sort-button" onClick={() => sortBy('updatedAt')}>Updated {sort === 'updatedAt' ? (direction === 'asc' ? '↑' : '↓') : ''}</button></th>
                    <th><span className="sr-only">Actions</span></th>
                  </tr>
                </thead>
                <tbody>
                  {result.content.map((lead) => (
                    <tr key={lead.id}>
                      <td>
                        <Link className="record-primary" href={`/leads/${lead.id}`}>{lead.fullName}</Link>
                        <span className="record-secondary">{lead.jobTitle || lead.source || 'No title'}</span>
                      </td>
                      <td>
                        {lead.companyId ? (
                          <Link className="text-link" href={`/companies/${lead.companyId}`}>{lead.companyName}</Link>
                        ) : (
                          lead.companyName || <span className="muted">—</span>
                        )}
                      </td>
                      <td>
                        <span>{lead.email || '—'}</span>
                        <span className="record-secondary">{lead.phone || 'No phone'}</span>
                      </td>
                      <td><strong>{lead.score}</strong></td>
                      <td>{lead.priority}</td>
                      <td>
                        <span className={`status-tag ${lead.status === 'UNQUALIFIED' ? 'status-inactive' : 'status-active'}`}>
                          {STATUS_LABELS[lead.status] || lead.status}
                        </span>
                      </td>
                      <td>{lead.ownerSubject || <span className="muted">Unassigned</span>}</td>
                      <td className="muted">{formatDate(lead.updatedAt)}</td>
                      <td>
                        <div className="row-actions">
                          <Link className="quiet-button" href={`/leads/${lead.id}`}>View</Link>
                          {lead.status !== 'CONVERTED' && (
                            <button className="quiet-button" type="button" onClick={() => setDialog({ initial: lead })}>Edit</button>
                          )}
                          <button className="quiet-button danger-text" type="button" onClick={() => remove(lead)}>Delete</button>
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            <footer className="pagination">
              <span>{result.totalElements} lead{result.totalElements === 1 ? '' : 's'}</span>
              <div>
                <button className="secondary-button" disabled={result.first} onClick={() => { setLoading(true); setPage((value) => Math.max(0, value - 1)); }}>Previous</button>
                <span>Page {result.page + 1} of {Math.max(1, result.totalPages)}</span>
                <button className="secondary-button" disabled={result.last} onClick={() => { setLoading(true); setPage((value) => value + 1); }}>Next</button>
              </div>
            </footer>
          </>
        ) : (
          <div className="empty-state">
            <span className="empty-icon">◇</span>
            <h2>{query || status || priority ? 'No matching leads' : 'No leads yet'}</h2>
            <p>{query || status || priority ? 'Try another search or clear a filter.' : 'Add a lead to start qualifying and converting prospects.'}</p>
            {!query && !status && !priority && (
              <button className="primary-button" onClick={() => setDialog({ initial: null })}>Create first lead</button>
            )}
          </div>
        )}
      </div>

      {dialog && (
        <LeadForm
          initial={dialog.initial}
          companies={companies}
          currentSubject={subject}
          onClose={() => setDialog(null)}
          onSaved={saved}
        />
      )}
    </section>
  );
}
