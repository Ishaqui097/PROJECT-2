'use client';

import Link from 'next/link';
import { useEffect, useState } from 'react';
import ContactForm from './contact-form';
import { crmRequest, formatDate } from '../../lib/crm-client';

export default function ContactsWorkspace({ initialCompanyId = '' }) {
  const [result, setResult] = useState(null);
  const [companies, setCompanies] = useState([]);
  const [subject, setSubject] = useState('');
  const [searchText, setSearchText] = useState('');
  const [query, setQuery] = useState('');
  const [status, setStatus] = useState('');
  const [companyId, setCompanyId] = useState(initialCompanyId);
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
    if (companyId) params.set('companyId', companyId);
    crmRequest(`contacts?${params}`, { signal: controller.signal })
      .then((data) => { setResult(data); setError(''); })
      .catch((requestError) => { if (requestError.name !== 'AbortError') { setError(requestError.message); setResult(null); } })
      .finally(() => { if (!controller.signal.aborted) setLoading(false); });
    return () => controller.abort();
  }, [page, query, status, companyId, sort, direction, refreshKey]);
  useEffect(() => {
    let active = true;
    Promise.all([
      crmRequest('companies?page=0&size=100&sort=name&direction=asc'),
      crmRequest('session'),
    ]).then(([companyPage, session]) => {
      if (active) { setCompanies(companyPage.content); setSubject(session.subject); }
    }).catch(() => {});
    return () => { active = false; };
  }, []);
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
  async function remove(contact) {
    if (!window.confirm(`Delete ${contact.fullName}? This action cannot be undone.`)) return;
    setError('');
    try { await crmRequest(`contacts/${contact.id}`, { method: 'DELETE' }); setToast('Contact deleted.'); setLoading(true); setRefreshKey((value) => value + 1); }
    catch (requestError) { setError(requestError.message); }
  }

  return <section className="crm-page" aria-labelledby="contacts-heading">
    <div className="crm-page-heading"><div><p className="eyebrow">RELATIONSHIPS</p><h1 id="contacts-heading">Contacts</h1><p className="muted">Keep the people behind each relationship easy to find.{result ? ` · ${result.totalElements} contact${result.totalElements === 1 ? '' : 's'}` : ''}</p></div><button className="primary-button" type="button" onClick={() => setDialog({ initial: null })}>＋ New contact</button></div>
    <div className="toolbar-card"><form className="search-form" onSubmit={applySearch}><label className="sr-only" htmlFor="contact-search">Search contacts</label><input id="contact-search" type="search" placeholder="Search people, email, role, company…" value={searchText} onChange={(e) => setSearchText(e.target.value)} /><button className="secondary-button" type="submit">Search</button></form><label className="filter-label">Status<select value={status} onChange={(e) => { setLoading(true); setStatus(e.target.value); setPage(0); }}><option value="">All statuses</option><option value="ACTIVE">Active</option><option value="INACTIVE">Inactive</option></select></label><label className="filter-label">Company<select value={companyId} onChange={(e) => { setLoading(true); setCompanyId(e.target.value); setPage(0); }}><option value="">All companies</option>{companies.map((company) => <option key={company.id} value={company.id}>{company.name}</option>)}</select></label></div>
    {toast && <p className="success-banner" role="status">{toast}</p>}
    {error && <div className="error-banner" role="alert"><span>{error}</span>{error.includes('Sign in') && <span> Use Local sign in in the top bar for local development.</span>}</div>}
    <div className="table-card">
      {loading ? <div className="loading-state" role="status"><span className="spinner" />Loading contacts…</div>
        : result?.content?.length ? <><div className="table-scroll"><table><thead><tr>
          <th><button className="sort-button" onClick={() => sortBy('lastName')}>Name {sort === 'lastName' ? (direction === 'asc' ? '↑' : '↓') : ''}</button></th>
          <th>Company</th><th>Contact details</th><th>Owner</th><th><button className="sort-button" onClick={() => sortBy('status')}>Status {sort === 'status' ? (direction === 'asc' ? '↑' : '↓') : ''}</button></th>
          <th><button className="sort-button" onClick={() => sortBy('updatedAt')}>Updated {sort === 'updatedAt' ? (direction === 'asc' ? '↑' : '↓') : ''}</button></th><th><span className="sr-only">Actions</span></th>
        </tr></thead><tbody>{result.content.map((contact) => <tr key={contact.id}>
          <td><Link className="record-primary" href={`/contacts/${contact.id}`}>{contact.fullName}</Link><span className="record-secondary">{contact.jobTitle || 'No job title'}</span></td>
          <td>{contact.companyId ? <Link className="text-link" href={`/companies/${contact.companyId}`}>{contact.companyName}</Link> : <span className="muted">No company</span>}</td>
          <td><span>{contact.email || '—'}</span><span className="record-secondary">{contact.phone || 'No phone'}</span></td>
          <td>{contact.assignedUserSubject ? <span>{contact.assignedUserSubject}</span> : <span className="muted">Unassigned</span>}</td>
          <td><span className={`status-tag ${contact.status === 'ACTIVE' ? 'status-active' : 'status-inactive'}`}>{contact.status === 'ACTIVE' ? 'Active' : 'Inactive'}</span></td>
          <td className="muted">{formatDate(contact.updatedAt)}</td>
          <td><div className="row-actions"><Link className="quiet-button" href={`/contacts/${contact.id}`}>View</Link><button className="quiet-button" type="button" onClick={() => setDialog({ initial: contact })}>Edit</button><button className="quiet-button danger-text" type="button" onClick={() => remove(contact)}>Delete</button></div></td>
        </tr>)}</tbody></table></div><footer className="pagination"><span>{result.totalElements} contact{result.totalElements === 1 ? '' : 's'}</span><div><button className="secondary-button" disabled={result.first} onClick={() => { setLoading(true); setPage((value) => Math.max(0, value - 1)); }}>Previous</button><span>Page {result.page + 1} of {Math.max(1, result.totalPages)}</span><button className="secondary-button" disabled={result.last} onClick={() => { setLoading(true); setPage((value) => value + 1); }}>Next</button></div></footer></>
        : <div className="empty-state"><span className="empty-icon">◉</span><h2>{query || status || companyId ? 'No matching contacts' : 'No contacts yet'}</h2><p>{query || status || companyId ? 'Try another search or clear a filter.' : 'Add a contact to begin building your customer relationships.'}</p>{!query && !status && !companyId && <button className="primary-button" onClick={() => setDialog({ initial: null })}>Create first contact</button>}</div>}
    </div>
    {dialog && <ContactForm initial={dialog.initial} companies={companies} currentSubject={subject} onClose={() => setDialog(null)} onSaved={saved} />}
  </section>;
}
