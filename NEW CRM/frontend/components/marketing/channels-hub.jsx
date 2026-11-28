'use client';

import { useEffect, useState } from 'react';
import { crmRequest } from '../../lib/crm-client';
import { IntegrationBanner, KpiRow, StatusPill, formatDateTime, formatMoney } from './marketing-shared';

export function EmailMarketingWorkspace() {
  const [integrations, setIntegrations] = useState([]);
  const [templates, setTemplates] = useState([]);
  const [campaigns, setCampaigns] = useState([]);
  const [segments, setSegments] = useState([]);
  const [consents, setConsents] = useState([]);
  const [deliveries, setDeliveries] = useState([]);
  const [tab, setTab] = useState('campaigns');
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  const [tplForm, setTplForm] = useState({
    name: '',
    category: 'NURTURE',
    subjectLine: 'Quick update for {{companyName}}',
    previewText: '',
    bodyHtml: '<p>Hi {{firstName}},</p><p>Here is our latest resource for {{companyName}}.</p><p>Best,<br/>FORZA Team</p>',
  });

  const [campForm, setCampForm] = useState({
    name: '',
    segmentId: '',
    templateId: '',
    subjectLine: '',
    fromName: 'FORZA Marketing',
    fromEmail: 'marketing@forza-crm.local',
    replyTo: '',
    bodyHtml: '<p>Hi {{firstName}},</p><p>Personalized CRM campaign message.</p>',
  });

  const [consentForm, setConsentForm] = useState({
    email: '',
    emailOptedIn: false,
    smsOptedIn: false,
    suppressed: true,
    suppressionReason: 'Unsubscribed',
  });

  async function loadAll() {
    setError('');
    try {
      const [intData, tplData, campData, segData, conData] = await Promise.all([
        crmRequest('marketing/integrations'),
        crmRequest('marketing/email/templates'),
        crmRequest('marketing/email/campaigns'),
        crmRequest('marketing/segments'),
        crmRequest('marketing/consents'),
      ]);
      setIntegrations(Array.isArray(intData) ? intData : []);
      setTemplates(Array.isArray(tplData) ? tplData : []);
      setCampaigns(Array.isArray(campData) ? campData : []);
      setSegments(Array.isArray(segData) ? segData : []);
      setConsents(Array.isArray(conData) ? conData : []);
    } catch (err) {
      setError(err.message);
    }
  }

  useEffect(() => {
    Promise.all([
      crmRequest('marketing/integrations'),
      crmRequest('marketing/email/templates'),
      crmRequest('marketing/email/campaigns'),
      crmRequest('marketing/segments'),
      crmRequest('marketing/consents'),
    ])
      .then(([intData, tplData, campData, segData, conData]) => {
        setIntegrations(Array.isArray(intData) ? intData : []);
        setTemplates(Array.isArray(tplData) ? tplData : []);
        setCampaigns(Array.isArray(campData) ? campData : []);
        setSegments(Array.isArray(segData) ? segData : []);
        setConsents(Array.isArray(conData) ? conData : []);
      })
      .catch((err) => setError(err.message));
  }, []);

  function applyTemplate(templateId) {
    const tpl = templates.find((t) => t.id === templateId);
    if (!tpl) {
      setCampForm({ ...campForm, templateId });
      return;
    }
    setCampForm({
      ...campForm,
      templateId,
      subjectLine: tpl.subjectLine,
      bodyHtml: tpl.bodyHtml,
    });
  }

  async function handleCreateTemplate(e) {
    e.preventDefault();
    setError('');
    setSuccess('');
    try {
      await crmRequest('marketing/email/templates', { method: 'POST', body: JSON.stringify(tplForm) });
      setTplForm({ ...tplForm, name: '' });
      setSuccess('Email template saved.');
      await loadAll();
    } catch (err) {
      setError(err.message);
    }
  }

  async function handleCreateCampaign(e) {
    e.preventDefault();
    setError('');
    setSuccess('');
    try {
      await crmRequest('marketing/email/campaigns', {
        method: 'POST',
        body: JSON.stringify({
          ...campForm,
          segmentId: campForm.segmentId || null,
          templateId: campForm.templateId || null,
        }),
      });
      setCampForm({ ...campForm, name: '' });
      setSuccess('Email campaign saved as draft.');
      await loadAll();
    } catch (err) {
      setError(err.message);
    }
  }

  async function handleSend(id) {
    setError('');
    setSuccess('');
    try {
      const res = await crmRequest(`marketing/email/campaigns/${id}/send`, { method: 'POST' });
      const list = await crmRequest(`marketing/email/campaigns/${id}/deliveries`);
      setDeliveries(Array.isArray(list) ? list : []);
      if (res.status === 'BLOCKED_NO_PROVIDER') {
        setError(res.lastError || 'SMTP provider is not configured. Email was not sent.');
      } else {
        setSuccess(`Email execution finished: ${res.sentCount} sent, ${res.suppressedCount} suppressed, ${res.failedCount} failed.`);
      }
      await loadAll();
    } catch (err) {
      setError(err.message);
    }
  }

  async function handleUpsertConsent(e) {
    e.preventDefault();
    setError('');
    setSuccess('');
    try {
      await crmRequest('marketing/consents', { method: 'POST', body: JSON.stringify(consentForm) });
      setConsentForm({ ...consentForm, email: '' });
      setSuccess('Consent & suppression preference updated.');
      await loadAll();
    } catch (err) {
      setError(err.message);
    }
  }

  const totalSent = campaigns.reduce((s, c) => s + (c.sentCount || 0), 0);
  const totalSuppressed = campaigns.reduce((s, c) => s + (c.suppressedCount || 0), 0);

  return (
    <section className="crm-page">
      <div className="crm-page-heading">
        <div>
          <p className="eyebrow">MARKETING HUB · EMAIL MARKETING</p>
          <h1>Email Marketing</h1>
          <p className="muted">Visual templates, CRM personalization tokens, segmented sending, suppression lists, and honest SMTP delivery tracking.</p>
        </div>
        <div style={{ display: 'flex', gap: '8px' }}>
          <button type="button" className={tab === 'campaigns' ? 'primary-button' : 'secondary-button'} onClick={() => setTab('campaigns')}>Campaigns</button>
          <button type="button" className={tab === 'templates' ? 'primary-button' : 'secondary-button'} onClick={() => setTab('templates')}>Templates ({templates.length})</button>
          <button type="button" className={tab === 'suppression' ? 'primary-button' : 'secondary-button'} onClick={() => setTab('suppression')}>Consent & Suppression ({consents.length})</button>
        </div>
      </div>

      <IntegrationBanner integrations={integrations} providerKeys={['SMTP_EMAIL']} title="Email Delivery Provider (SMTP)" />
      {error && <div className="error-banner">{error}</div>}
      {success && <div className="success-banner">{success}</div>}

      <KpiRow items={[
        { label: 'Email Campaigns', value: campaigns.length },
        { label: 'Emails Sent', value: totalSent },
        { label: 'Suppressed / Opt-Out', value: totalSuppressed },
        { label: 'Templates', value: templates.length },
      ]} />

      {tab === 'campaigns' && (
        <>
          <div className="detail-grid">
            <div className="detail-card">
              <h2>Compose Email Campaign</h2>
              <form className="record-form" style={{ padding: 0 }} onSubmit={handleCreateCampaign}>
                <div className="form-grid">
                  <label>Campaign Name *<input required value={campForm.name} onChange={(e) => setCampForm({ ...campForm, name: e.target.value })} placeholder="Product Release Newsletter" /></label>
                  <label>Audience Segment
                    <select value={campForm.segmentId} onChange={(e) => setCampForm({ ...campForm, segmentId: e.target.value })}>
                      <option value="">Select segment...</option>
                      {segments.map((s) => <option key={s.id} value={s.id}>{s.name} ({s.lastEvaluatedCount})</option>)}
                    </select>
                  </label>
                  <label>Load Template
                    <select value={campForm.templateId} onChange={(e) => applyTemplate(e.target.value)}>
                      <option value="">Custom HTML</option>
                      {templates.map((t) => <option key={t.id} value={t.id}>{t.name}</option>)}
                    </select>
                  </label>
                  <label>Subject Line *<input required value={campForm.subjectLine} onChange={(e) => setCampForm({ ...campForm, subjectLine: e.target.value })} placeholder="Hi {{firstName}}, see what's new" /></label>
                  <label>From Name *<input required value={campForm.fromName} onChange={(e) => setCampForm({ ...campForm, fromName: e.target.value })} /></label>
                  <label>From Email *<input required type="email" value={campForm.fromEmail} onChange={(e) => setCampForm({ ...campForm, fromEmail: e.target.value })} /></label>
                  <label className="field-span">HTML Body (Supports {'{{firstName}}'}, {'{{lastName}}'}, {'{{companyName}}'})
                    <textarea rows={5} value={campForm.bodyHtml} onChange={(e) => setCampForm({ ...campForm, bodyHtml: e.target.value })} />
                  </label>
                </div>
                <div><button type="submit" className="primary-button">Save Email Draft</button></div>
              </form>
            </div>

            <div className="detail-card">
              <h2>Live Personalization Preview</h2>
              <p className="muted" style={{ marginBottom: '10px' }}>Sample rendering for Priya Sharma (Acme Corp):</p>
              <div style={{ border: '1px solid var(--line)', borderRadius: '8px', padding: '14px', background: '#fff' }}>
                <div style={{ fontSize: '12px', color: 'var(--muted)', marginBottom: '6px' }}>
                  <strong>From:</strong> {campForm.fromName} &lt;{campForm.fromEmail}&gt;
                </div>
                <div style={{ fontSize: '13px', fontWeight: 700, marginBottom: '10px', paddingBottom: '8px', borderBottom: '1px solid var(--line)' }}>
                  {(campForm.subjectLine || 'Subject preview').replaceAll('{{firstName}}', 'Priya').replaceAll('{{companyName}}', 'Acme Corp')}
                </div>
                <div style={{ fontSize: '12px', lineHeight: 1.6, whiteSpace: 'pre-wrap' }}>
                  {(campForm.bodyHtml || '').replace(/<[^>]+>/g, '').replaceAll('{{firstName}}', 'Priya').replaceAll('{{lastName}}', 'Sharma').replaceAll('{{companyName}}', 'Acme Corp')}
                </div>
              </div>
            </div>
          </div>

          <div className="table-card" style={{ marginBottom: '16px' }}>
            <div className="table-scroll">
              <table>
                <thead><tr><th>Name</th><th>Subject</th><th>Status</th><th>Sent / Recipients</th><th>Suppressed</th><th>Action</th></tr></thead>
                <tbody>
                  {campaigns.length === 0 ? (
                    <tr><td colSpan={6} style={{ textAlign: 'center', padding: '20px' }}>No email campaigns yet.</td></tr>
                  ) : campaigns.map((c) => (
                    <tr key={c.id}>
                      <td><strong>{c.name}</strong><span className="record-secondary">{c.lastError || ''}</span></td>
                      <td>{c.subjectLine}</td>
                      <td><StatusPill status={c.status} /></td>
                      <td>{c.sentCount} / {c.recipientCount}</td>
                      <td>{c.suppressedCount}</td>
                      <td>
                        <button type="button" className="secondary-button" onClick={() => handleSend(c.id)}>Send Now</button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>

          {deliveries.length > 0 && (
            <div className="table-card">
              <div className="associated-heading"><h2>Delivery Log</h2></div>
              <div className="table-scroll">
                <table>
                  <thead><tr><th>Recipient</th><th>Status</th><th>Detail</th><th>Sent At</th></tr></thead>
                  <tbody>
                    {deliveries.map((d) => (
                      <tr key={d.id}>
                        <td>{d.recipientName} &lt;{d.recipientEmail}&gt;</td>
                        <td><StatusPill status={d.status} /></td>
                        <td>{d.errorMessage || 'Delivered'}</td>
                        <td>{formatDateTime(d.sentAt)}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>
          )}
        </>
      )}

      {tab === 'templates' && (
        <div className="detail-grid">
          <div className="detail-card">
            <h2>Create Email Template</h2>
            <form className="record-form" style={{ padding: 0 }} onSubmit={handleCreateTemplate}>
              <label>Template Name *<input required value={tplForm.name} onChange={(e) => setTplForm({ ...tplForm, name: e.target.value })} /></label>
              <label>Category
                <select value={tplForm.category} onChange={(e) => setTplForm({ ...tplForm, category: e.target.value })}>
                  <option value="NURTURE">Nurture</option>
                  <option value="NEWSLETTER">Newsletter</option>
                  <option value="EVENT_INVITE">Event Invite</option>
                  <option value="PRODUCT_UPDATE">Product Update</option>
                </select>
              </label>
              <label>Subject Line *<input required value={tplForm.subjectLine} onChange={(e) => setTplForm({ ...tplForm, subjectLine: e.target.value })} /></label>
              <label>HTML Body *<textarea rows={5} required value={tplForm.bodyHtml} onChange={(e) => setTplForm({ ...tplForm, bodyHtml: e.target.value })} /></label>
              <div><button type="submit" className="primary-button">Save Template</button></div>
            </form>
          </div>
          <div className="detail-card">
            <h2>Saved Templates</h2>
            {templates.length === 0 ? <p className="muted">No templates saved yet.</p> : templates.map((t) => (
              <div key={t.id} style={{ borderBottom: '1px solid var(--line)', padding: '10px 0' }}>
                <strong>{t.name}</strong> <span className="status-tag status-active">{t.category}</span>
                <div className="muted" style={{ fontSize: '11px', marginTop: '4px' }}>{t.subjectLine}</div>
              </div>
            ))}
          </div>
        </div>
      )}

      {tab === 'suppression' && (
        <div className="detail-grid">
          <div className="detail-card">
            <h2>Add Suppression / Update Consent</h2>
            <form className="record-form" style={{ padding: 0 }} onSubmit={handleUpsertConsent}>
              <label>Email Address *<input required type="email" value={consentForm.email} onChange={(e) => setConsentForm({ ...consentForm, email: e.target.value })} /></label>
              <label>Suppression Reason<input value={consentForm.suppressionReason} onChange={(e) => setConsentForm({ ...consentForm, suppressionReason: e.target.value })} /></label>
              <label style={{ display: 'flex', flexDirection: 'row', alignItems: 'center', gap: '8px' }}>
                <input type="checkbox" style={{ width: 'auto', minHeight: 'auto' }} checked={consentForm.suppressed} onChange={(e) => setConsentForm({ ...consentForm, suppressed: e.target.checked })} />
                Suppress all marketing messages
              </label>
              <div><button type="submit" className="primary-button">Save Preference</button></div>
            </form>
          </div>
          <div className="detail-card">
            <h2>Consent & Suppression Ledger</h2>
            {consents.length === 0 ? <p className="muted">No suppression records yet.</p> : consents.map((c) => (
              <div key={c.id} style={{ borderBottom: '1px solid var(--line)', padding: '8px 0', display: 'flex', justifyContent: 'space-between' }}>
                <div>
                  <strong>{c.email || c.phone}</strong>
                  <div className="muted" style={{ fontSize: '11px' }}>{c.suppressionReason || c.consentSource}</div>
                </div>
                <StatusPill status={c.suppressed ? 'SKIPPED_SUPPRESSED' : 'ACTIVE'} />
              </div>
            ))}
          </div>
        </div>
      )}
    </section>
  );
}

export function SmsWorkspace() {
  const [integrations, setIntegrations] = useState([]);
  const [campaigns, setCampaigns] = useState([]);
  const [segments, setSegments] = useState([]);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');
  const [form, setForm] = useState({ name: '', segmentId: '', senderId: 'FORZA', messageBody: 'Hi {{firstName}}, quick reminder from {{companyName}}.' });

  async function loadAll() {
    setError('');
    try {
      const [intData, smsData, segData] = await Promise.all([
        crmRequest('marketing/integrations'),
        crmRequest('marketing/sms/campaigns'),
        crmRequest('marketing/segments'),
      ]);
      setIntegrations(Array.isArray(intData) ? intData : []);
      setCampaigns(Array.isArray(smsData) ? smsData : []);
      setSegments(Array.isArray(segData) ? segData : []);
    } catch (err) {
      setError(err.message);
    }
  }

  useEffect(() => {
    Promise.all([
      crmRequest('marketing/integrations'),
      crmRequest('marketing/sms/campaigns'),
      crmRequest('marketing/segments'),
    ])
      .then(([intData, smsData, segData]) => {
        setIntegrations(Array.isArray(intData) ? intData : []);
        setCampaigns(Array.isArray(smsData) ? smsData : []);
        setSegments(Array.isArray(segData) ? segData : []);
      })
      .catch((err) => setError(err.message));
  }, []);

  async function handleCreate(e) {
    e.preventDefault();
    setError('');
    setSuccess('');
    try {
      await crmRequest('marketing/sms/campaigns', {
        method: 'POST',
        body: JSON.stringify({ ...form, segmentId: form.segmentId || null }),
      });
      setForm({ ...form, name: '' });
      setSuccess('SMS campaign saved.');
      await loadAll();
    } catch (err) {
      setError(err.message);
    }
  }

  async function handleSend(id) {
    setError('');
    setSuccess('');
    try {
      const res = await crmRequest(`marketing/sms/campaigns/${id}/send`, { method: 'POST' });
      if (res.status === 'BLOCKED_NO_PROVIDER') {
        setError(res.lastError || 'SMS provider not configured.');
      } else {
        setSuccess(`SMS campaign finished: ${res.sentCount} sent, ${res.optedOutCount} opted out.`);
      }
      await loadAll();
    } catch (err) {
      setError(err.message);
    }
  }

  return (
    <section className="crm-page">
      <div className="crm-page-heading">
        <div>
          <p className="eyebrow">MARKETING HUB · SMS MARKETING</p>
          <h1>SMS</h1>
          <p className="muted">Permission-based SMS outreach with segment targeting, opt-out enforcement, and Twilio provider status.</p>
        </div>
      </div>

      <IntegrationBanner integrations={integrations} providerKeys={['TWILIO_SMS']} title="SMS Gateway Provider" />
      {error && <div className="error-banner">{error}</div>}
      {success && <div className="success-banner">{success}</div>}

      <div className="detail-card" style={{ marginBottom: '16px' }}>
        <h2>Create SMS Campaign</h2>
        <form className="record-form" style={{ padding: 0 }} onSubmit={handleCreate}>
          <div className="form-grid">
            <label>Campaign Name *<input required value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} placeholder="Webinar Reminder SMS" /></label>
            <label>Audience Segment
              <select value={form.segmentId} onChange={(e) => setForm({ ...form, segmentId: e.target.value })}>
                <option value="">Select segment...</option>
                {segments.map((s) => <option key={s.id} value={s.id}>{s.name} ({s.lastEvaluatedCount})</option>)}
              </select>
            </label>
            <label className="field-span">
              Message Body ({form.messageBody.length} / 640 chars)
              <textarea rows={3} required value={form.messageBody} onChange={(e) => setForm({ ...form, messageBody: e.target.value })} />
            </label>
          </div>
          <div><button type="submit" className="primary-button">Save SMS Campaign</button></div>
        </form>
      </div>

      <div className="table-card">
        <div className="table-scroll">
          <table>
            <thead><tr><th>Name</th><th>Message</th><th>Status</th><th>Sent / Recipients</th><th>Action</th></tr></thead>
            <tbody>
              {campaigns.length === 0 ? (
                <tr><td colSpan={5} style={{ textAlign: 'center', padding: '20px' }}>No SMS campaigns created yet.</td></tr>
              ) : campaigns.map((c) => (
                <tr key={c.id}>
                  <td><strong>{c.name}</strong><span className="record-secondary">{c.lastError || ''}</span></td>
                  <td>{c.messageBody}</td>
                  <td><StatusPill status={c.status} /></td>
                  <td>{c.sentCount} / {c.recipientCount}</td>
                  <td><button type="button" className="secondary-button" onClick={() => handleSend(c.id)}>Send SMS</button></td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>
    </section>
  );
}

export function AdsWorkspace() {
  const [integrations, setIntegrations] = useState([]);
  const [ads, setAds] = useState([]);
  const [campaigns, setCampaigns] = useState([]);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');
  const [form, setForm] = useState({
    name: '',
    platform: 'GOOGLE_ADS',
    campaignId: '',
    status: 'PLANNED',
    dataSource: 'MANUAL_ESTIMATE',
    budget: '2500',
    spend: '0',
    impressions: '0',
    clicks: '0',
    conversions: '0',
    utmCampaign: '',
  });

  async function loadAll() {
    setError('');
    try {
      const [intData, adsData, campData] = await Promise.all([
        crmRequest('marketing/integrations'),
        crmRequest('marketing/ads'),
        crmRequest('marketing/campaigns'),
      ]);
      setIntegrations(Array.isArray(intData) ? intData : []);
      setAds(Array.isArray(adsData) ? adsData : []);
      setCampaigns(Array.isArray(campData) ? campData : []);
    } catch (err) {
      setError(err.message);
    }
  }

  useEffect(() => {
    Promise.all([
      crmRequest('marketing/integrations'),
      crmRequest('marketing/ads'),
      crmRequest('marketing/campaigns'),
    ])
      .then(([intData, adsData, campData]) => {
        setIntegrations(Array.isArray(intData) ? intData : []);
        setAds(Array.isArray(adsData) ? adsData : []);
        setCampaigns(Array.isArray(campData) ? campData : []);
      })
      .catch((err) => setError(err.message));
  }, []);

  async function handleCreate(e) {
    e.preventDefault();
    setError('');
    setSuccess('');
    try {
      await crmRequest('marketing/ads', {
        method: 'POST',
        body: JSON.stringify({
          ...form,
          campaignId: form.campaignId || null,
          budget: Number(form.budget || 0),
          spend: Number(form.spend || 0),
          impressions: Number(form.impressions || 0),
          clicks: Number(form.clicks || 0),
          conversions: Number(form.conversions || 0),
        }),
      });
      setForm({ ...form, name: '' });
      setSuccess('Ad campaign saved.');
      await loadAll();
    } catch (err) {
      setError(err.message);
    }
  }

  async function handleDelete(id) {
    await crmRequest(`marketing/ads/${id}`, { method: 'DELETE' });
    await loadAll();
  }

  const totalSpend = ads.reduce((s, a) => s + Number(a.spend || 0), 0);
  const totalConversions = ads.reduce((s, a) => s + Number(a.conversions || 0), 0);

  return (
    <section className="crm-page">
      <div className="crm-page-heading">
        <div>
          <p className="eyebrow">MARKETING HUB · PAID ADVERTISING</p>
          <h1>Ads</h1>
          <p className="muted">Ad campaign planning, platform connections, spend tracking, and explicit distinction between synced vs manually entered metrics.</p>
        </div>
      </div>

      <IntegrationBanner integrations={integrations} providerKeys={['GOOGLE_ADS', 'META_ADS', 'LINKEDIN_ADS']} title="Ad Platform Integrations" />
      {error && <div className="error-banner">{error}</div>}
      {success && <div className="success-banner">{success}</div>}

      <KpiRow items={[
        { label: 'Ad Campaigns', value: ads.length },
        { label: 'Recorded Spend', value: formatMoney(totalSpend) },
        { label: 'Recorded Conversions', value: totalConversions },
      ]} />

      <div className="detail-card" style={{ marginBottom: '16px' }}>
        <h2>Plan / Log Ad Campaign</h2>
        <form className="record-form" style={{ padding: 0 }} onSubmit={handleCreate}>
          <div className="form-grid">
            <label>Ad Campaign Name *<input required value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} placeholder="Search Brand Terms - US" /></label>
            <label>Platform
              <select value={form.platform} onChange={(e) => setForm({ ...form, platform: e.target.value })}>
                <option value="GOOGLE_ADS">Google Ads</option>
                <option value="META_ADS">Meta Ads</option>
                <option value="LINKEDIN_ADS">LinkedIn Ads</option>
                <option value="TIKTOK_ADS">TikTok Ads</option>
              </select>
            </label>
            <label>Parent CRM Campaign
              <select value={form.campaignId} onChange={(e) => setForm({ ...form, campaignId: e.target.value })}>
                <option value="">None</option>
                {campaigns.map(({ campaign }) => <option key={campaign.id} value={campaign.id}>{campaign.name}</option>)}
              </select>
            </label>
            <label>Budget (USD)<input type="number" min="0" value={form.budget} onChange={(e) => setForm({ ...form, budget: e.target.value })} /></label>
            <label>Spend (USD)<input type="number" min="0" value={form.spend} onChange={(e) => setForm({ ...form, spend: e.target.value })} /></label>
            <label>Conversions<input type="number" min="0" value={form.conversions} onChange={(e) => setForm({ ...form, conversions: e.target.value })} /></label>
          </div>
          <div><button type="submit" className="primary-button">Save Ad Campaign</button></div>
        </form>
      </div>

      <div className="table-card">
        <div className="table-scroll">
          <table>
            <thead><tr><th>Name</th><th>Platform</th><th>Data Source</th><th>Budget / Spend</th><th>Impressions / Clicks</th><th>Conversions</th><th>Action</th></tr></thead>
            <tbody>
              {ads.length === 0 ? (
                <tr><td colSpan={7} style={{ textAlign: 'center', padding: '20px' }}>No ad campaigns tracked yet.</td></tr>
              ) : ads.map((ad) => (
                <tr key={ad.id}>
                  <td><strong>{ad.name}</strong></td>
                  <td>{ad.platform}</td>
                  <td><StatusPill status={ad.dataSource} /></td>
                  <td>{formatMoney(ad.budget)} / {formatMoney(ad.spend)}</td>
                  <td>{ad.impressions} / {ad.clicks}</td>
                  <td>{ad.conversions}</td>
                  <td><button type="button" className="quiet-button danger-text" onClick={() => handleDelete(ad.id)}>Delete</button></td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>
    </section>
  );
}
