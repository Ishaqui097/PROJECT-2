'use client';

import Link from 'next/link';
import { useEffect, useState } from 'react';
import CompanyForm from './company-form';
import { crmRequest, formatDate } from '../../lib/crm-client';

export default function CompaniesWorkspace() {
  const [result, setResult] = useState(null);
  const [searchText, setSearchText] = useState('');
  const [query, setQuery] = useState('');
  const [status, setStatus] = useState('');
  const [industryText, setIndustryText] = useState('');
  const [industry, setIndustry] = useState('');
  const [page, setPage] = useState(0);
  const [sort, setSort] = useState('name');
  const [direction, setDirection] = useState('asc');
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
    if (industry) params.set('industry', industry);
    crmRequest(`companies?${params}`, { signal: controller.signal })
      .then((data) => { setResult(data); setError(''); })
      .catch((requestError) => { if (requestError.name !== 'AbortError') { setError(requestError.message); setResult(null); } })
      .finally(() => { if (!controller.signal.aborted) setLoading(false); });
    return () => controller.abort();
  }, [page, query, status, industry, sort, direction, refreshKey]);
  useEffect(() => { if (toast) { const timer = setTimeout(() => setToast(''), 2800); return () => clearTimeout(timer); } }, [toast]);
  function applySearch(event) {
    event.preventDefault();
    const nextQuery = searchText.trim();
    if (nextQuery === query && page === 0) return;
    setLoading(true);
    setPage(0);
    setQuery(nextQuery);
  }
  function sortBy(field) { setLoading(true); setDirection(sort === field && direction === 'asc' ? 'desc' : 'asc'); setSort(field); setPage(0); }
  function saved(record, message) { setDialog(null); setToast(message); setLoading(true); setRefreshKey((value) => value + 1); }
  async function remove(company) {
    if (!window.confirm(`Delete ${company.name}? Companies with associated contacts cannot be deleted.`)) return;
    setError('');
    try { await crmRequest(`companies/${company.id}`, { method: 'DELETE' }); setToast('Company deleted.'); setLoading(true); setRefreshKey((value) => value + 1); }
    catch (requestError) { setError(requestError.message); }
  }

  return <section className="crm-page" aria-labelledby="companies-heading">
    <div className="crm-page-heading"><div><p className="eyebrow">ORGANIZATIONS</p><h1 id="companies-heading">Companies</h1><p className="muted">See the organizations and people connected to your work.{result ? ` · ${result.totalElements} compan${result.totalElements === 1 ? 'y' : 'ies'}` : ''}</p></div><button className="primary-button" type="button" onClick={() => setDialog({ initial: null })}>＋ New company</button></div>
    <div className="toolbar-card"><form className="search-form" onSubmit={applySearch}><label className="sr-only" htmlFor="company-search">Search companies</label><input id="company-search" type="search" placeholder="Search company, industry or website…" value={searchText} onChange={(e) => setSearchText(e.target.value)} /><button className="secondary-button" type="submit">Search</button></form><label className="filter-label">Status<select value={status} onChange={(e) => { setLoading(true); setStatus(e.target.value); setPage(0); }}><option value="">All statuses</option><option value="ACTIVE">Active</option><option value="INACTIVE">Inactive</option></select></label><label className="filter-label industry-filter">Industry<input value={industryText} maxLength={120} placeholder="Any industry" onChange={(e) => setIndustryText(e.target.value)} /></label><button className="secondary-button" type="button" onClick={() => { const nextIndustry = industryText.trim(); if (nextIndustry === industry && page === 0) return; setLoading(true); setIndustry(nextIndustry); setPage(0); }}>Apply filters</button></div>
    {toast && <p className="success-banner" role="status">{toast}</p>}
    {error && <div className="error-banner" role="alert">{error}{error.includes('Sign in') && ' Use Local sign in in the top bar for local development.'}</div>}
    <div className="table-card">
      {loading ? <div className="loading-state" role="status"><span className="spinner" />Loading companies…</div>
        : result?.content?.length ? <><div className="table-scroll"><table><thead><tr>
          <th><button className="sort-button" onClick={() => sortBy('name')}>Company {sort === 'name' ? (direction === 'asc' ? '↑' : '↓') : ''}</button></th>
          <th><button className="sort-button" onClick={() => sortBy('industry')}>Industry {sort === 'industry' ? (direction === 'asc' ? '↑' : '↓') : ''}</button></th>
          <th>Location</th><th>Size</th><th>Contacts</th><th>Owner</th><th><button className="sort-button" onClick={() => sortBy('status')}>Status {sort === 'status' ? (direction === 'asc' ? '↑' : '↓') : ''}</button></th>
          <th><button className="sort-button" onClick={() => sortBy('createdAt')}>Created {sort === 'createdAt' ? (direction === 'asc' ? '↑' : '↓') : ''}</button></th><th><span className="sr-only">Actions</span></th>
        </tr></thead><tbody>{result.content.map((company) => <tr key={company.id}>
          <td><Link className="record-primary" href={`/companies/${company.id}`}>{company.name}</Link>{company.website && <a className="record-secondary website-link" href={company.website} target="_blank" rel="noreferrer">{company.website}</a>}</td>
          <td>{company.industry || <span className="muted">—</span>}</td>
          <td>{[company.city, company.state, company.country].filter(Boolean).join(', ') || <span className="muted">—</span>}</td>
          <td>{company.companySize ? company.companySize.toLowerCase() : <span className="muted">—</span>}</td>
          <td>{company.contactCount ?? 0}</td>
          <td>{company.ownerSubject ? <span>{company.ownerSubject}</span> : <span className="muted">Unassigned</span>}</td>
          <td><span className={`status-tag ${company.status === 'ACTIVE' ? 'status-active' : 'status-inactive'}`}>{company.status === 'ACTIVE' ? 'Active' : 'Inactive'}</span></td>
          <td className="muted">{formatDate(company.createdAt)}</td>
          <td><div className="row-actions"><Link className="quiet-button" href={`/companies/${company.id}`}>View</Link><button className="quiet-button" type="button" onClick={() => setDialog({ initial: company })}>Edit</button><button className="quiet-button danger-text" type="button" onClick={() => remove(company)}>Delete</button></div></td>
        </tr>)}</tbody></table></div><footer className="pagination"><span>{result.totalElements} compan{result.totalElements === 1 ? 'y' : 'ies'}</span><div><button className="secondary-button" disabled={result.first} onClick={() => { setLoading(true); setPage((value) => Math.max(0, value - 1)); }}>Previous</button><span>Page {result.page + 1} of {Math.max(1, result.totalPages)}</span><button className="secondary-button" disabled={result.last} onClick={() => { setLoading(true); setPage((value) => value + 1); }}>Next</button></div></footer></>
        : <div className="empty-state"><span className="empty-icon">▤</span><h2>{query || status || industry ? 'No matching companies' : 'No companies yet'}</h2><p>{query || status || industry ? 'Try another search or clear a filter.' : 'Add an organization to connect its people and customer history.'}</p>{!query && !status && !industry && <button className="primary-button" onClick={() => setDialog({ initial: null })}>Create first company</button>}</div>}
    </div>
    {dialog && <CompanyForm initial={dialog.initial} onClose={() => setDialog(null)} onSaved={saved} />}
  </section>;
}
