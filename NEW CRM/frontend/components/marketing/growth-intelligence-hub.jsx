'use client';

import { useEffect, useState } from 'react';
import { crmRequest } from '../../lib/crm-client';
import { IntegrationBanner, KpiRow, StatusPill, formatDateTime } from './marketing-shared';

export function AeoWorkspace() {
  const [integrations, setIntegrations] = useState([]);
  const [topics, setTopics] = useState([]);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');
  const [form, setForm] = useState({ topicPrompt: '', targetBrand: '', competitors: '', targetUrl: '' });

  useEffect(() => {
    Promise.all([crmRequest('marketing/integrations'), crmRequest('marketing/aeo')])
      .then(([intData, aeoData]) => {
        setIntegrations(Array.isArray(intData) ? intData : []);
        setTopics(Array.isArray(aeoData) ? aeoData : []);
      })
      .catch((err) => setError(err.message));
  }, []);

  async function handleCreate(e) {
    e.preventDefault();
    setError('');
    setSuccess('');
    try {
      await crmRequest('marketing/aeo', { method: 'POST', body: JSON.stringify(form) });
      setForm({ topicPrompt: '', targetBrand: form.targetBrand, competitors: '', targetUrl: '' });
      setSuccess('AEO topic prompt saved with content readiness recommendations.');
      await loadAll();
    } catch (err) {
      setError(err.message);
    }
  }

  async function handleAnalyze(id) {
    await crmRequest(`marketing/aeo/${id}/analyze`, { method: 'POST' });
    await loadAll();
  }

  async function handleDelete(id) {
    await crmRequest(`marketing/aeo/${id}`, { method: 'DELETE' });
    await loadAll();
  }

  return (
    <section className="crm-page">
      <div className="crm-page-heading">
        <div>
          <p className="eyebrow">MARKETING HUB · BETA</p>
          <h1>AEO (Answer Engine Optimization)</h1>
          <p className="muted">Track AI answer prompts, brand positioning, competitor mentions, and structured content readiness.</p>
        </div>
      </div>

      <IntegrationBanner integrations={integrations} providerKeys={['AEO_MONITOR']} title="AI Answer Engine Monitor Status" />
      {error && <div className="error-banner">{error}</div>}
      {success && <div className="success-banner">{success}</div>}

      <div className="detail-card" style={{ marginBottom: '16px' }}>
        <h2>Track Answer Engine Prompt</h2>
        <form className="record-form" style={{ padding: 0 }} onSubmit={handleCreate}>
          <div className="form-grid">
            <label className="field-span">AI Prompt / Question *<input required value={form.topicPrompt} onChange={(e) => setForm({ ...form, topicPrompt: e.target.value })} placeholder="What is the best AI-native CRM for mid-market sales teams?" /></label>
            <label>Target Brand *<input required value={form.targetBrand} onChange={(e) => setForm({ ...form, targetBrand: e.target.value })} placeholder="FORZA CRM" /></label>
            <label>Competitors<input value={form.competitors} onChange={(e) => setForm({ ...form, competitors: e.target.value })} placeholder="HubSpot, Salesforce, Pipedrive" /></label>
            <label className="field-span">Canonical Answer Page URL<input value={form.targetUrl} onChange={(e) => setForm({ ...form, targetUrl: e.target.value })} placeholder="https://example.com/ai-crm" /></label>
          </div>
          <div><button type="submit" className="primary-button">Track & Audit Prompt</button></div>
        </form>
      </div>

      <div style={{ display: 'grid', gap: '12px' }}>
        {topics.length === 0 ? (
          <div className="detail-card"><p className="muted">No AEO prompts tracked yet.</p></div>
        ) : topics.map((t) => (
          <div key={t.id} className="detail-card">
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', gap: '12px' }}>
              <div>
                <h2 style={{ marginBottom: '4px' }}>{t.topicPrompt}</h2>
                <div className="muted" style={{ fontSize: '11px' }}>
                  Brand: <strong>{t.targetBrand}</strong> {t.competitors ? `· Competitors: ${t.competitors}` : ''} {t.targetUrl ? `· ${t.targetUrl}` : ''}
                </div>
              </div>
              <div style={{ display: 'flex', gap: '8px', alignItems: 'center' }}>
                <StatusPill status={t.visibilityStatus} />
                <button type="button" className="secondary-button" onClick={() => handleAnalyze(t.id)}>Re-Audit</button>
                <button type="button" className="quiet-button danger-text" onClick={() => handleDelete(t.id)}>Delete</button>
              </div>
            </div>
            {t.aiRecommendations && (
              <pre style={{ margin: '12px 0 0', padding: '10px', background: '#f8faf9', borderRadius: '6px', fontSize: '11px', whiteSpace: 'pre-wrap', fontFamily: 'inherit' }}>
                {t.aiRecommendations}
              </pre>
            )}
          </div>
        ))}
      </div>
    </section>
  );
}

