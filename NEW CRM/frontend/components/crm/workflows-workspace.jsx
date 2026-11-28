'use client';

import Link from 'next/link';
import { useEffect, useState } from 'react';
import { crmRequest, formatDate } from '../../lib/crm-client';

export default function WorkflowsWorkspace() {
  const [bundle, setBundle] = useState(null);
  const [loading, setLoading] = useState(true);
  const [refreshKey, setRefreshKey] = useState(0);
  const [error, setError] = useState('');
  const [toast, setToast] = useState('');
  const [form, setForm] = useState({
    name: '',
    triggerType: 'LEAD_CREATED',
    conditionValue: '',
    actionType: 'CREATE_FOLLOWUP_TASK',
    actionPayload: 'Follow up with {{name}} within 24 hours',
  });

  useEffect(() => {
    const controller = new AbortController();
    crmRequest('workflows', { signal: controller.signal })
      .then((data) => { setBundle(data); setError(''); })
      .catch((err) => { if (err.name !== 'AbortError') setError(err.message); })
      .finally(() => { if (!controller.signal.aborted) setLoading(false); });
    return () => controller.abort();
  }, [refreshKey]);

  useEffect(() => {
    if (toast) { const t = setTimeout(() => setToast(''), 2800); return () => clearTimeout(t); }
  }, [toast]);

  async function createWorkflow(e) {
    e.preventDefault();
    setError('');
    try {
      await crmRequest('workflows', { method: 'POST', body: JSON.stringify(form) });
      setForm({ ...form, name: '' });
      setToast('Workflow rule created.');
      setRefreshKey((v) => v + 1);
    } catch (err) {
      setError(err.message);
    }
  }

  async function toggle(wf) {
    try {
      await crmRequest(`workflows/${wf.id}/toggle`, { method: 'POST' });
      setToast(`Workflow ${wf.active ? 'paused' : 'activated'}.`);
      setRefreshKey((v) => v + 1);
    } catch (err) {
      setError(err.message);
    }
  }

  async function remove(wf) {
    if (!window.confirm(`Delete workflow "${wf.name}"?`)) return;
    try {
      await crmRequest(`workflows/${wf.id}`, { method: 'DELETE' });
      setToast('Workflow deleted.');
      setRefreshKey((v) => v + 1);
    } catch (err) {
      setError(err.message);
    }
  }

  async function markRead(notif) {
    try {
      await crmRequest(`workflows/notifications/${notif.id}/read`, { method: 'POST' });
      setRefreshKey((v) => v + 1);
    } catch (err) {
      setError(err.message);
    }
  }

  if (loading && !bundle) return <div className="loading-state page-loading" role="status"><span className="spinner" />Loading workflows…</div>;

  return (
    <section className="crm-page" aria-labelledby="workflows-heading">
      <div className="crm-page-heading">
        <div>
          <p className="eyebrow">AUTOMATION ENGINE</p>
          <h1 id="workflows-heading">Workflows &amp; Notifications</h1>
          <p className="muted">Configure trigger-based CRM automations that execute automatically on real record events.</p>
        </div>
      </div>

      {toast && <p className="success-banner" role="status">{toast}</p>}
      {error && <div className="error-banner" role="alert">{error}</div>}

      <div className="detail-grid">
        <article className="detail-card">
          <h2>Create automation rule</h2>
          <form className="record-form" onSubmit={createWorkflow} style={{ marginTop: '12px' }}>
            <label>
              <span className="required-label">Workflow name</span>
              <input required maxLength={160} placeholder="Auto follow-up for new leads" value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} />
            </label>
            <div className="form-grid">
              <label>
                Trigger
                <select value={form.triggerType} onChange={(e) => setForm({ ...form, triggerType: e.target.value })}>
                  <option value="LEAD_CREATED">When a Lead is created</option>
                  <option value="DEAL_STAGE_CHANGED">When a Deal changes stage</option>
                </select>
              </label>
              <label>
                Condition (optional)
                <input maxLength={120} placeholder={form.triggerType === 'DEAL_STAGE_CHANGED' ? 'e.g. PROPOSAL or CLOSED_WON' : 'e.g. HIGH or URGENT'} value={form.conditionValue} onChange={(e) => setForm({ ...form, conditionValue: e.target.value })} />
              </label>
              <label className="field-span">
                Action
                <select value={form.actionType} onChange={(e) => setForm({ ...form, actionType: e.target.value })}>
                  <option value="CREATE_FOLLOWUP_TASK">Create Follow-up Activity (due in 24h)</option>
                  <option value="CREATE_NOTIFICATION">Send Workspace Notification</option>
                </select>
              </label>
            </div>
            <label>
              <span className="required-label">Action message / task subject</span>
              <input required maxLength={500} placeholder="Follow up with {{name}}" value={form.actionPayload} onChange={(e) => setForm({ ...form, actionPayload: e.target.value })} />
            </label>
            <div><button className="primary-button" type="submit">Create workflow</button></div>
          </form>
        </article>

        <article className="detail-card">
          <h2>Workspace notifications ({bundle?.unreadNotifications || 0} unread)</h2>
          {bundle?.notifications?.length ? (
            <div style={{ display: 'grid', gap: '10px', marginTop: '10px' }}>
              {bundle.notifications.map((n) => (
                <div key={n.id} style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', borderBottom: '1px solid #eef2f4', paddingBottom: '8px', opacity: n.read ? 0.65 : 1 }}>
                  <div>
                    <strong>{n.title}</strong>
                    <div className="muted" style={{ fontSize: '12px' }}>{n.body}</div>
                    {n.href && <Link className="text-link" href={n.href} style={{ fontSize: '12px' }}>Open record →</Link>}
                  </div>
                  {!n.read && <button className="quiet-button" type="button" onClick={() => markRead(n)}>Mark read</button>}
                </div>
              ))}
            </div>
          ) : (
            <p className="muted" style={{ marginTop: '10px' }}>No notifications yet. Create a notification workflow to see alerts here.</p>
          )}
        </article>
      </div>

      <article className="table-card associated-contacts" style={{ marginTop: '20px' }}>
        <div className="associated-heading"><div><p className="eyebrow">RULES</p><h2>Configured workflows ({bundle?.workflows?.length || 0})</h2></div></div>
        {bundle?.workflows?.length ? (
          <div className="table-scroll">
            <table>
              <thead><tr><th>Name</th><th>Trigger</th><th>Condition</th><th>Action</th><th>Status</th><th><span className="sr-only">Actions</span></th></tr></thead>
              <tbody>
                {bundle.workflows.map((wf) => (
                  <tr key={wf.id}>
                    <td><strong>{wf.name}</strong></td>
                    <td>{wf.triggerType}</td>
                    <td>{wf.conditionValue || <span className="muted">Any</span>}</td>
                    <td>{wf.actionType}</td>
                    <td><span className={`status-tag ${wf.active ? 'status-active' : 'status-inactive'}`}>{wf.active ? 'Active' : 'Paused'}</span></td>
                    <td>
                      <div className="row-actions">
                        <button className="quiet-button" type="button" onClick={() => toggle(wf)}>{wf.active ? 'Pause' : 'Activate'}</button>
                        <button className="quiet-button danger-text" type="button" onClick={() => remove(wf)}>Delete</button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        ) : (
          <div className="empty-state compact-empty"><h3>No workflows yet</h3><p>Create your first automation rule above.</p></div>
        )}
      </article>

      <article className="table-card associated-contacts" style={{ marginTop: '20px' }}>
        <div className="associated-heading"><div><p className="eyebrow">AUDIT LOG</p><h2>Recent workflow executions</h2></div></div>
        {bundle?.recentRuns?.length ? (
          <div className="table-scroll">
            <table>
              <thead><tr><th>Trigger</th><th>Target</th><th>Status</th><th>Details</th><th>Executed</th></tr></thead>
              <tbody>
                {bundle.recentRuns.map((r) => (
                  <tr key={r.id}>
                    <td>{r.triggerType}</td>
                    <td>{r.targetEntity}</td>
                    <td><span className={`status-tag ${r.status === 'SUCCESS' ? 'status-active' : 'status-inactive'}`}>{r.status}</span></td>
                    <td>{r.message}</td>
                    <td className="muted">{formatDate(r.createdAt)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        ) : (
          <div className="empty-state compact-empty"><h3>No executions yet</h3><p>Workflow runs will appear here when triggers fire.</p></div>
        )}
      </article>
    </section>
  );
}
