'use client';

import { useState } from 'react';
import { crmRequest } from '../../lib/crm-client';
import RecordDialog from './record-dialog';

export default function ContactForm({ initial, companies, currentSubject, onClose, onSaved }) {
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const [fieldErrors, setFieldErrors] = useState({});
  const [values, setValues] = useState({
    firstName: initial?.firstName || '', lastName: initial?.lastName || '', email: initial?.email || '',
    phone: initial?.phone || '', jobTitle: initial?.jobTitle || '', source: initial?.source || '',
    status: initial?.status || 'ACTIVE', notes: initial?.notes || '', companyId: initial?.companyId || '',
    assignedUserSubject: initial?.assignedUserSubject || currentSubject || '',
  });

  function set(name, value) {
    setValues((current) => ({ ...current, [name]: value }));
    setFieldErrors((current) => ({ ...current, [name]: undefined }));
  }

  function validate() {
    const next = {};
    if (!values.firstName.trim()) next.firstName = 'First name is required.';
    if (!values.lastName.trim()) next.lastName = 'Last name is required.';
    if (values.email.trim() && !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(values.email.trim())) {
      next.email = 'Enter a valid email address.';
    }
    setFieldErrors(next);
    return Object.keys(next).length === 0;
  }

  async function submit(event) {
    event.preventDefault();
    setError('');
    if (!validate()) return;
    setBusy(true);
    try {
      const payload = {
        ...values,
        firstName: values.firstName.trim(),
        lastName: values.lastName.trim(),
        email: values.email.trim() || null,
        phone: values.phone.trim() || null,
        jobTitle: values.jobTitle.trim() || null,
        source: values.source.trim() || null,
        notes: values.notes.trim() || null,
        companyId: values.companyId || null,
        assignedUserSubject: values.assignedUserSubject || null,
      };
      const saved = await crmRequest(initial ? `contacts/${initial.id}` : 'contacts', {
        method: initial ? 'PUT' : 'POST', body: JSON.stringify(payload),
      });
      onSaved(saved, initial ? 'Contact updated.' : 'Contact created.');
    } catch (requestError) { setError(requestError.message); }
    finally { setBusy(false); }
  }

  return <RecordDialog title={initial ? 'Edit contact' : 'New contact'} onClose={onClose} wide>
    <form className="record-form" onSubmit={submit} noValidate>
      {error && <p className="inline-error" role="alert">{error}</p>}
      <div className="form-grid">
        <label><span className="required-label">First name</span><input required maxLength={100} autoComplete="given-name" placeholder="Enter first name" value={values.firstName} onChange={(e) => set('firstName', e.target.value)} />{fieldErrors.firstName && <span className="field-error" role="alert">{fieldErrors.firstName}</span>}</label>
        <label><span className="required-label">Last name</span><input required maxLength={100} autoComplete="family-name" placeholder="Enter last name" value={values.lastName} onChange={(e) => set('lastName', e.target.value)} />{fieldErrors.lastName && <span className="field-error" role="alert">{fieldErrors.lastName}</span>}</label>
        <label>Email<input type="email" maxLength={320} autoComplete="email" placeholder="name@company.com" value={values.email} onChange={(e) => set('email', e.target.value)} />{fieldErrors.email && <span className="field-error" role="alert">{fieldErrors.email}</span>}</label>
        <label>Phone<input type="tel" maxLength={40} autoComplete="tel" placeholder="+1 555 010 2020" value={values.phone} onChange={(e) => set('phone', e.target.value)} /></label>
        <label>Job title<input maxLength={120} placeholder="Head of Operations" value={values.jobTitle} onChange={(e) => set('jobTitle', e.target.value)} /></label>
        <label>Company<select value={values.companyId} onChange={(e) => set('companyId', e.target.value)}><option value="">{companies.length ? 'No company (optional)' : 'No companies yet — add in Companies'}</option>{companies.map((company) => <option value={company.id} key={company.id}>{company.name}</option>)}</select></label>
        <label>Source<input maxLength={80} placeholder="Referral, website…" value={values.source} onChange={(e) => set('source', e.target.value)} /></label>
        <label>Status<select value={values.status} onChange={(e) => set('status', e.target.value)}><option value="ACTIVE">Active</option><option value="INACTIVE">Inactive</option></select></label>
      </div>
      <label>Notes<textarea rows={3} maxLength={4000} placeholder="Add context, next steps, or meeting notes…" value={values.notes} onChange={(e) => set('notes', e.target.value)} /></label>
      {values.assignedUserSubject && <p className="form-hint">Assigned to your current organization membership.</p>}
      <div className="dialog-actions"><button className="secondary-button" type="button" onClick={onClose} disabled={busy}>Cancel</button><button className="primary-button" type="submit" disabled={busy}>{busy ? 'Saving…' : initial ? 'Save changes' : 'Create contact'}</button></div>
    </form>
  </RecordDialog>;
}
