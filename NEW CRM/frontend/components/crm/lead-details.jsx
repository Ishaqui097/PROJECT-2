'use client';

import Link from 'next/link';
import { useEffect, useState } from 'react';
import { useRouter } from 'next/navigation';
import LeadForm from './lead-form';
import RecordDialog from './record-dialog';
import { crmRequest, formatDate } from '../../lib/crm-client';

export default function LeadDetails({ id }) {
  const router = useRouter();
  const [lead, setLead] = useState(null);
  const [companies, setCompanies] = useState([]);
  const [subject, setSubject] = useState('');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(true);
  const [dialog, setDialog] = useState(false);
  const [convertOpen, setConvertOpen] = useState(false);
  const [converting, setConverting] = useState(false);
  const [convertCompanyId, setConvertCompanyId] = useState('');
  const [createCompany, setCreateCompany] = useState(true);
  const [convertCompanyName, setConvertCompanyName] = useState('');
  const [toast, setToast] = useState('');

  useEffect(() => {
    const controller = new AbortController();
    crmRequest(`leads/${id}`, { signal: controller.signal })
      .then((record) => {
        setLead(record);
        setConvertCompanyId(record.companyId || '');
        setConvertCompanyName(record.companyName || '');
        setCreateCompany(!record.companyId && Boolean(record.companyName));
        setError('');
      })
      .catch((requestError) => { if (requestError.name !== 'AbortError') setError(requestError.message); })
      .finally(() => { if (!controller.signal.aborted) setLoading(false); });
    return () => controller.abort();
  }, [id]);

  useEffect(() => {
    Promise.all([
      crmRequest('companies?page=0&size=100&sort=name&direction=asc'),
      crmRequest('session'),
    ]).then(([page, session]) => {
      setCompanies(page.content || []);
      setSubject(session.subject || '');
    }).catch(() => {});
  }, []);

  async function remove() {
    if (!window.confirm(`Delete lead ${lead.fullName}? This action cannot be undone.`)) return;
    try {
      await crmRequest(`leads/${id}`, { method: 'DELETE' });
      router.push('/leads');
    } catch (requestError) {
      setError(requestError.message);
    }
  }

  async function handleConvert(event) {
    event.preventDefault();
    setConverting(true);
    setError('');
    try {
      const result = await crmRequest(`leads/${id}/convert`, {
        method: 'POST',
        body: JSON.stringify({
          existingCompanyId: convertCompanyId || null,
          createCompany: !convertCompanyId && createCompany,
          companyName: !convertCompanyId && createCompany ? convertCompanyName.trim() || null : null,
        }),
      });
      setLead(result.lead);
      setConvertOpen(false);
      setToast('Lead converted into Contact' + (result.companyId ? ' and Company.' : '.'));
    } catch (requestError) {
      setError(requestError.message);
    } finally {
      setConverting(false);
    }
  }

  function saved(record, message) {
    setLead(record);
    setDialog(false);
    setToast(message);
  }

  if (loading) return <div className="loading-state page-loading" role="status"><span className="spinner" />Loading lead…</div>;
  if (error && !lead) return <section className="crm-page"><Link className="back-link" href="/leads">← Leads</Link><div className="error-banner" role="alert">{error}</div></section>;
  if (!lead) return null;

  return (
    <section className="crm-page" aria-labelledby="lead-detail-heading">
      <Link className="back-link" href="/leads">← All leads</Link>
      {toast && <p className="success-banner" role="status">{toast}</p>}
      {error && <div className="error-banner" role="alert">{error}</div>}

      <div className="detail-heading">
        <div>
          <p className="eyebrow">LEAD PROFILE</p>
          <h1 id="lead-detail-heading">{lead.fullName}</h1>
          <p className="muted">
            {lead.jobTitle || 'No job title'}
            {lead.companyName && <> · {lead.companyId ? <Link href={`/companies/${lead.companyId}`} className="text-link">{lead.companyName}</Link> : lead.companyName}</>}
          </p>
        </div>
        <div className="detail-actions">
          {lead.status !== 'CONVERTED' && (
            <>
              <button className="primary-button" type="button" onClick={() => setConvertOpen(true)}>Convert lead</button>
              <button className="secondary-button" type="button" onClick={() => setDialog(true)}>Edit lead</button>
            </>
          )}
          <button className="secondary-button danger-button" type="button" onClick={remove}>Delete</button>
        </div>
      </div>

      {lead.status === 'CONVERTED' && (
        <div className="success-banner" role="status">
          Converted on {formatDate(lead.convertedAt)}.
          {lead.convertedContactId && <> · <Link className="text-link" href={`/contacts/${lead.convertedContactId}`}>View Contact</Link></>}
          {lead.convertedCompanyId && <> · <Link className="text-link" href={`/companies/${lead.convertedCompanyId}`}>View Company</Link></>}
        </div>
      )}

      <div className="detail-grid">
        <article className="detail-card">
          <h2>Lead information</h2>
          <dl className="detail-list">
            <div><dt>Email</dt><dd>{lead.email ? <a href={`mailto:${lead.email}`}>{lead.email}</a> : '—'}</dd></div>
            <div><dt>Phone</dt><dd>{lead.phone ? <a href={`tel:${lead.phone}`}>{lead.phone}</a> : '—'}</dd></div>
            <div><dt>Company</dt><dd>{lead.companyId ? <Link href={`/companies/${lead.companyId}`} className="text-link">{lead.companyName}</Link> : lead.companyName || '—'}</dd></div>
            <div><dt>Source</dt><dd>{lead.source || '—'}</dd></div>
            <div><dt>Score</dt><dd>{lead.score} / 100</dd></div>
            <div><dt>Priority</dt><dd>{lead.priority}</dd></div>
            <div><dt>Status</dt><dd><span className={`status-tag ${lead.status === 'UNQUALIFIED' ? 'status-inactive' : 'status-active'}`}>{lead.status}</span></dd></div>
            <div><dt>Owner</dt><dd>{lead.ownerSubject || 'Unassigned'}</dd></div>
            <div><dt>Created</dt><dd>{formatDate(lead.createdAt)}</dd></div>
            <div><dt>Last updated</dt><dd>{formatDate(lead.updatedAt)}</dd></div>
          </dl>
        </article>
        <article className="detail-card">
          <h2>Notes</h2>
          <p className="detail-notes">{lead.notes || 'No notes have been added.'}</p>
        </article>
      </div>

      {dialog && (
        <LeadForm
          initial={lead}
          companies={companies}
          currentSubject={subject}
          onClose={() => setDialog(false)}
          onSaved={saved}
        />
      )}

      {convertOpen && (
        <RecordDialog title="Convert lead" onClose={() => setConvertOpen(false)}>
          <form className="record-form" onSubmit={handleConvert}>
            <p className="muted">Convert <strong>{lead.fullName}</strong> into an active CRM Contact and optionally link or create a Company.</p>
            <label>
              Associate with existing company
              <select value={convertCompanyId} onChange={(e) => setConvertCompanyId(e.target.value)}>
                <option value="">None / create new company</option>
                {companies.map((company) => (
                  <option key={company.id} value={company.id}>{company.name}</option>
                ))}
              </select>
            </label>
            {!convertCompanyId && (
              <>
                <label className="auth-checkbox">
                  <input type="checkbox" checked={createCompany} onChange={(e) => setCreateCompany(e.target.checked)} />
                  <span>Create company record</span>
                </label>
                {createCompany && (
                  <label>
                    <span className="required-label">Company name</span>
                    <input required maxLength={180} placeholder="Acme Operations" value={convertCompanyName} onChange={(e) => setConvertCompanyName(e.target.value)} />
                  </label>
                )}
              </>
            )}
            <div className="dialog-actions">
              <button className="secondary-button" type="button" onClick={() => setConvertOpen(false)} disabled={converting}>Cancel</button>
              <button className="primary-button" type="submit" disabled={converting}>
                {converting ? 'Converting…' : 'Confirm conversion'}
              </button>
            </div>
          </form>
        </RecordDialog>
      )}
    </section>
  );
}
