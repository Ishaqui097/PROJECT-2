'use client';

import Link from 'next/link';
import { useEffect, useState } from 'react';
import { crmRequest, formatDate } from '../../lib/crm-client';
import ReportsWorkspace from './reports-workspace';

export function SalesWorkspaceView() {
  const [summary, setSummary] = useState(null);
  const [leads, setLeads] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    const controller = new AbortController();
    Promise.all([
      crmRequest('dashboard/summary', { signal: controller.signal }),
      crmRequest('leads?page=0&size=5&sort=score&direction=desc', { signal: controller.signal }),
    ])
      .then(([dash, leadPage]) => {
        setSummary(dash);
        setLeads(leadPage.content || []);
        setError('');
      })
      .catch((err) => { if (err.name !== 'AbortError') setError(err.message); })
      .finally(() => { if (!controller.signal.aborted) setLoading(false); });
    return () => controller.abort();
  }, []);

  if (loading) return <div className="loading-state page-loading" role="status"><span className="spinner" />Loading Sales Workspace…</div>;
  if (error) return <div className="error-banner" role="alert">{error}</div>;

  return (
    <section className="crm-page">
      <div className="crm-page-heading">
        <div>
          <p className="eyebrow">SALES EXECUTION</p>
          <h1>Sales Workspace</h1>
          <p className="muted">Daily sales priorities, top-scoring leads, open deals, and upcoming follow-ups.</p>
        </div>
        <div style={{ display: 'flex', gap: '8px' }}>
          <Link className="secondary-button" href="/sales/calendar">Open Calendar</Link>
          <Link className="primary-button" href="/deals">Manage Deals</Link>
        </div>
      </div>

      <div className="detail-grid">
        <article className="detail-card">
          <h2>Top-scoring leads to work</h2>
          {leads.length ? (
            <div style={{ display: 'grid', gap: '10px', marginTop: '10px' }}>
              {leads.map((l) => (
                <div key={l.id} style={{ display: 'flex', justifyContent: 'space-between', borderBottom: '1px solid #eef2f4', paddingBottom: '6px' }}>
                  <div>
                    <Link className="record-primary" href={`/leads/${l.id}`}>{l.fullName}</Link>
                    <span className="record-secondary">{l.companyName || 'No company'} · {l.status} · {l.priority}</span>
                  </div>
                  <strong>Score {l.score}</strong>
                </div>
              ))}
            </div>
          ) : <p className="muted">No leads yet. <Link className="text-link" href="/leads">Add a lead</Link>.</p>}
        </article>

        <article className="detail-card">
          <h2>Upcoming &amp; overdue activities ({summary?.overdueActivities || 0} overdue)</h2>
          {summary?.upcomingActivities?.length ? (
            <div style={{ display: 'grid', gap: '10px', marginTop: '10px' }}>
              {summary.upcomingActivities.map((a) => (
                <div key={a.id} style={{ display: 'flex', justifyContent: 'space-between', borderBottom: '1px solid #eef2f4', paddingBottom: '6px' }}>
                  <div>
                    <strong>{a.subject}</strong>
                    <span className="record-secondary">{a.type} · {a.priority} {a.overdue ? '· OVERDUE' : ''}</span>
                  </div>
                  <span className="muted">{a.dueAt ? formatDate(a.dueAt) : a.status}</span>
                </div>
              ))}
            </div>
          ) : <p className="muted">No activities scheduled. <Link className="text-link" href="/activities">Create an activity</Link>.</p>}
        </article>
      </div>
    </section>
  );
}

