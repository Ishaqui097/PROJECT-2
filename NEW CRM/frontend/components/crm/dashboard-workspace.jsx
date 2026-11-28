'use client';

import Link from 'next/link';
import { useEffect, useState } from 'react';
import { crmRequest, formatDate } from '../../lib/crm-client';
import { useCrmSettings } from '../../lib/crm-settings';

function formatMoney(value, currency = 'USD') {
  const num = Number(value || 0);
  return new Intl.NumberFormat(undefined, { style: 'currency', currency, maximumFractionDigits: 0 }).format(num);
}

export default function DashboardWorkspace() {
  const settings = useCrmSettings();
  const currency = settings?.workspaceSettings?.defaultCurrency || 'USD';
  const visibleWidgets = new Set(
    (settings?.workspaceSettings?.dashboardWidgets || 'PIPELINE,WON_REVENUE,RECORDS,ACTIVITIES,RECENT_DEALS,UPCOMING_ACTIVITIES')
      .split(',')
      .map((s) => s.trim())
      .filter(Boolean)
  );
  const [summary, setSummary] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    const controller = new AbortController();
    crmRequest('dashboard/summary', { signal: controller.signal })
      .then((data) => { setSummary(data); setError(''); })
      .catch((err) => { if (err.name !== 'AbortError') setError(err.message); })
      .finally(() => { if (!controller.signal.aborted) setLoading(false); });
    return () => controller.abort();
  }, []);

  if (loading) return <div className="loading-state page-loading" role="status"><span className="spinner" />Loading workspace metrics…</div>;
  if (error) return <div className="error-banner" role="alert">{error}</div>;
  if (!summary) return null;

  return (
    <div style={{ display: 'grid', gap: '20px' }}>
      <div className="roadmap-grid">
        {visibleWidgets.has('PIPELINE') && (
          <article className="roadmap-card">
            <span className="roadmap-number">PIPELINE</span>
            <h3>{formatMoney(summary.openPipelineValue, currency)}</h3>
            <p>{summary.openDeals} open deal{summary.openDeals === 1 ? '' : 's'} · Weighted {formatMoney(summary.weightedPipelineValue, currency)}</p>
            <Link className="text-link" href="/deals">Open pipeline →</Link>
          </article>
        )}
        {visibleWidgets.has('WON_REVENUE') && (
          <article className="roadmap-card">
            <span className="roadmap-number">WON REVENUE</span>
            <h3>{formatMoney(summary.wonRevenue, currency)}</h3>
            <p>{summary.wonDeals} closed-won deal{summary.wonDeals === 1 ? '' : 's'}</p>
            <Link className="text-link" href="/deals">View deals →</Link>
          </article>
        )}
        {visibleWidgets.has('RECORDS') && (
          <article className="roadmap-card">
            <span className="roadmap-number">RECORDS</span>
            <h3>{summary.totalContacts} Contacts · {summary.totalCompanies} Companies</h3>
            <p>{summary.totalLeads} active/tracked lead{summary.totalLeads === 1 ? '' : 's'}</p>
            <Link className="text-link" href="/leads">Manage leads →</Link>
          </article>
        )}
        {visibleWidgets.has('ACTIVITIES') && (
          <article className="roadmap-card">
            <span className="roadmap-number">ACTIVITIES</span>
            <h3>{summary.openActivities} Open · {summary.overdueActivities} Overdue</h3>
            <p>Tasks, calls, meetings, and follow-ups</p>
            <Link className="text-link" href="/activities">View activities →</Link>
          </article>
        )}
      </div>

      <div className="detail-grid">
        {visibleWidgets.has('RECENT_DEALS') && (
          <article className="detail-card">
            <div className="associated-heading" style={{ padding: 0, marginBottom: '12px' }}>
              <div><p className="eyebrow">DEALS</p><h2>Recent opportunities</h2></div>
              <Link className="secondary-button" href="/deals">All deals</Link>
            </div>
            {summary.recentDeals?.length ? (
              <div style={{ display: 'grid', gap: '10px' }}>
                {summary.recentDeals.map((deal) => (
                  <div key={deal.id} style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', borderBottom: '1px solid #eef2f4', paddingBottom: '8px' }}>
                    <div>
                      <Link className="record-primary" href={`/deals/${deal.id}`}>{deal.title}</Link>
                      <span className="record-secondary">{deal.stage.replace('_', ' ')} · {deal.companyName || 'No company'}</span>
                    </div>
                    <strong>{formatMoney(deal.amount, currency)}</strong>
                  </div>
                ))}
              </div>
            ) : (
              <p className="muted">No deals yet. <Link className="text-link" href="/deals">Create your first deal</Link>.</p>
            )}
          </article>
        )}

        {visibleWidgets.has('UPCOMING_ACTIVITIES') && (
          <article className="detail-card">
            <div className="associated-heading" style={{ padding: 0, marginBottom: '12px' }}>
              <div><p className="eyebrow">NEXT STEPS</p><h2>Upcoming &amp; overdue activities</h2></div>
              <Link className="secondary-button" href="/activities">All activities</Link>
            </div>
            {summary.upcomingActivities?.length ? (
              <div style={{ display: 'grid', gap: '10px' }}>
                {summary.upcomingActivities.map((act) => (
                  <div key={act.id} style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', borderBottom: '1px solid #eef2f4', paddingBottom: '8px' }}>
                    <div>
                      <strong>{act.subject}</strong>
                      <span className="record-secondary">{act.type} · {act.priority} {act.overdue ? '· OVERDUE' : ''}</span>
                    </div>
                    <span className="muted" style={{ fontSize: '12px' }}>{act.dueAt ? formatDate(act.dueAt) : act.status}</span>
                  </div>
                ))}
              </div>
            ) : (
              <p className="muted">No activities scheduled. <Link className="text-link" href="/activities">Add a task or meeting</Link>.</p>
            )}
          </article>
        )}
      </div>
    </div>
  );
}
