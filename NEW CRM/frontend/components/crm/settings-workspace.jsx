'use client';

import { useEffect, useState } from 'react';
import { crmRequest } from '../../lib/crm-client';

const CATEGORIES = [
  'LEAD_SOURCE',
  'LEAD_STATUS',
  'LEAD_PRIORITY',
  'DEAL_STAGE',
  'ACTIVITY_TYPE',
  'ACTIVITY_STATUS',
  'ACTIVITY_PRIORITY',
  'COMPANY_SIZE',
];

const WIDGET_KEYS = [
  { key: 'PIPELINE', label: 'Pipeline Value KPI' },
  { key: 'WON_REVENUE', label: 'Won Revenue KPI' },
  { key: 'RECORDS', label: 'Contacts / Companies / Leads KPI' },
  { key: 'ACTIVITIES', label: 'Activities KPI' },
  { key: 'RECENT_DEALS', label: 'Recent Opportunities Card' },
  { key: 'UPCOMING_ACTIVITIES', label: 'Upcoming Activities Card' },
];

export default function SettingsWorkspace() {
  const [bundle, setBundle] = useState(null);
  const [category, setCategory] = useState('LEAD_SOURCE');
  const [loading, setLoading] = useState(true);
  const [refreshKey, setRefreshKey] = useState(0);
  const [error, setError] = useState('');
  const [toast, setToast] = useState('');
  const [newOption, setNewOption] = useState({ optionKey: '', label: '', sortOrder: 10, probability: '' });
  const [newField, setNewField] = useState({ entityType: 'CONTACT', fieldKey: '', label: '', fieldType: 'TEXT', optionsJson: '' });
  const [wsForm, setWsForm] = useState({ defaultCurrency: 'USD', defaultPipelineName: 'Sales Pipeline', dashboardWidgets: '' });

  function load() {
    setRefreshKey((v) => v + 1);
  }

  useEffect(() => {
    const controller = new AbortController();
    crmRequest('settings', { signal: controller.signal })
      .then((data) => {
        setBundle(data);
        setWsForm({
          defaultCurrency: data.workspaceSettings?.defaultCurrency || 'USD',
          defaultPipelineName: data.workspaceSettings?.defaultPipelineName || 'Sales Pipeline',
          dashboardWidgets: data.workspaceSettings?.dashboardWidgets || '',
        });
        setError('');
      })
      .catch((err) => { if (err.name !== 'AbortError') setError(err.message); })
      .finally(() => { if (!controller.signal.aborted) setLoading(false); });
    return () => controller.abort();
  }, [refreshKey]);

  useEffect(() => {
    if (toast) { const t = setTimeout(() => setToast(''), 2800); return () => clearTimeout(t); }
  }, [toast]);

  async function saveWorkspace(e) {
    e.preventDefault();
    setError('');
    try {
      await crmRequest('settings/workspace', { method: 'PUT', body: JSON.stringify(wsForm) });
      setToast('Workspace settings saved.');
      load();
    } catch (err) {
      setError(err.message);
    }
  }

  function toggleWidget(key) {
    const active = new Set((wsForm.dashboardWidgets || '').split(',').map((s) => s.trim()).filter(Boolean));
    if (active.has(key)) active.delete(key);
    else active.add(key);
    setWsForm((prev) => ({ ...prev, dashboardWidgets: Array.from(active).join(',') }));
  }

  async function addOption(e) {
    e.preventDefault();
    setError('');
    try {
      await crmRequest('settings/options', {
        method: 'POST',
        body: JSON.stringify({
          category,
          optionKey: newOption.optionKey.trim() || newOption.label.trim().toUpperCase().replace(/[^A-Z0-9]+/g, '_'),
          label: newOption.label.trim(),
          sortOrder: Number(newOption.sortOrder || 10),
          probability: category === 'DEAL_STAGE' && newOption.probability !== '' ? Number(newOption.probability) : null,
        }),
      });
      setNewOption({ optionKey: '', label: '', sortOrder: 10, probability: '' });
      setToast('Configuration option added.');
      load();
    } catch (err) {
      setError(err.message);
    }
  }

  async function toggleOptionActive(opt) {
    try {
      await crmRequest(`settings/options/${opt.id}`, {
        method: 'PUT',
        body: JSON.stringify({ label: opt.label, sortOrder: opt.sortOrder, probability: opt.probability, active: !opt.active }),
      });
      setToast(`Updated ${opt.label}.`);
      load();
    } catch (err) {
      setError(err.message);
    }
  }

  async function deleteOption(opt) {
    if (!window.confirm(`Delete option "${opt.label}"?`)) return;
    try {
      await crmRequest(`settings/options/${opt.id}`, { method: 'DELETE' });
      setToast('Option deleted.');
      load();
    } catch (err) {
      setError(err.message);
    }
  }

  async function addCustomField(e) {
    e.preventDefault();
    setError('');
    try {
      await crmRequest('settings/custom-fields', {
        method: 'POST',
        body: JSON.stringify({
          entityType: newField.entityType,
          fieldKey: newField.fieldKey.trim() || newField.label.trim().toLowerCase().replace(/[^a-z0-9]+/g, '_'),
          label: newField.label.trim(),
          fieldType: newField.fieldType,
          optionsJson: newField.optionsJson.trim() || null,
          required: false,
        }),
      });
      setNewField({ entityType: 'CONTACT', fieldKey: '', label: '', fieldType: 'TEXT', optionsJson: '' });
      setToast('Custom field created.');
      load();
    } catch (err) {
      setError(err.message);
    }
  }

  async function deleteCustomField(field) {
    try {
      await crmRequest(`settings/custom-fields/${field.id}`, { method: 'DELETE' });
      setToast('Custom field deleted.');
      load();
    } catch (err) {
      setError(err.message);
    }
  }

  if (loading && !bundle) return <div className="loading-state page-loading" role="status"><span className="spinner" />Loading CRM configuration…</div>;

  const activeWidgets = new Set((wsForm.dashboardWidgets || '').split(',').map((s) => s.trim()).filter(Boolean));
  const categoryOptions = bundle?.optionsByCategory?.[category] || [];

  return (
    <section className="crm-page" aria-labelledby="settings-heading">
      <div className="crm-page-heading">
        <div>
          <p className="eyebrow">ADMINISTRATION</p>
          <h1 id="settings-heading">Workspace &amp; CRM Configuration</h1>
          <p className="muted">Dynamically manage dropdowns, pipeline stages, dashboard widgets, and custom fields.</p>
        </div>
      </div>

      {toast && <p className="success-banner" role="status">{toast}</p>}
      {error && <div className="error-banner" role="alert">{error}</div>}

      <div className="detail-grid">
        <article className="detail-card">
          <h2>Workspace defaults &amp; dashboard widgets</h2>
          <form className="record-form" onSubmit={saveWorkspace} style={{ marginTop: '12px' }}>
            <div className="form-grid">
              <label>
                Default currency
                <select value={wsForm.defaultCurrency} onChange={(e) => setWsForm({ ...wsForm, defaultCurrency: e.target.value })}>
                  <option value="USD">USD ($)</option>
                  <option value="EUR">EUR (€)</option>
                  <option value="GBP">GBP (£)</option>
                  <option value="INR">INR (₹)</option>
                </select>
              </label>
              <label>
                Default pipeline name
                <input maxLength={80} value={wsForm.defaultPipelineName} onChange={(e) => setWsForm({ ...wsForm, defaultPipelineName: e.target.value })} />
              </label>
            </div>
            <div style={{ display: 'grid', gap: '6px' }}>
              <strong style={{ fontSize: '12px' }}>Visible dashboard widgets</strong>
              {WIDGET_KEYS.map((w) => (
                <label key={w.key} className="auth-checkbox">
                  <input type="checkbox" checked={activeWidgets.has(w.key)} onChange={() => toggleWidget(w.key)} />
                  <span>{w.label}</span>
                </label>
              ))}
            </div>
            <div><button className="primary-button" type="submit">Save workspace settings</button></div>
          </form>
        </article>

        <article className="detail-card">
          <h2>Custom fields ({bundle?.customFields?.length || 0})</h2>
          <form className="record-form" onSubmit={addCustomField} style={{ marginTop: '12px' }}>
            <div className="form-grid">
              <label>
                Module
                <select value={newField.entityType} onChange={(e) => setNewField({ ...newField, entityType: e.target.value })}>
                  <option value="CONTACT">Contact</option>
                  <option value="COMPANY">Company</option>
                  <option value="LEAD">Lead</option>
                  <option value="DEAL">Deal</option>
                </select>
              </label>
              <label>
                Type
                <select value={newField.fieldType} onChange={(e) => setNewField({ ...newField, fieldType: e.target.value })}>
                  <option value="TEXT">Text</option>
                  <option value="NUMBER">Number</option>
                  <option value="DATE">Date</option>
                  <option value="SELECT">Dropdown</option>
                </select>
              </label>
              <label className="field-span">
                Field label
                <input required maxLength={120} placeholder="Account Tier" value={newField.label} onChange={(e) => setNewField({ ...newField, label: e.target.value })} />
              </label>
            </div>
            <div><button className="secondary-button" type="submit">Add custom field</button></div>
          </form>
          {bundle?.customFields?.length > 0 && (
            <ul style={{ listStyle: 'none', padding: 0, marginTop: '14px', display: 'grid', gap: '8px' }}>
              {bundle.customFields.map((f) => (
                <li key={f.id} style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', borderBottom: '1px solid #eef2f4', paddingBottom: '6px' }}>
                  <span><strong>{f.label}</strong> <small className="muted">({f.entityType} · {f.fieldType})</small></span>
                  <button className="quiet-button danger-text" type="button" onClick={() => deleteCustomField(f)}>Remove</button>
                </li>
              ))}
            </ul>
          )}
        </article>
      </div>

      <article className="table-card associated-contacts" style={{ marginTop: '20px' }}>
        <div className="associated-heading">
          <div><p className="eyebrow">DYNAMIC LISTS</p><h2>Dropdown options &amp; pipeline stages</h2></div>
          <label className="filter-label">
            Category
            <select value={category} onChange={(e) => setCategory(e.target.value)}>
              {CATEGORIES.map((c) => <option key={c} value={c}>{c.replace('_', ' ')}</option>)}
            </select>
          </label>
        </div>

        <form onSubmit={addOption} style={{ display: 'flex', gap: '8px', padding: '0 20px 16px', flexWrap: 'wrap', alignItems: 'end' }}>
          <label className="filter-label">
            Label
            <input required maxLength={120} placeholder="e.g. LinkedIn Ads" value={newOption.label} onChange={(e) => setNewOption({ ...newOption, label: e.target.value })} />
          </label>
          <label className="filter-label">
            Order
            <input type="number" style={{ width: '80px' }} value={newOption.sortOrder} onChange={(e) => setNewOption({ ...newOption, sortOrder: e.target.value })} />
          </label>
          {category === 'DEAL_STAGE' && (
            <label className="filter-label">
              Win %
              <input type="number" min={0} max={100} style={{ width: '80px' }} value={newOption.probability} onChange={(e) => setNewOption({ ...newOption, probability: e.target.value })} />
            </label>
          )}
          <button className="primary-button" type="submit">Add option</button>
        </form>

        <div className="table-scroll">
          <table>
            <thead>
              <tr><th>Label</th><th>Key</th><th>Order</th>{category === 'DEAL_STAGE' && <th>Probability</th>}<th>Status</th><th><span className="sr-only">Actions</span></th></tr>
            </thead>
            <tbody>
              {categoryOptions.map((opt) => (
                <tr key={opt.id}>
                  <td><strong>{opt.label}</strong></td>
                  <td className="muted">{opt.optionKey}</td>
                  <td>{opt.sortOrder}</td>
                  {category === 'DEAL_STAGE' && <td>{opt.probability ?? '—'}%</td>}
                  <td><span className={`status-tag ${opt.active ? 'status-active' : 'status-inactive'}`}>{opt.active ? 'Active' : 'Inactive'}</span></td>
                  <td>
                    <div className="row-actions">
                      <button className="quiet-button" type="button" onClick={() => toggleOptionActive(opt)}>{opt.active ? 'Deactivate' : 'Activate'}</button>
                      {!opt.system && <button className="quiet-button danger-text" type="button" onClick={() => deleteOption(opt)}>Delete</button>}
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </article>
    </section>
  );
}