export function SalesCalendarView() {
  const [activities, setActivities] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [toast, setToast] = useState('');
  const [subject, setSubject] = useState('');
  const [type, setType] = useState('MEETING');
  const [dueAt, setDueAt] = useState('');
  const [refreshKey, setRefreshKey] = useState(0);

  useEffect(() => {
    const controller = new AbortController();
    crmRequest('activities?page=0&size=50&sort=dueAt&direction=asc', { signal: controller.signal })
      .then((res) => { setActivities(res.content || []); setError(''); })
      .catch((err) => { if (err.name !== 'AbortError') setError(err.message); })
      .finally(() => { if (!controller.signal.aborted) setLoading(false); });
    return () => controller.abort();
  }, [refreshKey]);

  async function scheduleItem(e) {
    e.preventDefault();
    if (!subject.trim()) return;
    setError('');
    try {
      await crmRequest('activities', {
        method: 'POST',
        body: JSON.stringify({
          type,
          subject: subject.trim(),
          status: 'OPEN',
          priority: 'MEDIUM',
          dueAt: dueAt ? new Date(dueAt).toISOString() : new Date().toISOString(),
        }),
      });
      setSubject('');
      setToast('Scheduled on calendar.');
      setRefreshKey((v) => v + 1);
    } catch (err) {
      setError(err.message);
    }
  }

  return (
    <section className="crm-page">
      <div className="crm-page-heading">
        <div>
          <p className="eyebrow">SALES EXECUTION · NEW</p>
          <h1>Sales Calendar</h1>
          <p className="muted">Schedule meetings, calls, and follow-ups synced with your CRM Activities.</p>
        </div>
      </div>

      {toast && <p className="success-banner" role="status">{toast}</p>}
      {error && <div className="error-banner" role="alert">{error}</div>}

      <div className="toolbar-card">
        <form onSubmit={scheduleItem} style={{ display: 'flex', gap: '8px', flexWrap: 'wrap', width: '100%' }}>
          <input required placeholder="Meeting or call subject…" value={subject} onChange={(e) => setSubject(e.target.value)} style={{ flex: 2, minWidth: '180px' }} />
          <select value={type} onChange={(e) => setType(e.target.value)} style={{ minWidth: '130px' }}>
            <option value="MEETING">Meeting</option>
            <option value="CALL">Call</option>
            <option value="FOLLOW_UP">Follow-up</option>
            <option value="TASK">Task</option>
          </select>
          <input type="datetime-local" value={dueAt} onChange={(e) => setDueAt(e.target.value)} />
          <button className="primary-button" type="submit">Schedule</button>
        </form>
      </div>

      <div className="table-card">
        {loading ? <div className="loading-state"><span className="spinner" />Loading schedule…</div> : (
          <div className="table-scroll">
            <table>
              <thead><tr><th>Date &amp; Time</th><th>Type</th><th>Subject</th><th>Priority</th><th>Status</th></tr></thead>
              <tbody>
                {activities.length ? activities.map((a) => (
                  <tr key={a.id}>
                    <td>{a.dueAt ? new Date(a.dueAt).toLocaleString() : 'Unscheduled'} {a.overdue && <span className="field-error">Overdue</span>}</td>
                    <td>{a.type}</td>
                    <td><strong>{a.subject}</strong></td>
                    <td>{a.priority}</td>
                    <td><span className={`status-tag ${a.status === 'COMPLETED' ? 'status-active' : 'status-inactive'}`}>{a.status}</span></td>
                  </tr>
                )) : <tr><td colSpan={5} className="muted">No scheduled appointments yet.</td></tr>}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </section>
  );
}

export function TargetAccountsView() {
  const [companies, setCompanies] = useState([]);
  const [loading, setLoading] = useState(true);
  useEffect(() => {
    crmRequest('companies?page=0&size=50&sort=name&direction=asc')
      .then((res) => setCompanies(res.content || []))
      .finally(() => setLoading(false));
  }, []);

  return (
    <section className="crm-page">
      <div className="crm-page-heading">
        <div>
          <p className="eyebrow">ACCOUNT STRATEGY</p>
          <h1>Target Accounts</h1>
          <p className="muted">Prioritize strategic organizations and review contact coverage.</p>
        </div>
        <Link className="primary-button" href="/companies">Manage Companies</Link>
      </div>
      <div className="table-card">
        {loading ? <div className="loading-state"><span className="spinner" />Loading accounts…</div> : (
          <div className="table-scroll">
            <table>
              <thead><tr><th>Account</th><th>Industry</th><th>Size</th><th>Contacts</th><th>Owner</th></tr></thead>
              <tbody>
                {companies.length ? companies.map((c) => (
                  <tr key={c.id}>
                    <td><Link className="record-primary" href={`/companies/${c.id}`}>{c.name}</Link></td>
                    <td>{c.industry || '—'}</td>
                    <td>{c.companySize || '—'}</td>
                    <td>{c.contactCount ?? 0}</td>
                    <td>{c.ownerSubject || 'Unassigned'}</td>
                  </tr>
                )) : <tr><td colSpan={5} className="muted">No target accounts yet.</td></tr>}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </section>
  );
}

export function ProspectingAgentView() {
  const [prompt, setPrompt] = useState('Identify high-priority leads and companies that need immediate outreach');
  const [reply, setReply] = useState('');
  const [tools, setTools] = useState([]);
  const [busy, setBusy] = useState(false);

  async function runAgent(e) {
    e.preventDefault();
    setBusy(true);
    try {
      const res = await crmRequest('ai/chat', { method: 'POST', body: JSON.stringify({ message: prompt }) });
      setReply(res.reply);
      setTools(res.toolsUsed || []);
    } finally {
      setBusy(false);
    }
  }

  return (
    <section className="crm-page">
      <div className="crm-page-heading">
        <div>
          <p className="eyebrow">AI PROSPECTING</p>
          <h1>Prospecting Agent</h1>
          <p className="muted">Use FORZA AI grounded in live Leads, Companies, Contacts, and Deals to prioritize outreach.</p>
        </div>
      </div>
      <div className="detail-card">
        <form onSubmit={runAgent} style={{ display: 'flex', gap: '8px', flexWrap: 'wrap' }}>
          <input value={prompt} onChange={(e) => setPrompt(e.target.value)} style={{ flex: 1, minWidth: '240px', padding: '8px 10px', border: '1px solid #dfe4e7', borderRadius: '7px' }} />
          <button className="primary-button" type="submit" disabled={busy}>{busy ? 'Analyzing…' : 'Run Prospecting Agent'}</button>
        </form>
        {reply && (
          <div style={{ marginTop: '14px', padding: '12px', background: '#f8faf9', borderRadius: '8px', whiteSpace: 'pre-wrap', fontSize: '13px' }}>
            {reply}
            {tools.length > 0 && <div className="muted" style={{ marginTop: '8px', fontSize: '11px' }}>Tools: {tools.join(', ')}</div>}
          </div>
        )}
      </div>
    </section>
  );
}

export function ActivityFeedView() {
  const [activities, setActivities] = useState([]);
  const [runs, setRuns] = useState([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    Promise.all([
      crmRequest('activities?page=0&size=25&sort=updatedAt&direction=desc').catch(() => ({ content: [] })),
      crmRequest('workflows').catch(() => ({ recentRuns: [] })),
    ]).then(([act, wf]) => {
      setActivities(act.content || []);
      setRuns(wf.recentRuns || []);
    }).finally(() => setLoading(false));
  }, []);

  if (loading) return <div className="loading-state page-loading"><span className="spinner" />Loading Activity Feed…</div>;

  return (
    <section className="crm-page">
      <div className="crm-page-heading">
        <div>
          <p className="eyebrow">TEAM TIMELINE</p>
          <h1>Activity Feed</h1>
          <p className="muted">Chronological feed of sales activities and automated workflow executions.</p>
        </div>
      </div>
      <div className="detail-grid">
        <article className="detail-card">
          <h2>Recent sales activities ({activities.length})</h2>
          {activities.length ? activities.map((a) => (
            <div key={a.id} style={{ borderBottom: '1px solid #eef2f4', padding: '8px 0' }}>
              <strong>{a.subject}</strong> <span className="muted">({a.type} · {a.status})</span>
            </div>
          )) : <p className="muted">No activities logged yet.</p>}
        </article>
        <article className="detail-card">
          <h2>Workflow automation runs ({runs.length})</h2>
          {runs.length ? runs.map((r) => (
            <div key={r.id} style={{ borderBottom: '1px solid #eef2f4', padding: '8px 0' }}>
              <strong>{r.triggerType}</strong> — {r.message}
            </div>
          )) : <p className="muted">No automation runs yet.</p>}
        </article>
      </div>
    </section>
  );
}

export function SalesManagedModuleView({ title, summary, linkHref, linkLabel }) {
  return (
    <section className="crm-page">
      <div className="crm-page-heading">
        <div>
          <p className="eyebrow">SALES ENABLEMENT</p>
          <h1>{title}</h1>
          <p className="muted">{summary}</p>
        </div>
        <span className="phase-pill"><span /> Architecture Ready</span>
      </div>
      <article className="detail-card">
        <h2>Connected Workflow Foundation</h2>
        <p className="detail-notes">This module connects to FORZA-CRM Workflows, Activities, and Contacts without using placeholder or fake metrics.</p>
        {linkHref && <div style={{ marginTop: '14px' }}><Link className="primary-button" href={linkHref}>{linkLabel}</Link></div>}
      </article>
    </section>
  );
}

export function SalesAnalyticsView() {
  return <ReportsWorkspace />;
}
