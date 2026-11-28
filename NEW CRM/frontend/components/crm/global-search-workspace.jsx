'use client';

import Link from 'next/link';
import { useState } from 'react';
import { crmRequest } from '../../lib/crm-client';

export default function GlobalSearchWorkspace() {
  const [q, setQ] = useState('');
  const [results, setResults] = useState(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  async function runSearch(e) {
    e.preventDefault();
    const trimmed = q.trim();
    if (!trimmed) return;
    setLoading(true);
    setError('');
    try {
      const data = await crmRequest(`search?q=${encodeURIComponent(trimmed)}`);
      setResults(data);
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  }

  return (
    <section className="crm-page" aria-labelledby="search-heading">
      <div className="crm-page-heading">
        <div>
          <p className="eyebrow">UNIFIED DISCOVERY</p>
          <h1 id="search-heading">Global Search</h1>
          <p className="muted">Search across contacts, companies, leads, deals, and activities in your workspace.</p>
        </div>
      </div>

      <div className="toolbar-card">
        <form className="search-form" onSubmit={runSearch} style={{ flex: 1 }}>
          <label className="sr-only" htmlFor="global-search-input">Search CRM</label>
          <input id="global-search-input" type="search" placeholder="Search any name, email, company, deal, or task…" value={q} onChange={(e) => setQ(e.target.value)} />
          <button className="primary-button" type="submit" disabled={loading || !q.trim()}>Search CRM</button>
        </form>
      </div>

      {error && <div className="error-banner" role="alert">{error}</div>}
      {loading && <div className="loading-state" role="status"><span className="spinner" />Searching workspace…</div>}

      {results && !loading && (
        <div className="detail-grid">
          <article className="detail-card">
            <h2>Contacts ({results.contacts.length})</h2>
            {results.contacts.length ? results.contacts.map((c) => (
              <div key={c.id}><Link className="text-link" href={`/contacts/${c.id}`}>{c.fullName}</Link> <span className="muted">{c.email || ''}</span></div>
            )) : <p className="muted">No matching contacts.</p>}
          </article>
          <article className="detail-card">
            <h2>Companies ({results.companies.length})</h2>
            {results.companies.length ? results.companies.map((c) => (
              <div key={c.id}><Link className="text-link" href={`/companies/${c.id}`}>{c.name}</Link> <span className="muted">{c.industry || ''}</span></div>
            )) : <p className="muted">No matching companies.</p>}
          </article>
          <article className="detail-card">
            <h2>Leads ({results.leads.length})</h2>
            {results.leads.length ? results.leads.map((l) => (
              <div key={l.id}><Link className="text-link" href={`/leads/${l.id}`}>{l.fullName}</Link> <span className="muted">{l.status}</span></div>
            )) : <p className="muted">No matching leads.</p>}
          </article>
          <article className="detail-card">
            <h2>Deals ({results.deals.length})</h2>
            {results.deals.length ? results.deals.map((d) => (
              <div key={d.id}><Link className="text-link" href={`/deals/${d.id}`}>{d.title}</Link> <span className="muted">{d.stage}</span></div>
            )) : <p className="muted">No matching deals.</p>}
          </article>
          <article className="detail-card">
            <h2>Activities ({results.activities.length})</h2>
            {results.activities.length ? results.activities.map((a) => (
              <div key={a.id}><strong>{a.subject}</strong> <span className="muted">{a.type} · {a.status}</span></div>
            )) : <p className="muted">No matching activities.</p>}
          </article>
        </div>
      )}
    </section>
  );
}
