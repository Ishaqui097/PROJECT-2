'use client';

import Link from 'next/link';
import { useEffect, useState } from 'react';
import { crmRequest } from '../../lib/crm-client';
import { useCrmSettings } from '../../lib/crm-settings';

function formatMoney(val, currency = 'USD') {
  return new Intl.NumberFormat(undefined, { style: 'currency', currency, maximumFractionDigits: 0 }).format(Number(val || 0));
}

export default function ReportsWorkspace() {
  const settings = useCrmSettings();
  const currency = settings?.workspaceSettings?.defaultCurrency || 'USD';
  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    const controller = new AbortController();
    crmRequest('reports/overview', { signal: controller.signal })
      .then((res) => { setData(res); setError(''); })
      .catch((err) => { if (err.name !== 'AbortError') setError(err.message); })
      .finally(() => { if (!controller.signal.aborted) setLoading(false); });
    return () => controller.abort();
  }, []);

  if (loading) return <div className="loading-state page-loading" role="status"><span className="spinner" />Loading analytics…</div>;
  if (error) return <div className="error-banner" role="alert">{error}</div>;
  if (!data) return null;

  return (
    <section className="crm-page" aria-labelledby="reports-heading">
      <div className="crm-page-heading">
        <div>
          <p className="eyebrow">ANALYTICS &amp; EXPORTS</p>
          <h1 id="reports-heading">Reports &amp; Sales Intelligence</h1>
          <p className="muted">Live pipeline conversion, revenue forecasting, at-risk deals, and CSV exports.</p>
        </div>
        <div style={{ display: 'flex', gap: '8px', flexWrap: 'wrap' }}>
          {['contacts', 'companies', 'leads', 'deals'].map((entity) => (
            <a key={entity} className="secondary-button" href={`/api/crm/reports/export/${entity}`} download>
              Export {entity} CSV
            </a>
          ))}
        </div>
      </div>

      <div className="roadmap-grid">
        <article className="roadmap-card">
          <span className="roadmap-number">WIN RATE</span>
          <h3>{data.winRate}%</h3>
          <p>{data.wonDeals} won · {data.lostDeals} lost · Avg {formatMoney(data.averageDealSize, currency)}</p>
        </article>
        <article className="roadmap-card">
          <span className="roadmap-number">LEAD CONVERSION</span>
          <h3>{data.leadConversionRate}%</h3>
          <p>{data.convertedLeads} of {data.totalLeads} leads converted</p>
        </article>
        <article className="roadmap-card">
          <span className="roadmap-number">WEIGHTED FORECAST</span>
          <h3>{formatMoney(data.weightedForecast, currency)}</h3>
          <p>Open pipeline {formatMoney(data.openPipelineValue, currency)}</p>
        </article>
        <article className="roadmap-card">
          <span className="roadmap-number">EXECUTION</span>
          <h3>{data.completedActivities} Completed</h3>
          <p>Logged across Contacts, Companies, Leads &amp; Deals</p>
        </article>
      </div>

      <div className="detail-grid" style={{ marginTop: '20px' }}>
        <article className="detail-card">
          <h2>Pipeline stage breakdown</h2>
          <div className="table-scroll" style={{ marginTop: '10px' }}>
            <table>
              <thead><tr><th>Stage</th><th>Deals</th><th>Value</th><th>Weighted</th></tr></thead>
              <tbody>
                {data.pipelineStages.map((s) => (
                  <tr key={s.stage}>
                    <td><strong>{s.stage.replace('_', ' ')}</strong></td>
                    <td>{s.count}</td>
                    <td>{formatMoney(s.totalAmount, currency)}</td>
                    <td className="muted">{formatMoney(s.weightedAmount, currency)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </article>

        <article className="detail-card">
          <h2>At-risk deals (past expected close)</h2>
          {data.atRiskDeals.length ? (
            <div style={{ display: 'grid', gap: '10px', marginTop: '10px' }}>
              {data.atRiskDeals.map((d) => (
                <div key={d.id} style={{ display: 'flex', justifyContent: 'space-between', borderBottom: '1px solid #eef2f4', paddingBottom: '6px' }}>
                  <div>
                    <Link className="record-primary" href={`/deals/${d.id}`}>{d.title}</Link>
                    <span className="record-secondary">{d.stage.replace('_', ' ')} · Close {d.expectedCloseDate}</span>
                  </div>
                  <strong>{formatMoney(d.amount, currency)}</strong>
                </div>
              ))}
            </div>
          ) : (
            <p className="muted" style={{ marginTop: '10px' }}>No overdue open deals right now.</p>
          )}
        </article>
      </div>
    </section>
  );
}
