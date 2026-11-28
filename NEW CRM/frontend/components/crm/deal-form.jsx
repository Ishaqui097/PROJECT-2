'use client';

import { useState } from 'react';
import { crmRequest } from '../../lib/crm-client';
import { getCategoryOptions, useCrmSettings } from '../../lib/crm-settings';
import RecordDialog from './record-dialog';

export const DEAL_STAGES = [
  { value: 'QUALIFICATION', label: 'Qualification', prob: 20 },
  { value: 'DISCOVERY', label: 'Discovery', prob: 40 },
  { value: 'PROPOSAL', label: 'Proposal', prob: 60 },
  { value: 'NEGOTIATION', label: 'Negotiation', prob: 80 },
  { value: 'CLOSED_WON', label: 'Closed Won', prob: 100 },
  { value: 'CLOSED_LOST', label: 'Closed Lost', prob: 0 },
];

export default function DealForm({ initial, companies, contacts, currentSubject, onClose, onSaved }) {
  const settings = useCrmSettings();
  const dynamicStages = getCategoryOptions(settings, 'DEAL_STAGE', []).map((s) => ({
    value: s.optionKey,
    label: s.label,
    prob: s.probability ?? 20,
  }));
  const stageOptions = dynamicStages.length ? dynamicStages : DEAL_STAGES;
  const defaultCurrency = settings?.workspaceSettings?.defaultCurrency || 'USD';
  const defaultPipeline = settings?.workspaceSettings?.defaultPipelineName || 'Sales Pipeline';

  const isEdit = Boolean(initial?.id);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const [fieldErrors, setFieldErrors] = useState({});
  const [values, setValues] = useState({
    title: initial?.title || '',
    pipelineName: initial?.pipelineName || defaultPipeline,
    stage: initial?.stage || 'QUALIFICATION',
    amount: initial?.amount ?? '0',
    currency: initial?.currency || defaultCurrency,
    probability: initial?.probability ?? 20,
    expectedCloseDate: initial?.expectedCloseDate || '',
    companyId: initial?.companyId || '',
    contactId: initial?.contactId || '',
    ownerSubject: initial?.ownerSubject || currentSubject || '',
    lossReason: initial?.lossReason || '',
    notes: initial?.notes || '',
  });

  function set(name, value) {
    setValues((current) => {
      const next = { ...current, [name]: value };
      if (name === 'stage') {
        const found = stageOptions.find((s) => s.value === value);
        if (found) next.probability = found.prob;
      }
      return next;
    });
    setFieldErrors((current) => ({ ...current, [name]: undefined }));
  }

  async function submit(event) {
    event.preventDefault();
    setError('');
    if (!values.title.trim()) {
      setFieldErrors({ title: 'Deal title is required.' });
      return;
    }
    setBusy(true);
    try {
      const payload = {
        title: values.title.trim(),
        pipelineName: values.pipelineName.trim() || 'Sales Pipeline',
        stage: values.stage,
        amount: Number(values.amount || 0),
        currency: values.currency.trim() || 'USD',
        probability: Number(values.probability ?? 20),
        expectedCloseDate: values.expectedCloseDate || null,
        companyId: values.companyId || null,
        contactId: values.contactId || null,
        ownerSubject: values.ownerSubject.trim() || null,
        lossReason: values.stage === 'CLOSED_LOST' ? values.lossReason.trim() || null : null,
        notes: values.notes.trim() || null,
      };
      const saved = await crmRequest(isEdit ? `deals/${initial.id}` : 'deals', {
        method: isEdit ? 'PUT' : 'POST',
        body: JSON.stringify(payload),
      });
      onSaved(saved, isEdit ? 'Deal updated.' : 'Deal created.');
    } catch (err) {
      setError(err.message);
    } finally {
      setBusy(false);
    }
  }

  return (
    <RecordDialog title={isEdit ? 'Edit deal' : 'New deal'} onClose={onClose} wide>
      <form className="record-form" onSubmit={submit} noValidate>
        {error && <p className="inline-error" role="alert">{error}</p>}
        <div className="form-grid">
          <label className="field-span">
            <span className="required-label">Deal title</span>
            <input required maxLength={180} placeholder="Acme Annual Enterprise License" value={values.title} onChange={(e) => set('title', e.target.value)} />
            {fieldErrors.title && <span className="field-error" role="alert">{fieldErrors.title}</span>}
          </label>
          <label>
            Stage
            <select value={values.stage} onChange={(e) => set('stage', e.target.value)}>
              {stageOptions.map((s) => <option key={s.value} value={s.value}>{s.label}</option>)}
            </select>
          </label>
          <label>
            Pipeline
            <input maxLength={80} placeholder="Sales Pipeline" value={values.pipelineName} onChange={(e) => set('pipelineName', e.target.value)} />
          </label>
          <label>
            Amount
            <input type="number" min={0} step="0.01" placeholder="25000" value={values.amount} onChange={(e) => set('amount', e.target.value)} />
          </label>
          <label>
            Probability (%)
            <input type="number" min={0} max={100} value={values.probability} onChange={(e) => set('probability', e.target.value)} />
          </label>
          <label>
            Expected close date
            <input type="date" value={values.expectedCloseDate} onChange={(e) => set('expectedCloseDate', e.target.value)} />
          </label>
          <label>
            Currency
            <input maxLength={10} placeholder="USD" value={values.currency} onChange={(e) => set('currency', e.target.value)} />
          </label>
          <label>
            Company
            <select value={values.companyId} onChange={(e) => set('companyId', e.target.value)}>
              <option value="">No company (optional)</option>
              {companies.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
            </select>
          </label>
          <label>
            Primary contact
            <select value={values.contactId} onChange={(e) => set('contactId', e.target.value)}>
              <option value="">No contact (optional)</option>
              {contacts.map((c) => <option key={c.id} value={c.id}>{c.fullName}</option>)}
            </select>
          </label>
          {values.stage === 'CLOSED_LOST' && (
            <label className="field-span">
              Loss reason
              <input maxLength={500} placeholder="Budget freeze, competitor selected, timing…" value={values.lossReason} onChange={(e) => set('lossReason', e.target.value)} />
            </label>
          )}
        </div>
        <label>
          Notes
          <textarea rows={3} maxLength={4000} placeholder="Deal scope, stakeholders, risks, or next steps…" value={values.notes} onChange={(e) => set('notes', e.target.value)} />
        </label>
        <div className="dialog-actions">
          <button className="secondary-button" type="button" onClick={onClose} disabled={busy}>Cancel</button>
          <button className="primary-button" type="submit" disabled={busy}>
            {busy ? 'Saving…' : isEdit ? 'Save changes' : 'Create deal'}
          </button>
        </div>
      </form>
    </RecordDialog>
  );
}
