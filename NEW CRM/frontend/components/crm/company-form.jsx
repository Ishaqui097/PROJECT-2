'use client';

import { useState } from 'react';
import { crmRequest } from '../../lib/crm-client';
import RecordDialog from './record-dialog';

export default function CompanyForm({ initial, onClose, onSaved }) {
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const [values, setValues] = useState({
    name: initial?.name || '', website: initial?.website || '', industry: initial?.industry || '',
    companySize: initial?.companySize || '', city: initial?.city || '', state: initial?.state || '',
    country: initial?.country || '', description: initial?.description || '', status: initial?.status || 'ACTIVE',
  });
  function set(name, value) { setValues((current) => ({ ...current, [name]: value })); }
  async function submit(event) {
    event.preventDefault(); setBusy(true); setError('');
    try {
      const saved = await crmRequest(initial ? `companies/${initial.id}` : 'companies', {
        method: initial ? 'PUT' : 'POST',
        body: JSON.stringify({ ...values, companySize: values.companySize || null }),
      });
      onSaved(saved, initial ? 'Company updated.' : 'Company created.');
    } catch (requestError) { setError(requestError.message); }
    finally { setBusy(false); }
  }
  return <RecordDialog title={initial ? 'Edit company' : 'New company'} onClose={onClose} wide>
    <form className="record-form" onSubmit={submit}>
      {error && <p className="inline-error" role="alert">{error}</p>}
      <div className="form-grid">
        <label className="field-span">Company name<input required maxLength={180} autoFocus value={values.name} onChange={(e) => set('name', e.target.value)} /></label>
        <label>Website<input type="url" maxLength={400} placeholder="https://example.com" value={values.website} onChange={(e) => set('website', e.target.value)} /></label>
        <label>Industry<input maxLength={120} value={values.industry} onChange={(e) => set('industry', e.target.value)} /></label>
        <label>Company size<select value={values.companySize} onChange={(e) => set('companySize', e.target.value)}><option value="">Not set</option><option value="MICRO">1–9</option><option value="SMALL">10–49</option><option value="MEDIUM">50–249</option><option value="LARGE">250–999</option><option value="ENTERPRISE">1,000+</option></select></label>
        <label>City<input maxLength={100} value={values.city} onChange={(e) => set('city', e.target.value)} /></label>
        <label>State / region<input maxLength={100} value={values.state} onChange={(e) => set('state', e.target.value)} /></label>
        <label>Country<input maxLength={100} value={values.country} onChange={(e) => set('country', e.target.value)} /></label>
        <label>Status<select value={values.status} onChange={(e) => set('status', e.target.value)}><option value="ACTIVE">Active</option><option value="INACTIVE">Inactive</option></select></label>
      </div>
      <label>Description<textarea rows={3} maxLength={4000} value={values.description} onChange={(e) => set('description', e.target.value)} /></label>
      <div className="dialog-actions"><button className="secondary-button" type="button" onClick={onClose} disabled={busy}>Cancel</button><button className="primary-button" type="submit" disabled={busy}>{busy ? 'Saving…' : initial ? 'Save changes' : 'Create company'}</button></div>
    </form>
  </RecordDialog>;
}