export function SeoWorkspace() {
  const [integrations, setIntegrations] = useState([]);
  const [items, setItems] = useState([]);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');
  const [form, setForm] = useState({
    itemType: 'PAGE',
    keywordOrUrl: '',
    targetKeyword: '',
    pageTitle: '',
    metaDescription: '',
    intentType: 'COMMERCIAL',
  });

  async function loadAll() {
    setError('');
    try {
      const [intData, seoData] = await Promise.all([
        crmRequest('marketing/integrations'),
        crmRequest('marketing/seo'),
      ]);
      setIntegrations(Array.isArray(intData) ? intData : []);
      setItems(Array.isArray(seoData) ? seoData : []);
    } catch (err) {
      setError(err.message);
    }
  }

  useEffect(() => {
    Promise.all([crmRequest('marketing/integrations'), crmRequest('marketing/seo')])
      .then(([intData, seoData]) => {
        setIntegrations(Array.isArray(intData) ? intData : []);
        setItems(Array.isArray(seoData) ? seoData : []);
      })
      .catch((err) => setError(err.message));
  }, []);

  async function handleCreate(e) {
    e.preventDefault();
    setError('');
    setSuccess('');
    try {
      await crmRequest('marketing/seo', { method: 'POST', body: JSON.stringify(form) });
      setForm({ itemType: 'PAGE', keywordOrUrl: '', targetKeyword: '', pageTitle: '', metaDescription: '', intentType: 'COMMERCIAL' });
      setSuccess('SEO item audited and saved.');
      await loadAll();
    } catch (err) {
      setError(err.message);
    }
  }

  async function handleDelete(id) {
    await crmRequest(`marketing/seo/${id}`, { method: 'DELETE' });
    await loadAll();
  }

  return (
    <section className="crm-page">
      <div className="crm-page-heading">
        <div>
          <p className="eyebrow">MARKETING HUB · SEARCH ENGINE OPTIMIZATION</p>
          <h1>SEO</h1>
          <p className="muted">Keyword & landing page tracking, deterministic metadata health scoring, and Search Console integration status.</p>
        </div>
      </div>

      <IntegrationBanner integrations={integrations} providerKeys={['GOOGLE_SEARCH_CONSOLE']} title="Search Console Integration" />
      {error && <div className="error-banner">{error}</div>}
      {success && <div className="success-banner">{success}</div>}

      <div className="detail-card" style={{ marginBottom: '16px' }}>
        <h2>Audit Page Metadata / Track Keyword</h2>
        <form className="record-form" style={{ padding: 0 }} onSubmit={handleCreate}>
          <div className="form-grid">
            <label>Type
              <select value={form.itemType} onChange={(e) => setForm({ ...form, itemType: e.target.value })}>
                <option value="PAGE">Landing Page Audit</option>
                <option value="KEYWORD">Target Keyword</option>
              </select>
            </label>
            <label>Intent
              <select value={form.intentType} onChange={(e) => setForm({ ...form, intentType: e.target.value })}>
                <option value="COMMERCIAL">Commercial</option>
                <option value="TRANSACTIONAL">Transactional</option>
                <option value="INFORMATIONAL">Informational</option>
              </select>
            </label>
            <label>Page URL or Keyword *<input required value={form.keywordOrUrl} onChange={(e) => setForm({ ...form, keywordOrUrl: e.target.value })} placeholder="https://example.com/crm-pricing" /></label>
            <label>Target Keyword<input value={form.targetKeyword} onChange={(e) => setForm({ ...form, targetKeyword: e.target.value })} placeholder="crm pricing" /></label>
            <label className="field-span">Page Title (30–60 chars optimal)<input value={form.pageTitle} onChange={(e) => setForm({ ...form, pageTitle: e.target.value })} placeholder="FORZA CRM Pricing | AI-Native Sales Platform" /></label>
            <label className="field-span">Meta Description (120–160 chars optimal)<textarea rows={2} value={form.metaDescription} onChange={(e) => setForm({ ...form, metaDescription: e.target.value })} /></label>
          </div>
          <div><button type="submit" className="primary-button">Run SEO Audit & Save</button></div>
        </form>
      </div>

      <div className="table-card">
        <div className="table-scroll">
          <table>
            <thead><tr><th>Target</th><th>Intent</th><th>On-Page Score</th><th>Recommendations</th><th>Action</th></tr></thead>
            <tbody>
              {items.length === 0 ? (
                <tr><td colSpan={5} style={{ textAlign: 'center', padding: '20px' }}>No SEO pages or keywords tracked yet.</td></tr>
              ) : items.map((item) => (
                <tr key={item.id}>
                  <td><strong>{item.keywordOrUrl}</strong><span className="record-secondary">{item.pageTitle || item.targetKeyword}</span></td>
                  <td>{item.intentType}</td>
                  <td><strong>{item.seoHealthScore} / 100</strong></td>
                  <td style={{ whiteSpace: 'normal', maxWidth: '380px' }}>{item.recommendations}</td>
                  <td><button type="button" className="quiet-button danger-text" onClick={() => handleDelete(item.id)}>Delete</button></td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>
    </section>
  );
}

export function EventsWorkspace() {
  const [events, setEvents] = useState([]);
  const [selectedEvent, setSelectedEvent] = useState(null);
  const [registrations, setRegistrations] = useState([]);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');
  const [eventForm, setEventForm] = useState({ title: '', eventType: 'WEBINAR', startsAt: '2026-12-15T16:00', locationOrUrl: '', capacity: '100', description: '' });
  const [regForm, setRegForm] = useState({ attendeeName: '', attendeeEmail: '', companyName: '' });

  async function loadAll() {
    setError('');
    try {
      const data = await crmRequest('marketing/events');
      const list = Array.isArray(data) ? data : [];
      setEvents(list);
      if (list.length > 0 && !selectedEvent) {
        selectEvent(list[0]);
      }
    } catch (err) {
      setError(err.message);
    }
  }

  async function selectEvent(ev) {
    setSelectedEvent(ev);
    const regs = await crmRequest(`marketing/events/${ev.id}/registrations`);
    setRegistrations(Array.isArray(regs) ? regs : []);
  }

  useEffect(() => {
    crmRequest('marketing/events')
      .then((data) => {
        const list = Array.isArray(data) ? data : [];
        setEvents(list);
      })
      .catch((err) => setError(err.message));
  }, []);

  async function handleCreateEvent(e) {
    e.preventDefault();
    setError('');
    setSuccess('');
    try {
      const iso = new Date(eventForm.startsAt).toISOString();
      const created = await crmRequest('marketing/events', {
        method: 'POST',
        body: JSON.stringify({ ...eventForm, startsAt: iso, capacity: Number(eventForm.capacity || 0) }),
      });
      setEventForm({ ...eventForm, title: '' });
      setSuccess('Marketing event created.');
      await loadAll();
      await selectEvent(created);
    } catch (err) {
      setError(err.message);
    }
  }

  async function handleRegister(e) {
    e.preventDefault();
    if (!selectedEvent) return;
    setError('');
    setSuccess('');
    try {
      await crmRequest(`marketing/events/${selectedEvent.id}/registrations`, {
        method: 'POST',
        body: JSON.stringify(regForm),
      });
      setRegForm({ attendeeName: '', attendeeEmail: '', companyName: '' });
      setSuccess('Attendee registered.');
      await selectEvent(selectedEvent);
    } catch (err) {
      setError(err.message);
    }
  }

  async function handleSyncToCrm(regId, status) {
    setError('');
    setSuccess('');
    try {
      await crmRequest(`marketing/events/registrations/${regId}/sync`, {
        method: 'POST',
        body: JSON.stringify({ status }),
      });
      setSuccess('Attendee synced to CRM Lead and follow-up task created.');
      await selectEvent(selectedEvent);
    } catch (err) {
      setError(err.message);
    }
  }

  return (
    <section className="crm-page">
      <div className="crm-page-heading">
        <div>
          <p className="eyebrow">MARKETING HUB · CONVERSION & EVENTS</p>
          <h1>Events</h1>
          <p className="muted">Webinars, virtual, and in-person events with registration management, attendance tracking, and CRM Lead/Activity sync.</p>
        </div>
      </div>

      {error && <div className="error-banner">{error}</div>}
      {success && <div className="success-banner">{success}</div>}

      <div className="detail-card" style={{ marginBottom: '16px' }}>
        <h2>Create Marketing Event</h2>
        <form className="record-form" style={{ padding: 0 }} onSubmit={handleCreateEvent}>
          <div className="form-grid">
            <label>Event Title *<input required value={eventForm.title} onChange={(e) => setEventForm({ ...eventForm, title: e.target.value })} placeholder="AI Revenue Summit 2026" /></label>
            <label>Type
              <select value={eventForm.eventType} onChange={(e) => setEventForm({ ...eventForm, eventType: e.target.value })}>
                <option value="WEBINAR">Webinar</option>
                <option value="VIRTUAL">Virtual Conference</option>
                <option value="PHYSICAL">In-Person Event</option>
                <option value="WORKSHOP">Workshop</option>
              </select>
            </label>
            <label>Starts At *<input type="datetime-local" required value={eventForm.startsAt} onChange={(e) => setEventForm({ ...eventForm, startsAt: e.target.value })} /></label>
            <label>Location / Join URL<input value={eventForm.locationOrUrl} onChange={(e) => setEventForm({ ...eventForm, locationOrUrl: e.target.value })} placeholder="https://meet.example.com/summit" /></label>
          </div>
          <div><button type="submit" className="primary-button">Create Event</button></div>
        </form>
      </div>

      <div className="detail-grid">
        <div className="detail-card">
          <h2>Upcoming & Past Events</h2>
          {events.length === 0 ? <p className="muted">No events created yet.</p> : events.map((ev) => (
            <div
              key={ev.id}
              onClick={() => selectEvent(ev)}
              style={{
                padding: '10px',
                borderRadius: '8px',
                border: selectedEvent?.id === ev.id ? '1px solid var(--green)' : '1px solid var(--line)',
                marginBottom: '8px',
                cursor: 'pointer',
              }}
            >
              <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                <strong>{ev.title}</strong>
                <StatusPill status={ev.eventType} />
              </div>
              <div className="muted" style={{ fontSize: '11px', marginTop: '4px' }}>{formatDateTime(ev.startsAt)} · {ev.locationOrUrl || 'TBD'}</div>
            </div>
          ))}
        </div>

        <div className="detail-card">
          <h2>{selectedEvent ? `Registrations: ${selectedEvent.title}` : 'Select an Event'}</h2>
          {selectedEvent && (
            <>
              <form className="record-form" style={{ padding: 0, marginBottom: '12px' }} onSubmit={handleRegister}>
                <div className="form-grid">
                  <label>Name *<input required value={regForm.attendeeName} onChange={(e) => setRegForm({ ...regForm, attendeeName: e.target.value })} /></label>
                  <label>Email *<input required type="email" value={regForm.attendeeEmail} onChange={(e) => setRegForm({ ...regForm, attendeeEmail: e.target.value })} /></label>
                  <label className="field-span">Company<input value={regForm.companyName} onChange={(e) => setRegForm({ ...regForm, companyName: e.target.value })} /></label>
                </div>
                <div><button type="submit" className="secondary-button">Add Registration</button></div>
              </form>
              {registrations.length === 0 ? <p className="muted">No attendees registered yet.</p> : registrations.map((r) => (
                <div key={r.id} style={{ borderTop: '1px solid var(--line)', padding: '8px 0', display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: '8px' }}>
                  <div>
                    <strong>{r.attendeeName}</strong> ({r.attendeeEmail})
                    <div className="muted" style={{ fontSize: '11px' }}>{r.companyName || '—'} · <StatusPill status={r.status} /></div>
                  </div>
                  <button type="button" className="quiet-button" onClick={() => handleSyncToCrm(r.id, 'ATTENDED')}>
                    {r.followupTaskCreated ? 'Synced ✓' : 'Mark Attended & Sync Lead'}
                  </button>
                </div>
              ))}
            </>
          )}
        </div>
      </div>
    </section>
  );
}

export function CtasWorkspace() {
  const [ctas, setCtas] = useState([]);
  const [campaigns, setCampaigns] = useState([]);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');
  const [form, setForm] = useState({ name: '', ctaType: 'INLINE_FORM', headline: '', buttonText: 'Book Demo', campaignId: '', embedSlug: '' });
  const [testSubmit, setTestSubmit] = useState({ slug: '', firstName: '', lastName: '', email: '', companyName: '' });

  async function loadAll() {
    setError('');
    try {
      const [ctaData, campData] = await Promise.all([
        crmRequest('marketing/ctas'),
        crmRequest('marketing/campaigns'),
      ]);
      const list = Array.isArray(ctaData) ? ctaData : [];
      setCtas(list);
      setCampaigns(Array.isArray(campData) ? campData : []);
      if (list.length > 0 && !testSubmit.slug) {
        setTestSubmit((prev) => ({ ...prev, slug: list[0].embedSlug }));
      }
    } catch (err) {
      setError(err.message);
    }
  }

  useEffect(() => {
    Promise.all([crmRequest('marketing/ctas'), crmRequest('marketing/campaigns')])
      .then(([ctaData, campData]) => {
        const list = Array.isArray(ctaData) ? ctaData : [];
        setCtas(list);
        setCampaigns(Array.isArray(campData) ? campData : []);
        if (list.length > 0) {
          setTestSubmit((prev) => (prev.slug ? prev : { ...prev, slug: list[0].embedSlug }));
        }
      })
      .catch((err) => setError(err.message));
  }, []);

  async function handleCreate(e) {
    e.preventDefault();
    setError('');
    setSuccess('');
    try {
      const created = await crmRequest('marketing/ctas', {
        method: 'POST',
        body: JSON.stringify({ ...form, campaignId: form.campaignId || null }),
      });
      setForm({ name: '', ctaType: 'INLINE_FORM', headline: '', buttonText: 'Book Demo', campaignId: '', embedSlug: '' });
      setTestSubmit((prev) => ({ ...prev, slug: created.embedSlug }));
      setSuccess(`CTA "${created.name}" created (slug: ${created.embedSlug}).`);
      await loadAll();
    } catch (err) {
      setError(err.message);
    }
  }

  async function handleTestSubmit(e) {
    e.preventDefault();
    setError('');
    setSuccess('');
    try {
      const res = await crmRequest(`marketing/ctas/${testSubmit.slug}/submit`, {
        method: 'POST',
        body: JSON.stringify(testSubmit),
      });
      setTestSubmit({ ...testSubmit, firstName: '', lastName: '', email: '', companyName: '' });
      setSuccess(`${res.message} (Lead ID: ${res.leadId})`);
      await loadAll();
    } catch (err) {
      setError(err.message);
    }
  }

  async function handleDelete(id) {
    await crmRequest(`marketing/ctas/${id}`, { method: 'DELETE' });
    await loadAll();
  }

  return (
    <section className="crm-page">
      <div className="crm-page-heading">
        <div>
          <p className="eyebrow">MARKETING HUB · CONVERSION & FORMS</p>
          <h1>CTAs</h1>
          <p className="muted">Embeddable calls-to-action and lead capture forms with duplicate detection, campaign attribution, and buyer intent logging.</p>
        </div>
      </div>

      {error && <div className="error-banner">{error}</div>}
      {success && <div className="success-banner">{success}</div>}

      <KpiRow items={[
        { label: 'Active CTAs', value: ctas.length },
        { label: 'Total Clicks', value: ctas.reduce((s, c) => s + (c.clicksCount || 0), 0) },
        { label: 'Total Submissions', value: ctas.reduce((s, c) => s + (c.submissionsCount || 0), 0) },
      ]} />

      <div className="detail-grid">
        <div className="detail-card">
          <h2>Create CTA / Lead Capture Form</h2>
          <form className="record-form" style={{ padding: 0 }} onSubmit={handleCreate}>
            <label>CTA Name *<input required value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} placeholder="Enterprise Demo CTA" /></label>
            <label>Type
              <select value={form.ctaType} onChange={(e) => setForm({ ...form, ctaType: e.target.value })}>
                <option value="INLINE_FORM">Inline Lead Form</option>
                <option value="BUTTON">Action Button</option>
                <option value="BANNER">Banner CTA</option>
                <option value="POPUP_FORM">Modal Form</option>
              </select>
            </label>
            <label>Button Text *<input required value={form.buttonText} onChange={(e) => setForm({ ...form, buttonText: e.target.value })} /></label>
            <label>Linked Campaign
              <select value={form.campaignId} onChange={(e) => setForm({ ...form, campaignId: e.target.value })}>
                <option value="">None</option>
                {campaigns.map(({ campaign }) => <option key={campaign.id} value={campaign.id}>{campaign.name}</option>)}
              </select>
            </label>
            <div><button type="submit" className="primary-button">Create CTA</button></div>
          </form>
        </div>

        <div className="detail-card">
          <h2>Test Form Submission (Creates CRM Lead)</h2>
          <form className="record-form" style={{ padding: 0 }} onSubmit={handleTestSubmit}>
            <label>Target CTA
              <select required value={testSubmit.slug} onChange={(e) => setTestSubmit({ ...testSubmit, slug: e.target.value })}>
                <option value="">Select CTA...</option>
                {ctas.map((c) => <option key={c.id} value={c.embedSlug}>{c.name} ({c.embedSlug})</option>)}
              </select>
            </label>
            <div className="form-grid">
              <label>First Name *<input required value={testSubmit.firstName} onChange={(e) => setTestSubmit({ ...testSubmit, firstName: e.target.value })} /></label>
              <label>Last Name *<input required value={testSubmit.lastName} onChange={(e) => setTestSubmit({ ...testSubmit, lastName: e.target.value })} /></label>
              <label>Email *<input required type="email" value={testSubmit.email} onChange={(e) => setTestSubmit({ ...testSubmit, email: e.target.value })} /></label>
              <label>Company<input value={testSubmit.companyName} onChange={(e) => setTestSubmit({ ...testSubmit, companyName: e.target.value })} /></label>
            </div>
            <div><button type="submit" className="secondary-button" disabled={!testSubmit.slug}>Submit to CRM</button></div>
          </form>
        </div>
      </div>

      <div className="table-card">
        <div className="table-scroll">
          <table>
            <thead><tr><th>CTA</th><th>Type</th><th>Embed Endpoint</th><th>Clicks / Submissions</th><th>Action</th></tr></thead>
            <tbody>
              {ctas.length === 0 ? (
                <tr><td colSpan={5} style={{ textAlign: 'center', padding: '20px' }}>No CTAs created yet.</td></tr>
              ) : ctas.map((c) => (
                <tr key={c.id}>
                  <td><strong>{c.name}</strong><span className="record-secondary">{c.buttonText}</span></td>
                  <td>{c.ctaType}</td>
                  <td><code>/api/v1/marketing/public/cta/{c.organizationId}/{c.embedSlug}/submit</code></td>
                  <td>{c.clicksCount} / <strong>{c.submissionsCount}</strong></td>
                  <td><button type="button" className="quiet-button danger-text" onClick={() => handleDelete(c.id)}>Delete</button></td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>
    </section>
  );
}
