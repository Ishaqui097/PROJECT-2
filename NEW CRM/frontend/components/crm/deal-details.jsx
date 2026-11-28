'use client';

import Link from 'next/link';
import { useEffect, useState } from 'react';
import { useRouter } from 'next/navigation';
import DealForm from './deal-form';
import { crmRequest, formatDate } from '../../lib/crm-client';

function formatMoney(value, currency = 'USD') {
  return new Intl.NumberFormat(undefined, { style: 'currency', currency, maximumFractionDigits: 0 }).format(Number(value || 0));
}

export default function DealDetails({ id }) {
  const router = useRouter();
  const [deal, setDeal] = useState(null);
  const [companies, setCompanies] = useState([]);
  const [contacts, setContacts] = useState([]);
  const [subject, setSubject] = useState('');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(true);
  const [dialog, setDialog] = useState(false);
  const [toast, setToast] = useState('');

  useEffect(() => {
    const controller = new AbortController();
    crmRequest(`deals/${id}`, { signal: controller.signal })
      .then((data) => { setDeal(data); setError(''); })
      .catch((err) => { if (err.name !== 'AbortError') setError(err.message); })
      .finally(() => { if (!controller.signal.aborted) setLoading(false); });
    return () => controller.abort();
  }, [id]);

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

  async function remove() {
    if (!window.confirm(`Delete deal "${deal.title}"? This action cannot be undone.`)) return;
    try { await crmRequest(`deals/${id}`, { method: 'DELETE' }); router.push('/deals'); }
    catch (err) { setError(err.message); }
  }

  function saved(record, msg) { setDeal(record); setDialog(false); setToast(msg); }

  if (loading) return <div className="loading-state page-loading" role="status"><span className="spinner" />Loading deal…</div>;
  if (error && !deal) return <section className="crm-page"><Link className="back-link" href="/deals">← Deals</Link><div className="error-banner" role="alert">{error}</div></section>;
  if (!deal) return null;

  return (
    <section className="crm-page" aria-labelledby="deal-detail-heading">
      <Link className="back-link" href="/deals">← All deals</Link>
      {toast && <p className="success-banner" role="status">{toast}</p>}
      {error && <div className="error-banner" role="alert">{error}</div>}
      <div className="detail-heading">
        <div>
          <p className="eyebrow">DEAL PROFILE</p>
          <h1 id="deal-detail-heading">{deal.title}</h1>
          <p className="muted">{deal.pipelineName} · {deal.stage.replace('_', ' ')} · {formatMoney(deal.amount, deal.currency)}</p>
        </div>
        <div className="detail-actions">
          <button className="secondary-button" onClick={() => setDialog(true)}>Edit deal</button>
          <button className="secondary-button danger-button" onClick={remove}>Delete</button>
        </div>
      </div>

      <div className="detail-grid">
        <article className="detail-card">
          <h2>Deal information</h2>
          <dl className="detail-list">
            <div><dt>Stage</dt><dd>{deal.stage.replace('_', ' ')}</dd></div>
            <div><dt>Amount</dt><dd>{formatMoney(deal.amount, deal.currency)}</dd></div>
            <div><dt>Weighted forecast</dt><dd>{formatMoney(deal.weightedAmount, deal.currency)} ({deal.probability}%)</dd></div>
            <div><dt>Expected close</dt><dd>{deal.expectedCloseDate || '—'}</dd></div>
            <div><dt>Company</dt><dd>{deal.companyId ? <Link href={`/companies/${deal.companyId}`} className="text-link">{deal.companyName}</Link> : '—'}</dd></div>
            <div><dt>Contact</dt><dd>{deal.contactId ? <Link href={`/contacts/${deal.contactId}`} className="text-link">{deal.contactName}</Link> : '—'}</dd></div>
            <div><dt>Owner</dt><dd>{deal.ownerSubject || 'Unassigned'}</dd></div>
            {deal.lossReason && <div><dt>Loss reason</dt><dd>{deal.lossReason}</dd></div>}
            <div><dt>Created</dt><dd>{formatDate(deal.createdAt)}</dd></div>
            <div><dt>Updated</dt><dd>{formatDate(deal.updatedAt)}</dd></div>
          </dl>
        </article>
        <article className="detail-card">
          <h2>Notes</h2>
          <p className="detail-notes">{deal.notes || 'No notes have been added.'}</p>
        </article>
      </div>

      {dialog && (
        <DealForm
          initial={deal}
          companies={companies}
          contacts={contacts}
          currentSubject={subject}
          onClose={() => setDialog(false)}
          onSaved={saved}
        />
      )}
    </section>
  );
}
