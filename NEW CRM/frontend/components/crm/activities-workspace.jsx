'use client';

import { useEffect, useState } from 'react';
import RecordDialog from './record-dialog';
import { crmRequest, formatDate } from '../../lib/crm-client';

export default function ActivitiesWorkspace() {
  const [result, setResult] = useState(null);
  const [contacts, setContacts] = useState([]);
  const [companies, setCompanies] = useState([]);
  const [deals, setDeals] = useState([]);
  const [searchText, setSearchText] = useState('');
  const [query, setQuery] = useState('');
  const [typeFilter, setTypeFilter] = useState('');
  const [statusFilter, setStatusFilter] = useState('');
  const [page, setPage] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [toast, setToast] = useState('');
  const [dialog, setDialog] = useState(null);
  const [busy, setBusy] = useState(false);
  const [refreshKey, setRefreshKey] = useState(0);
  const [form, setForm] = useState({
    type: 'TASK',
    subject: '',
    description: '',
    status: 'OPEN',
    priority: 'MEDIUM',
    dueAt: '',
    contactId: '',
    companyId: '',
    dealId: '',
  });

  useEffect(() => {
    const controller = new AbortController();
    const params = new URLSearchParams({ page: String(page), size: '20', sort: 'dueAt', direction: 'asc' });
    if (query) params.set('q', query);
    if (typeFilter) params.set('type', typeFilter);
    if (statusFilter) params.set('status', statusFilter);
    crmRequest(`activities?${params}`, { signal: controller.signal })
      .then((data) => { setResult(data); setError(''); })
      .catch((err) => { if (err.name !== 'AbortError') setError(err.message); })
      .finally(() => { if (!controller.signal.aborted) setLoading(false); });
    return () => controller.abort();
  }, [page, query, typeFilter, statusFilter, refreshKey]);

  useEffect(() => {
    Promise.all([
      crmRequest('contacts?page=0&size=100&sort=lastName&direction=asc').catch(() => ({ content: [] })),
      crmRequest('companies?page=0&size=100&sort=name&direction=asc').catch(() => ({ content: [] })),
      crmRequest('deals?page=0&size=100&sort=updatedAt&direction=desc').catch(() => ({ content: [] })),
    ]).then(([ct, co, dl]) => {
      setContacts(ct.content || []);
      setCompanies(co.content || []);
      setDeals(dl.content || []);
    });
  }, []);

  useEffect(() => {
    if (toast) { const t = setTimeout(() => setToast(''), 2800); return () => clearTimeout(t); }
  }, [toast]);

  function openForm(initial) {
    setForm({
      type: initial?.type || 'TASK',
      subject: initial?.subject || '',
      description: initial?.description || '',
      status: initial?.status || 'OPEN',
      priority: initial?.priority || 'MEDIUM',
      dueAt: initial?.dueAt ? initial.dueAt.slice(0, 16) : '',
      contactId: initial?.contactId || '',
      companyId: initial?.companyId || '',
      dealId: initial?.dealId || '',
    });
    setDialog({ initial });
  }

  function applySearch(e) {
    e.preventDefault();
    const next = searchText.trim();
    if (next === query && page === 0) return;
    setLoading(true);
    setPage(0);
    setQuery(next);
  }

  async function saveActivity(e) {
    e.preventDefault();
    if (!form.subject.trim()) {
      setError('Activity subject is required.');
      return;
    }
    setBusy(true);
    setError('');
    try {
      const payload = {
        type: form.type,
        subject: form.subject.trim(),
        description: form.description.trim() || null,
        status: form.status,
        priority: form.priority,
        dueAt: form.dueAt ? new Date(form.dueAt).toISOString() : null,
        contactId: form.contactId || null,
        companyId: form.companyId || null,
        dealId: form.dealId || null,
      };
      await crmRequest(dialog.initial ? `activities/${dialog.initial.id}` : 'activities', {
        method: dialog.initial ? 'PUT' : 'POST',
        body: JSON.stringify(payload),
      });
      setDialog(null);
      setToast(dialog.initial ? 'Activity updated.' : 'Activity created.');
      setLoading(true);
      setRefreshKey((v) => v + 1);
    } catch (err) {
      setError(err.message);
    } finally {
      setBusy(false);
    }
  }

  async function completeActivity(act) {
    try {
      await crmRequest(`activities/${act.id}/complete`, { method: 'POST' });
      setToast('Activity marked completed.');
      setRefreshKey((v) => v + 1);
    } catch (err) {
      setError(err.message);
    }
  }

  async function remove(act) {
    if (!window.confirm(`Delete activity "${act.subject}"?`)) return;
    try {
      await crmRequest(`activities/${act.id}`, { method: 'DELETE' });
      setToast('Activity deleted.');
      setRefreshKey((v) => v + 1);
    } catch (err) {
      setError(err.message);
    }
  }

  return (
    <section className="crm-page" aria-labelledby="activities-heading">
      <div className="crm-page-heading">
        <div>
          <p className="eyebrow">EXECUTION</p>
          <h1 id="activities-heading">Activities</h1>
          <p className="muted">
            Manage tasks, calls, meetings, and follow-ups.
            {result ? ` · ${result.totalElements} activit${result.totalElements === 1 ? 'y' : 'ies'}` : ''}
          </p>
        </div>
        <button className="primary-button" type="button" onClick={() => openForm(null)}>＋ New activity</button>
      </div>

      <div className="toolbar-card">
        <form className="search-form" onSubmit={applySearch}>
          <label className="sr-only" htmlFor="activity-search">Search activities</label>
          <input id="activity-search" type="search" placeholder="Search subject or notes…" value={searchText} onChange={(e) => setSearchText(e.target.value)} />
          <button className="secondary-button" type="submit">Search</button>
        </form>
        <label className="filter-label">
          Type
          <select value={typeFilter} onChange={(e) => { setLoading(true); setTypeFilter(e.target.value); setPage(0); }}>
            <option value="">All types</option>
            <option value="TASK">Task</option>
            <option value="CALL">Call</option>
            <option value="MEETING">Meeting</option>
            <option value="FOLLOW_UP">Follow-up</option>
          </select>
        </label>
        <label className="filter-label">
          Status
          <select value={statusFilter} onChange={(e) => { setLoading(true); setStatusFilter(e.target.value); setPage(0); }}>
            <option value="">All statuses</option>
            <option value="OPEN">Open</option>
            <option value="IN_PROGRESS">In progress</option>
            <option value="COMPLETED">Completed</option>
            <option value="CANCELLED">Cancelled</option>
          </select>
        </label>
      </div>

      {toast && <p className="success-banner" role="status">{toast}</p>}
      {error && <div className="error-banner" role="alert">{error}</div>}

      <div className="table-card">
        {loading ? (
          <div className="loading-state" role="status"><span className="spinner" />Loading activities…</div>
        ) : result?.content?.length ? (
          <>
            <div className="table-scroll">
              <table>
                <thead>
                  <tr><th>Subject</th><th>Type</th><th>Priority</th><th>Due</th><th>Status</th><th>Owner</th><th><span className="sr-only">Actions</span></th></tr>
                </thead>
                <tbody>
                  {result.content.map((act) => (
                    <tr key={act.id}>
                      <td>
                        <strong>{act.subject}</strong>
                        {act.description && <span className="record-secondary">{act.description}</span>}
                      </td>
                      <td>{act.type}</td>
                      <td>{act.priority}</td>
                      <td className="muted">
                        {act.dueAt ? formatDate(act.dueAt) : 'No due date'}
                        {act.overdue && <span className="field-error" style={{ display: 'block' }}>Overdue</span>}
                      </td>
                      <td><span className={`status-tag ${act.status === 'COMPLETED' ? 'status-active' : 'status-inactive'}`}>{act.status.replace('_', ' ')}</span></td>
                      <td>{act.ownerSubject || <span className="muted">Unassigned</span>}</td>
                      <td>
                        <div className="row-actions">
                          {act.status !== 'COMPLETED' && (
                            <button className="quiet-button" type="button" onClick={() => completeActivity(act)}>Complete</button>
                          )}
                          <button className="quiet-button" type="button" onClick={() => openForm(act)}>Edit</button>
                          <button className="quiet-button danger-text" type="button" onClick={() => remove(act)}>Delete</button>
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            <footer className="pagination">
              <span>{result.totalElements} activit{result.totalElements === 1 ? 'y' : 'ies'}</span>
              <div>
                <button className="secondary-button" disabled={result.first} onClick={() => { setLoading(true); setPage((v) => Math.max(0, v - 1)); }}>Previous</button>
                <span>Page {result.page + 1} of {Math.max(1, result.totalPages)}</span>
                <button className="secondary-button" disabled={result.last} onClick={() => { setLoading(true); setPage((v) => v + 1); }}>Next</button>
              </div>
            </footer>
          </>
        ) : (
          <div className="empty-state">
            <span className="empty-icon">◷</span>
            <h2>No activities yet</h2>
            <p>Schedule a task, call, meeting, or follow-up to stay on top of customer work.</p>
            <button className="primary-button" onClick={() => openForm(null)}>Create first activity</button>
          </div>
        )}
      </div>

      {dialog && (
        <RecordDialog title={dialog.initial ? 'Edit activity' : 'New activity'} onClose={() => setDialog(null)} wide>
          <form className="record-form" onSubmit={saveActivity} noValidate>
            <div className="form-grid">
              <label className="field-span">
                <span className="required-label">Subject</span>
                <input required maxLength={180} placeholder="Follow up on proposal" value={form.subject} onChange={(e) => setForm({ ...form, subject: e.target.value })} />
              </label>
              <label>
                Type
                <select value={form.type} onChange={(e) => setForm({ ...form, type: e.target.value })}>
                  <option value="TASK">Task</option>
                  <option value="CALL">Call</option>
                  <option value="MEETING">Meeting</option>
                  <option value="FOLLOW_UP">Follow-up</option>
                </select>
              </label>
              <label>
                Priority
                <select value={form.priority} onChange={(e) => setForm({ ...form, priority: e.target.value })}>
                  <option value="LOW">Low</option>
                  <option value="MEDIUM">Medium</option>
                  <option value="HIGH">High</option>
                  <option value="URGENT">Urgent</option>
                </select>
              </label>
              <label>
                Status
                <select value={form.status} onChange={(e) => setForm({ ...form, status: e.target.value })}>
                  <option value="OPEN">Open</option>
                  <option value="IN_PROGRESS">In progress</option>
                  <option value="COMPLETED">Completed</option>
                  <option value="CANCELLED">Cancelled</option>
                </select>
              </label>
              <label>
                Due date &amp; time
                <input type="datetime-local" value={form.dueAt} onChange={(e) => setForm({ ...form, dueAt: e.target.value })} />
              </label>
              <label>
                Contact
                <select value={form.contactId} onChange={(e) => setForm({ ...form, contactId: e.target.value })}>
                  <option value="">None</option>
                  {contacts.map((c) => <option key={c.id} value={c.id}>{c.fullName}</option>)}
                </select>
              </label>
              <label>
                Company
                <select value={form.companyId} onChange={(e) => setForm({ ...form, companyId: e.target.value })}>
                  <option value="">None</option>
                  {companies.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
                </select>
              </label>
              <label className="field-span">
                Deal
                <select value={form.dealId} onChange={(e) => setForm({ ...form, dealId: e.target.value })}>
                  <option value="">None</option>
                  {deals.map((d) => <option key={d.id} value={d.id}>{d.title}</option>)}
                </select>
              </label>
            </div>
            <label>
              Notes
              <textarea rows={3} maxLength={4000} placeholder="Agenda, call notes, or next actions…" value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} />
            </label>
            <div className="dialog-actions">
              <button className="secondary-button" type="button" onClick={() => setDialog(null)} disabled={busy}>Cancel</button>
              <button className="primary-button" type="submit" disabled={busy}>{busy ? 'Saving…' : 'Save activity'}</button>
            </div>
          </form>
        </RecordDialog>
      )}
    </section>
  );
}
