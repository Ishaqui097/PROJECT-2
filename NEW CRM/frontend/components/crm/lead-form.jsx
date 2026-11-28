'use client';

import { useState } from 'react';
import { crmRequest } from '../../lib/crm-client';
import { getCategoryOptions, useCrmSettings } from '../../lib/crm-settings';
import RecordDialog from './record-dialog';

const FALLBACK_STATUSES = [
  { optionKey: 'NEW', label: 'New' },
  { optionKey: 'CONTACTED', label: 'Contacted' },
  { optionKey: 'QUALIFIED', label: 'Qualified' },
  { optionKey: 'UNQUALIFIED', label: 'Unqualified' },
];

const FALLBACK_PRIORITIES = [
  { optionKey: 'LOW', label: 'Low' },
  { optionKey: 'MEDIUM', label: 'Medium' },
  { optionKey: 'HIGH', label: 'High' },
  { optionKey: 'URGENT', label: 'Urgent' },
];

export default function LeadForm({ initial, companies, currentSubject, onClose, onSaved }) {
  const settings = useCrmSettings();
  const leadStatuses = getCategoryOptions(settings, 'LEAD_STATUS', FALLBACK_STATUSES).filter((o) => o.optionKey !== 'CONVERTED');
  const leadPriorities = getCategoryOptions(settings, 'LEAD_PRIORITY', FALLBACK_PRIORITIES);
  const leadSources = getCategoryOptions(settings, 'LEAD_SOURCE', []);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const [fieldErrors, setFieldErrors] = useState({});
  const [values, setValues] = useState({
    firstName: initial?.firstName || '',
    lastName: initial?.lastName || '',
    email: initial?.email || '',
    phone: initial?.phone || '',
    jobTitle: initial?.jobTitle || '',
    companyId: initial?.companyId || '',
    companyName: initial?.companyId ? '' : initial?.companyName || '',
    source: initial?.source || '',
    status: initial?.status || 'NEW',
    priority: initial?.priority || 'MEDIUM',
    score: initial?.score ?? '',
    notes: initial?.notes || '',
    ownerSubject: initial?.ownerSubject || currentSubject || '',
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
    if (values.score !== '' && (Number(values.score) < 0 || Number(values.score) > 100)) {
      next.score = 'Score must be between 0 and 100.';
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
        firstName: values.firstName.trim(),
        lastName: values.lastName.trim(),
        email: values.email.trim() || null,
        phone: values.phone.trim() || null,
        jobTitle: values.jobTitle.trim() || null,
        companyId: values.companyId || null,
        companyName: values.companyId ? null : values.companyName.trim() || null,
        source: values.source.trim() || null,
        status: values.status,
        priority: values.priority,
        score: values.score === '' ? null : Number(values.score),
        notes: values.notes.trim() || null,
        ownerSubject: values.ownerSubject.trim() || null,
      };
      const saved = await crmRequest(initial ? `leads/${initial.id}` : 'leads', {
        method: initial ? 'PUT' : 'POST',
        body: JSON.stringify(payload),
      });
      onSaved(saved, initial ? 'Lead updated.' : 'Lead created.');
    } catch (requestError) {
      setError(requestError.message);
    } finally {
      setBusy(false);
    }
  }

  return (
    <RecordDialog title={initial ? 'Edit lead' : 'New lead'} onClose={onClose} wide>
      <form className="record-form" onSubmit={submit} noValidate>
        {error && <p className="inline-error" role="alert">{error}</p>}
        <div className="form-grid">
          <label>
            <span className="required-label">First name</span>
            <input required maxLength={100} placeholder="Enter first name" value={values.firstName} onChange={(e) => set('firstName', e.target.value)} />
            {fieldErrors.firstName && <span className="field-error" role="alert">{fieldErrors.firstName}</span>}
          </label>
          <label>
            <span className="required-label">Last name</span>
            <input required maxLength={100} placeholder="Enter last name" value={values.lastName} onChange={(e) => set('lastName', e.target.value)} />
            {fieldErrors.lastName && <span className="field-error" role="alert">{fieldErrors.lastName}</span>}
          </label>
          <label>
            Email
            <input type="email" maxLength={320} placeholder="lead@company.com" value={values.email} onChange={(e) => set('email', e.target.value)} />
            {fieldErrors.email && <span className="field-error" role="alert">{fieldErrors.email}</span>}
          </label>
          <label>
            Phone
            <input type="tel" maxLength={40} placeholder="+1 555 010 2020" value={values.phone} onChange={(e) => set('phone', e.target.value)} />
          </label>
          <label>
            Job title
            <input maxLength={120} placeholder="VP of Operations" value={values.jobTitle} onChange={(e) => set('jobTitle', e.target.value)} />
          </label>
          <label>
            Existing company
            <select value={values.companyId} onChange={(e) => set('companyId', e.target.value)}>
              <option value="">{companies.length ? 'None (or enter company name)' : 'No companies yet'}</option>
              {companies.map((company) => (
                <option key={company.id} value={company.id}>{company.name}</option>
              ))}
            </select>
          </label>
          {!values.companyId && (
            <label>
              Company name
              <input maxLength={180} placeholder="Prospective company name" value={values.companyName} onChange={(e) => set('companyName', e.target.value)} />
            </label>
          )}
          <label>
            Source
            {leadSources.length > 0 ? (
              <select value={values.source} onChange={(e) => set('source', e.target.value)}>
                <option value="">Select source</option>
                {leadSources.map((option) => (
                  <option key={option.optionKey} value={option.label}>{option.label}</option>
                ))}
              </select>
            ) : (
              <input maxLength={80} placeholder="Website, Referral, Outbound…" value={values.source} onChange={(e) => set('source', e.target.value)} />
            )}
          </label>
          <label>
            Status
            <select value={values.status} onChange={(e) => set('status', e.target.value)}>
              {leadStatuses.map((option) => (
                <option key={option.optionKey} value={option.optionKey}>{option.label}</option>
              ))}
            </select>
          </label>
          <label>
            Priority
            <select value={values.priority} onChange={(e) => set('priority', e.target.value)}>
              {leadPriorities.map((option) => (
                <option key={option.optionKey} value={option.optionKey}>{option.label}</option>
              ))}
            </select>
          </label>
          <label>
            Lead score (0–100)
            <input type="number" min={0} max={100} placeholder="Auto-scored if blank" value={values.score} onChange={(e) => set('score', e.target.value)} />
            {fieldErrors.score && <span className="field-error" role="alert">{fieldErrors.score}</span>}
          </label>
        </div>
        <label>
          Notes
          <textarea rows={3} maxLength={4000} placeholder="Qualification context, pain points, or next follow-up…" value={values.notes} onChange={(e) => set('notes', e.target.value)} />
        </label>
        <div className="dialog-actions">
          <button className="secondary-button" type="button" onClick={onClose} disabled={busy}>Cancel</button>
          <button className="primary-button" type="submit" disabled={busy}>
            {busy ? 'Saving…' : initial ? 'Save changes' : 'Create lead'}
          </button>
        </div>
      </form>
    </RecordDialog>
  );
}
