'use client';

import Link from 'next/link';
import { useEffect, useState } from 'react';
import { useRouter } from 'next/navigation';
import CompanyForm from './company-form';
import { crmRequest, formatDate } from '../../lib/crm-client';

export default function CompanyDetails({ id }) {
  const router = useRouter();
  const [company, setCompany] = useState(null);
  const [contacts, setContacts] = useState(null);
  const [allContacts, setAllContacts] = useState([]);
  const [selectedContactId, setSelectedContactId] = useState('');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(true);
  const [page, setPage] = useState(0);
  const [dialog, setDialog] = useState(false);
  const [toast, setToast] = useState('');
  const [refreshKey, setRefreshKey] = useState(0);
  useEffect(() => {
    const controller = new AbortController();
    Promise.all([
      crmRequest(`companies/${id}`, { signal: controller.signal }),
      crmRequest(`companies/${id}/contacts?page=${page}&size=10&sort=lastName&direction=asc`, { signal: controller.signal }),
      crmRequest('contacts?page=0&size=100&sort=lastName&direction=asc', { signal: controller.signal }).catch(() => ({ content: [] })),
    ]).then(([record, people, workspaceContacts]) => {
      setCompany(record);
      setContacts(people);
      setAllContacts((workspaceContacts?.content || []).filter((person) => person.companyId !== id));
      setError('');
    })
      .catch((requestError) => { if (requestError.name !== 'AbortError') setError(requestError.message); })
      .finally(() => { if (!controller.signal.aborted) setLoading(false); });
    return () => controller.abort();
  }, [id, page, refreshKey]);
  async function remove() {
    if (!window.confirm(`Delete ${company.name}? A company with associated contacts cannot be deleted.`)) return;
    try { await crmRequest(`companies/${id}`, { method: 'DELETE' }); router.push('/companies'); }
    catch (requestError) { setError(requestError.message); }
  }
  async function linkContact(event) {
    event.preventDefault();
    if (!selectedContactId) return;
    setError('');
    try {
      await crmRequest(`companies/${id}/contacts/${selectedContactId}`, { method: 'POST' });
      setSelectedContactId('');
      setToast('Contact associated with company.');
      setRefreshKey((value) => value + 1);
    } catch (requestError) { setError(requestError.message); }
  }
  async function unlinkContact(person) {
    setError('');
    try {
      await crmRequest(`companies/${id}/contacts/${person.id}`, { method: 'DELETE' });
      setToast(`Removed ${person.fullName} from ${company.name}.`);
      setRefreshKey((value) => value + 1);
    } catch (requestError) { setError(requestError.message); }
  }
  function saved(record, message) { setCompany(record); setDialog(false); setToast(message); }

  if (loading && !company) return <div className="loading-state page-loading" role="status"><span className="spinner" />Loading company…</div>;
  if (error && !company) return <section className="crm-page"><Link className="back-link" href="/companies">← Companies</Link><div className="error-banner" role="alert">{error}</div></section>;
  if (!company) return null;
  return <section className="crm-page" aria-labelledby="company-detail-heading">
    <Link className="back-link" href="/companies">← All companies</Link>
    {toast && <p className="success-banner" role="status">{toast}</p>}{error && <div className="error-banner" role="alert">{error}</div>}
    <div className="detail-heading"><div><p className="eyebrow">COMPANY PROFILE</p><h1 id="company-detail-heading">{company.name}</h1><p className="muted">{company.industry || 'Industry not set'}{company.website && <> · <a className="text-link" href={company.website} target="_blank" rel="noreferrer">{company.website}</a></>}</p></div><div className="detail-actions"><button className="secondary-button" onClick={() => setDialog(true)}>Edit company</button><button className="secondary-button danger-button" onClick={remove}>Delete</button></div></div>
    <div className="detail-grid"><article className="detail-card"><h2>Company information</h2><dl className="detail-list"><div><dt>Website</dt><dd>{company.website ? <a href={company.website} target="_blank" rel="noreferrer">{company.website}</a> : '—'}</dd></div><div><dt>Phone</dt><dd>{company.phone ? <a href={`tel:${company.phone}`}>{company.phone}</a> : '—'}</dd></div><div><dt>Industry</dt><dd>{company.industry || '—'}</dd></div><div><dt>Company size</dt><dd>{company.companySize || '—'}</dd></div><div><dt>Address</dt><dd>{company.address || '—'}</dd></div><div><dt>Location</dt><dd>{[company.city, company.state, company.country].filter(Boolean).join(', ') || '—'}</dd></div><div><dt>Owner</dt><dd>{company.ownerSubject || 'Unassigned'}</dd></div><div><dt>Status</dt><dd><span className={`status-tag ${company.status === 'ACTIVE' ? 'status-active' : 'status-inactive'}`}>{company.status === 'ACTIVE' ? 'Active' : 'Inactive'}</span></dd></div><div><dt>Created</dt><dd>{formatDate(company.createdAt)}</dd></div><div><dt>Last updated</dt><dd>{formatDate(company.updatedAt)}</dd></div></dl></article><article className="detail-card"><h2>About</h2><p className="detail-notes">{company.description || 'No description has been added.'}</p></article></div>
    <article className="table-card associated-contacts"><div className="associated-heading"><div><p className="eyebrow">RELATIONSHIPS</p><h2>Associated contacts</h2></div><div style={{ display: 'flex', gap: '8px', alignItems: 'center', flexWrap: 'wrap' }}>{allContacts.length > 0 && <form onSubmit={linkContact} style={{ display: 'flex', gap: '8px', alignItems: 'center' }}><select aria-label="Associate existing contact" value={selectedContactId} onChange={(e) => setSelectedContactId(e.target.value)}><option value="">Select existing contact…</option>{allContacts.map((person) => <option key={person.id} value={person.id}>{person.fullName}</option>)}</select><button className="secondary-button" type="submit" disabled={!selectedContactId}>Link contact</button></form>}<Link className="secondary-button" href={`/contacts?companyId=${company.id}`}>View contacts</Link></div></div>
      {loading ? <div className="loading-state" role="status"><span className="spinner" />Loading associated contacts…</div>
        : contacts?.content?.length ? <><div className="table-scroll"><table><thead><tr><th>Name</th><th>Email</th><th>Job title</th><th>Status</th><th><span className="sr-only">Actions</span></th></tr></thead><tbody>{contacts.content.map((person) => <tr key={person.id}><td><Link className="record-primary" href={`/contacts/${person.id}`}>{person.fullName}</Link></td><td>{person.email || '—'}</td><td>{person.jobTitle || '—'}</td><td><span className={`status-tag ${person.status === 'ACTIVE' ? 'status-active' : 'status-inactive'}`}>{person.status === 'ACTIVE' ? 'Active' : 'Inactive'}</span></td><td><button className="quiet-button" type="button" onClick={() => unlinkContact(person)}>Unlink</button></td></tr>)}</tbody></table></div><footer className="pagination"><span>{contacts.totalElements} associated</span><div><button className="secondary-button" disabled={contacts.first} onClick={() => { setLoading(true); setPage((value) => Math.max(0, value - 1)); }}>Previous</button><span>Page {contacts.page + 1} of {Math.max(1, contacts.totalPages)}</span><button className="secondary-button" disabled={contacts.last} onClick={() => { setLoading(true); setPage((value) => value + 1); }}>Next</button></div></footer></>
        : <div className="empty-state compact-empty"><h3>No contacts associated</h3><p>Contacts linked to this company will appear here.</p><Link className="primary-button" href={`/contacts?companyId=${company.id}`}>Go to contacts</Link></div>}
    </article>
    {dialog && <CompanyForm initial={company} onClose={() => setDialog(false)} onSaved={saved} />}
  </section>;
}
