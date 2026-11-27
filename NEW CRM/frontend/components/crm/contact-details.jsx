'use client';

import Link from 'next/link';
import { useEffect, useState } from 'react';
import { useRouter } from 'next/navigation';
import ContactForm from './contact-form';
import { crmRequest, formatDate } from '../../lib/crm-client';

export default function ContactDetails({ id }) {
  const router = useRouter();
  const [contact, setContact] = useState(null);
  const [companies, setCompanies] = useState([]);
  const [subject, setSubject] = useState('');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(true);
  const [dialog, setDialog] = useState(false);
  const [toast, setToast] = useState('');
  useEffect(() => {
    const controller = new AbortController();
    crmRequest(`contacts/${id}`, { signal: controller.signal })
      .then((record) => { setContact(record); setError(''); })
      .catch((requestError) => { if (requestError.name !== 'AbortError') setError(requestError.message); })
      .finally(() => { if (!controller.signal.aborted) setLoading(false); });
    return () => controller.abort();
  }, [id]);
  useEffect(() => {
    Promise.all([crmRequest('companies?page=0&size=100&sort=name&direction=asc'), crmRequest('session')])
      .then(([page, session]) => { setCompanies(page.content); setSubject(session.subject); }).catch(() => {});
  }, []);
  async function remove() {
    if (!window.confirm(`Delete ${contact.fullName}? This action cannot be undone.`)) return;
    try { await crmRequest(`contacts/${id}`, { method: 'DELETE' }); router.push('/contacts'); }
    catch (requestError) { setError(requestError.message); }
  }
  function saved(record, message) { setContact(record); setDialog(false); setToast(message); }

  if (loading) return <div className="loading-state page-loading" role="status"><span className="spinner" />Loading contact…</div>;
  if (error && !contact) return <section className="crm-page"><Link className="back-link" href="/contacts">← Contacts</Link><div className="error-banner" role="alert">{error}</div></section>;
  if (!contact) return null;
  return <section className="crm-page" aria-labelledby="contact-detail-heading">
    <Link className="back-link" href="/contacts">← All contacts</Link>
    {toast && <p className="success-banner" role="status">{toast}</p>}
    {error && <div className="error-banner" role="alert">{error}</div>}
    <div className="detail-heading"><div><p className="eyebrow">CONTACT PROFILE</p><h1 id="contact-detail-heading">{contact.fullName}</h1><p className="muted">{contact.jobTitle || 'No job title'}{contact.companyId && <> · <Link href={`/companies/${contact.companyId}`} className="text-link">{contact.companyName}</Link></>}</p></div><div className="detail-actions"><button className="secondary-button" onClick={() => setDialog(true)}>Edit contact</button><button className="secondary-button danger-button" onClick={remove}>Delete</button></div></div>
    <div className="detail-grid"><article className="detail-card"><h2>Contact information</h2><dl className="detail-list"><div><dt>Email</dt><dd>{contact.email ? <a href={`mailto:${contact.email}`}>{contact.email}</a> : '—'}</dd></div><div><dt>Phone</dt><dd>{contact.phone ? <a href={`tel:${contact.phone}`}>{contact.phone}</a> : '—'}</dd></div><div><dt>Company</dt><dd>{contact.companyId ? <Link href={`/companies/${contact.companyId}`} className="text-link">{contact.companyName}</Link> : 'No company associated'}</dd></div><div><dt>Source</dt><dd>{contact.source || '—'}</dd></div><div><dt>Assigned to</dt><dd>{contact.assignedUserSubject || 'Unassigned'}</dd></div><div><dt>Status</dt><dd><span className={`status-tag ${contact.status === 'ACTIVE' ? 'status-active' : 'status-inactive'}`}>{contact.status === 'ACTIVE' ? 'Active' : 'Inactive'}</span></dd></div><div><dt>Created</dt><dd>{formatDate(contact.createdAt)}</dd></div><div><dt>Last updated</dt><dd>{formatDate(contact.updatedAt)}</dd></div></dl></article><article className="detail-card"><h2>Notes</h2><p className="detail-notes">{contact.notes || 'No notes have been added.'}</p></article></div>
    {dialog && <ContactForm initial={contact} companies={companies} currentSubject={subject} onClose={() => setDialog(false)} onSaved={saved} />}
  </section>;
}
