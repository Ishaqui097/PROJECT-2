'use client';

import { useState } from 'react';
import { crmRequest } from '../../lib/crm-client';
import RecordDialog from './record-dialog';

export default function CompanyForm({ initial, onClose, onSaved }) {
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const [fieldErrors, setFieldErrors] = useState({});
  const [values, setValues] = useState({
    name: initial?.name || '', website: initial?.website || '', industry: initial?.industry || '',
    companySize: initial?.companySize || '', phone: initial?.phone || '', address: initial?.address || '',
    city: initial?.city || '', state: initial?.state || '',
    country: initial?.country || '', description: initial?.description || '', status: initial?.status || 'ACTIVE',
  });
  function set(name, value) {
    setValues((current) => ({ ...current, [name]: value }));
    setFieldErrors((current) => ({ ...current, [name]: undefined }));
  }
  async function submit(event) {
    event.preventDefault();
    setError('');
    if (!values.name.trim()) {
      setFieldErrors({ name: 'Company name is required.' });
      return;
    }
    setBusy(true);
    try {
      const saved = await crmRequest(initial ? `companies/${initial.id}` : 'companies', {
        method: initial ? 'PUT' : 'POST',
        body: JSON.stringify({ ...values, name: values.name.trim(), companySize: values.companySize || null }),
      });
      onSaved(saved, initial ? 'Company updated.' : 'Company created.');
    } catch (requestError) { setError(requestError.message); }
    finally { setBusy(false); }
  }
  return <RecordDialog title={initial ? 'Edit company' : 'New company'} onClose={onClose} wide>
    <form className="record-form" onSubmit={submit} noValidate>
      {error && <p className="inline-error" role="alert">{error}</p>}
      <div className="form-grid">
        <label className="field-span"><span className="required-label">Company name</span><input required maxLength={180} autoFocus placeholder="Acme Operations" value={values.name} onChange={(e) => set('name', e.target.value)} />{fieldErrors.name && <span className="field-error" role="alert">{fieldErrors.name}</span>}</label>
        <label>Website<input type="url" maxLength={400} placeholder="https://example.com" value={values.website} onChange={(e) => set('website', e.target.value)} /></label>
        <label>Industry<input maxLength={120} placeholder="Software, Logistics, Financial Services" value={values.industry} onChange={(e) => set('industry', e.target.value)} /></label>
        <label>Phone<input type="tel" maxLength={40} placeholder="+1 555 010 2020" value={values.phone} onChange={(e) => set('phone', e.target.value)} /></label>
        <label>Company size<select value={values.companySize} onChange={(e) => set('companySize', e.target.value)}><option value="">Not set</option><option value="MICRO">1–9</option><option value="SMALL">10–49</option><option value="MEDIUM">50–249</option><option value="LARGE">250–999</option><option value="ENTERPRISE">1,000+</option></select></label>
        <label className="field-span">Address<input maxLength={255} placeholder="123 Market Street, Suite 400" value={values.address} onChange={(e) => set('address', e.target.value)} /></label>
        <label>City<input maxLength={100} placeholder="San Francisco" value={values.city} onChange={(e) => set('city', e.target.value)} /></label>
        <label>State / region<input maxLength={100} placeholder="California" value={values.state} onChange={(e) => set('state', e.target.value)} /></label>
        <label>Country<input maxLength={100} placeholder="United States" value={values.country} onChange={(e) => set('country', e.target.value)} /></label>
        <label>Status<select value={values.status} onChange={(e) => set('status', e.target.value)}><option value="ACTIVE">Active</option><option value="INACTIVE">Inactive</option></select></label>
      </div>
      <label>Description<textarea rows={3} maxLength={4000} placeholder="Key account details, products, or relationship notes…" value={values.description} onChange={(e) => set('description', e.target.value)} /></label>
      <div className="dialog-actions"><button className="secondary-button" type="button" onClick={onClose} disabled={busy}>Cancel</button><button className="primary-button" type="submit" disabled={busy}>{busy ? 'Saving…' : initial ? 'Save changes' : 'Create company'}</button></div>
    </form>
  </RecordDialog>;
}
