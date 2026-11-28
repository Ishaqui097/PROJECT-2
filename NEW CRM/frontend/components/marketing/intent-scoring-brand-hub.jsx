'use client';

import Link from 'next/link';
import { useEffect, useState } from 'react';
import { crmRequest } from '../../lib/crm-client';
import { KpiRow, StatusPill, formatDateTime } from './marketing-shared';

export function BuyerIntentWorkspace() {
  const [signals, setSignals] = useState([]);
  const [accounts, setAccounts] = useState([]);
  const [companies, setCompanies] = useState([]);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');
  const [form, setForm] = useState({
    companyId: '',
    signalType: 'PRICING_PAGE_VISIT',
    signalSource: 'Website Tracking',
    category: 'HIGH_INTENT',
    strengthScore: '80',
    summary: '',
  });

  async function loadAll() {
    setError('');
    try {
      const [intentData, compPage] = await Promise.all([
        crmRequest('marketing/intent'),
        crmRequest('companies?size=50'),
      ]);
      setSignals(Array.isArray(intentData?.signals) ? intentData.signals : []);
      setAccounts(Array.isArray(intentData?.accounts) ? intentData.accounts : []);
      setCompanies(Array.isArray(compPage?.content) ? compPage.content : []);
    } catch (err) {
      setError(err.message);
    }
  }

  useEffect(() => {
    Promise.all([crmRequest('marketing/intent'), crmRequest('companies?size=50')])
      .then(([intentData, compPage]) => {
        setSignals(Array.isArray(intentData?.signals) ? intentData.signals : []);
        setAccounts(Array.isArray(intentData?.accounts) ? intentData.accounts : []);
        setCompanies(Array.isArray(compPage?.content) ? compPage.content : []);
      })
      .catch((err) => setError(err.message));
  }, []);

  async function handleRecord(e) {
    e.preventDefault();
    setError('');
    setSuccess('');
    try {
      await crmRequest('marketing/intent', {
        method: 'POST',
        body: JSON.stringify({
          ...form,
          companyId: form.companyId || null,
          strengthScore: Number(form.strengthScore || 60),
        }),
      });
      setForm({ ...form, summary: '' });
      setSuccess('Buyer intent signal recorded.');
      await loadAll();
    } catch (err) {
      setError(err.message);
    }
  }

  async function handleFollowup(companyId, summary) {
    setError('');
    setSuccess('');
    try {
      await crmRequest('marketing/intent/followup', {
        method: 'POST',
        body: JSON.stringify({ companyId, summary }),
      });
      setSuccess('High-priority follow-up task created in CRM Activities.');
    } catch (err) {
      setError(err.message);
    }
  }

  return (
    <section className="crm-page">
      <div className="crm-page-heading">
        <div>
          <p className="eyebrow">MARKETING HUB · ACCOUNT INTELLIGENCE</p>
          <h1>Buyer Intent</h1>
          <p className="muted">Real CRM engagement signals, CTA conversions, account intent prioritization, and one-click Sales follow-up creation.</p>
        </div>
      </div>

      {error && <div className="error-banner">{error}</div>}
      {success && <div className="success-banner">{success}</div>}

      <KpiRow items={[
        { label: 'Intent Signals', value: signals.length },
        { label: 'High-Intent Signals (≥70)', value: signals.filter((s) => s.strengthScore >= 70).length },
        { label: 'Prioritized Accounts', value: accounts.length },
      ]} />

      <div className="detail-card" style={{ marginBottom: '16px' }}>
        <h2>Record Buyer Intent Signal</h2>
        <form className="record-form" style={{ padding: 0 }} onSubmit={handleRecord}>
          <div className="form-grid">
            <label>Account (Company)
              <select value={form.companyId} onChange={(e) => setForm({ ...form, companyId: e.target.value })}>
                <option value="">Unassigned / Lead-level</option>
                {companies.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
              </select>
            </label>
            <label>Signal Type
              <select value={form.signalType} onChange={(e) => setForm({ ...form, signalType: e.target.value })}>
                <option value="PRICING_PAGE_VISIT">Pricing Page Visit</option>
                <option value="CONTENT_DOWNLOAD">Whitepaper / Case Study</option>
                <option value="CTA_SUBMISSION">CTA Submission</option>
                <option value="EVENT_ATTENDANCE">Event Attendance</option>
                <option value="EXTERNAL_INTENT">External Intent Feed</option>
              </select>
            </label>
            <label>Strength Score (1–100)<input type="number" min="1" max="100" value={form.strengthScore} onChange={(e) => setForm({ ...form, strengthScore: e.target.value })} /></label>
            <label>Summary *<input required value={form.summary} onChange={(e) => setForm({ ...form, summary: e.target.value })} placeholder="Viewed enterprise pricing page 3 times" /></label>
          </div>
          <div><button type="submit" className="primary-button">Log Intent Signal</button></div>
        </form>
      </div>

      {accounts.length > 0 && (
        <div className="table-card" style={{ marginBottom: '16px' }}>
          <div className="associated-heading"><h2>Prioritized Accounts</h2></div>
          <div className="table-scroll">
            <table>
              <thead><tr><th>Company</th><th>Signals</th><th>Peak Strength</th><th>Last Activity</th><th>Action</th></tr></thead>
              <tbody>
                {accounts.map((acc) => (
                  <tr key={acc.companyId}>
                    <td><Link className="text-link" href={`/companies/${acc.companyId}`}>{acc.companyName}</Link></td>
                    <td>{acc.signalCount}</td>
                    <td><strong>{acc.maxStrength} / 100</strong></td>
                    <td>{formatDateTime(acc.lastSignalAt)}</td>
                    <td><button type="button" className="secondary-button" onClick={() => handleFollowup(acc.companyId, `${acc.companyName} (${acc.maxStrength}/100 intent)`)}>Create Sales Task</button></td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      <div className="table-card">
        <div className="associated-heading"><h2>Signal Stream</h2></div>
        <div className="table-scroll">
          <table>
            <thead><tr><th>Signal</th><th>Source</th><th>Strength</th><th>Occurred At</th></tr></thead>
            <tbody>
              {signals.length === 0 ? (
                <tr><td colSpan={4} style={{ textAlign: 'center', padding: '20px' }}>No buyer intent signals recorded yet.</td></tr>
              ) : signals.map((s) => (
                <tr key={s.id}>
                  <td><strong>{s.summary}</strong><span className="record-secondary">{s.signalType} · {s.category}</span></td>
                  <td>{s.signalSource}</td>
                  <td><strong>{s.strengthScore} / 100</strong></td>
                  <td>{formatDateTime(s.occurredAt)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>
    </section>
  );
}

export function LeadScoringWorkspace() {
  const [rules, setRules] = useState([]);
  const [history, setHistory] = useState([]);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');
  const [form, setForm] = useState({
    name: '',
    category: 'DEMOGRAPHIC',
    conditionField: 'JOB_TITLE',
    operator: 'CONTAINS',
    conditionValue: 'VP',
    points: '25',
  });

  async function loadAll() {
    setError('');
    try {
      const data = await crmRequest('marketing/lead-scoring');
      setRules(Array.isArray(data?.rules) ? data.rules : []);
      setHistory(Array.isArray(data?.history) ? data.history : []);
    } catch (err) {
      setError(err.message);
    }
  }

  useEffect(() => {
    crmRequest('marketing/lead-scoring')
      .then((data) => {
        setRules(Array.isArray(data?.rules) ? data.rules : []);
        setHistory(Array.isArray(data?.history) ? data.history : []);
      })
      .catch((err) => setError(err.message));
  }, []);

  async function handleCreateRule(e) {
    e.preventDefault();
    setError('');
    setSuccess('');
    try {
      await crmRequest('marketing/lead-scoring/rules', {
        method: 'POST',
        body: JSON.stringify({ ...form, points: Number(form.points || 0) }),
      });
      setForm({ ...form, name: '' });
      setSuccess('Scoring rule added.');
      await loadAll();
    } catch (err) {
      setError(err.message);
    }
  }

  async function handleRecalculate() {
    setError('');
    setSuccess('');
    try {
      const res = await crmRequest('marketing/lead-scoring/recalculate', { method: 'POST' });
      setHistory(Array.isArray(res?.recentHistory) ? res.recentHistory : []);
      setSuccess(`Recalculated ${res.evaluatedLeads} leads; ${res.updatedLeads} lead scores & priorities updated in PostgreSQL.`);
    } catch (err) {
      setError(err.message);
    }
  }

  async function handleToggle(id) {
    await crmRequest(`marketing/lead-scoring/rules/${id}/toggle`, { method: 'POST' });
    await loadAll();
  }

  async function handleDelete(id) {
    await crmRequest(`marketing/lead-scoring/rules/${id}`, { method: 'DELETE' });
    await loadAll();
  }

  return (
    <section className="crm-page">
      <div className="crm-page-heading">
        <div>
          <p className="eyebrow">MARKETING HUB · INTELLIGENCE</p>
          <h1>Lead Scoring</h1>
          <p className="muted">Configure explicit demographic, engagement, intent, and negative scoring rules with explainable recalculation on live CRM Leads.</p>
        </div>
        <div style={{ display: 'flex', gap: '8px' }}>
          <Link className="secondary-button" href="/leads">Open Leads →</Link>
          <button type="button" className="primary-button" onClick={handleRecalculate}>Recalculate All Leads</button>
        </div>
      </div>

      {error && <div className="error-banner">{error}</div>}
      {success && <div className="success-banner">{success}</div>}

      <div className="detail-card" style={{ marginBottom: '16px' }}>
        <h2>Add Scoring Rule</h2>
        <form className="record-form" style={{ padding: 0 }} onSubmit={handleCreateRule}>
          <div className="form-grid">
            <label>Rule Name *<input required value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} placeholder="Executive Title (VP / Director)" /></label>
            <label>Category
              <select value={form.category} onChange={(e) => setForm({ ...form, category: e.target.value })}>
                <option value="DEMOGRAPHIC">Demographic</option>
                <option value="FIRMOGRAPHIC">Firmographic</option>
                <option value="ENGAGEMENT">Engagement</option>
                <option value="SOURCE">Source Quality</option>
                <option value="NEGATIVE">Negative Signal</option>
              </select>
            </label>
            <label>CRM Field
              <select value={form.conditionField} onChange={(e) => setForm({ ...form, conditionField: e.target.value })}>
                <option value="JOB_TITLE">Job Title</option>
                <option value="SOURCE">Lead Source</option>
                <option value="EMAIL_PRESENT">Email Present</option>
                <option value="PHONE_PRESENT">Phone Present</option>
                <option value="COMPANY_PRESENT">Company Present</option>
                <option value="INTENT_SIGNALS">Intent Signals Count</option>
                <option value="CAMPAIGN_TOUCHES">Campaign Touches Count</option>
              </select>
            </label>
            <label>Operator
              <select value={form.operator} onChange={(e) => setForm({ ...form, operator: e.target.value })}>
                <option value="CONTAINS">Contains</option>
                <option value="EQUALS">Equals</option>
                <option value="EXISTS">Exists</option>
                <option value="GTE">Greater or Equal</option>
              </select>
            </label>
            <label>Match Value<input value={form.conditionValue} onChange={(e) => setForm({ ...form, conditionValue: e.target.value })} placeholder="VP" /></label>
            <label>Points (+ / -)<input type="number" required value={form.points} onChange={(e) => setForm({ ...form, points: e.target.value })} /></label>
          </div>
          <div><button type="submit" className="primary-button">Add Rule</button></div>
        </form>
      </div>

      <div className="table-card" style={{ marginBottom: '16px' }}>
        <div className="associated-heading"><h2>Configured Scoring Rules</h2></div>
        <div className="table-scroll">
          <table>
            <thead><tr><th>Rule</th><th>Condition</th><th>Points</th><th>Status</th><th>Actions</th></tr></thead>
            <tbody>
              {rules.length === 0 ? (
                <tr><td colSpan={5} style={{ textAlign: 'center', padding: '20px' }}>No custom rules yet (recalculation uses built-in baseline until you add rules).</td></tr>
              ) : rules.map((r) => (
                <tr key={r.id}>
                  <td><strong>{r.name}</strong><span className="record-secondary">{r.category}</span></td>
                  <td>{r.conditionField} {r.operator} {r.conditionValue || ''}</td>
                  <td><strong>{r.points >= 0 ? `+${r.points}` : r.points}</strong></td>
                  <td><StatusPill status={r.active ? 'ACTIVE' : 'PAUSED'} /></td>
                  <td>
                    <div className="row-actions">
                      <button type="button" className="quiet-button" onClick={() => handleToggle(r.id)}>{r.active ? 'Disable' : 'Enable'}</button>
                      <button type="button" className="quiet-button danger-text" onClick={() => handleDelete(r.id)}>Delete</button>
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>

      <div className="table-card">
        <div className="associated-heading"><h2>Explainable Score History</h2></div>
        <div className="table-scroll">
          <table>
            <thead><tr><th>Lead</th><th>Change</th><th>Explanation</th><th>Updated</th></tr></thead>
            <tbody>
              {history.length === 0 ? (
                <tr><td colSpan={4} style={{ textAlign: 'center', padding: '20px' }}>Click &ldquo;Recalculate All Leads&rdquo; to score your leads and view explanations.</td></tr>
              ) : history.map((h) => (
                <tr key={h.id}>
                  <td><Link className="text-link" href={`/leads/${h.leadId}`}>{h.leadId.slice(0, 8)}…</Link></td>
                  <td>{h.previousScore} → <strong>{h.newScore}</strong></td>
                  <td style={{ whiteSpace: 'normal', maxWidth: '420px' }}>{h.explanation}</td>
                  <td>{formatDateTime(h.createdAt)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>
    </section>
  );
}

export function BrandManagementWorkspace() {
  const [assets, setAssets] = useState([]);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');
  const [profile, setProfile] = useState({
    brandName: '',
    tagline: '',
    primaryColor: '#147d68',
    secondaryColor: '#172733',
    logoUrl: '',
    toneOfVoice: 'Clear, authoritative, customer-centric',
    targetAudience: '',
    messagingGuidelines: '',
    approvedClaims: '',
    forbiddenTerms: '',
  });
  const [assetForm, setAssetForm] = useState({ name: '', assetType: 'COPY_BLOCK', url: '', contentText: '', tags: '' });
  const [checkText, setCheckText] = useState('');
  const [checkResult, setCheckResult] = useState(null);

  async function loadAll() {
    setError('');
    try {
      const data = await crmRequest('marketing/brand');
      if (data?.profile) {
        setProfile({
          brandName: data.profile.brandName || '',
          tagline: data.profile.tagline || '',
          primaryColor: data.profile.primaryColor || '#147d68',
          secondaryColor: data.profile.secondaryColor || '#172733',
          logoUrl: data.profile.logoUrl || '',
          toneOfVoice: data.profile.toneOfVoice || 'Clear, authoritative, customer-centric',
          targetAudience: data.profile.targetAudience || '',
          messagingGuidelines: data.profile.messagingGuidelines || '',
          approvedClaims: data.profile.approvedClaims || '',
          forbiddenTerms: data.profile.forbiddenTerms || '',
        });
      }
      setAssets(Array.isArray(data?.assets) ? data.assets : []);
    } catch (err) {
      setError(err.message);
    }
  }

  useEffect(() => {
    crmRequest('marketing/brand')
      .then((data) => {
        if (data?.profile) {
          setProfile({
            brandName: data.profile.brandName || '',
            tagline: data.profile.tagline || '',
            primaryColor: data.profile.primaryColor || '#147d68',
            secondaryColor: data.profile.secondaryColor || '#172733',
            logoUrl: data.profile.logoUrl || '',
            toneOfVoice: data.profile.toneOfVoice || 'Clear, authoritative, customer-centric',
            targetAudience: data.profile.targetAudience || '',
            messagingGuidelines: data.profile.messagingGuidelines || '',
            approvedClaims: data.profile.approvedClaims || '',
            forbiddenTerms: data.profile.forbiddenTerms || '',
          });
        }
        setAssets(Array.isArray(data?.assets) ? data.assets : []);
      })
      .catch((err) => setError(err.message));
  }, []);

  async function handleSaveProfile(e) {
    e.preventDefault();
    setError('');
    setSuccess('');
    try {
      await crmRequest('marketing/brand/profile', { method: 'PUT', body: JSON.stringify(profile) });
      setSuccess('Brand identity saved and connected to FORZA AI context.');
      await loadAll();
    } catch (err) {
      setError(err.message);
    }
  }

  async function handleAddAsset(e) {
    e.preventDefault();
    setError('');
    try {
      await crmRequest('marketing/brand/assets', { method: 'POST', body: JSON.stringify(assetForm) });
      setAssetForm({ name: '', assetType: 'COPY_BLOCK', url: '', contentText: '', tags: '' });
      await loadAll();
    } catch (err) {
      setError(err.message);
    }
  }

  async function handleCheckConsistency(e) {
    e.preventDefault();
    const res = await crmRequest('marketing/brand/check', { method: 'POST', body: JSON.stringify({ text: checkText }) });
    setCheckResult(res);
  }

  return (
    <section className="crm-page">
      <div className="crm-page-heading">
        <div>
          <p className="eyebrow">MARKETING HUB · BRAND GOVERNANCE</p>
          <h1>Brand Management</h1>
          <p className="muted">Centralized brand guidelines, visual tokens, approved assets, copy compliance checks, and automatic FORZA AI context.</p>
        </div>
      </div>

      {error && <div className="error-banner">{error}</div>}
      {success && <div className="success-banner">{success}</div>}

      <div className="detail-card" style={{ marginBottom: '16px' }}>
        <h2>Brand Identity Profile (Synced to FORZA AI)</h2>
        <form className="record-form" style={{ padding: 0 }} onSubmit={handleSaveProfile}>
          <div className="form-grid">
            <label>Brand Name *<input required value={profile.brandName} onChange={(e) => setProfile({ ...profile, brandName: e.target.value })} placeholder="FORZA CRM" /></label>
            <label>Tagline<input value={profile.tagline} onChange={(e) => setProfile({ ...profile, tagline: e.target.value })} placeholder="Revenue intelligence without friction" /></label>
            <label>Primary Color<input type="color" value={profile.primaryColor} onChange={(e) => setProfile({ ...profile, primaryColor: e.target.value })} /></label>
            <label>Secondary Color<input type="color" value={profile.secondaryColor} onChange={(e) => setProfile({ ...profile, secondaryColor: e.target.value })} /></label>
            <label className="field-span">Tone of Voice *<input required value={profile.toneOfVoice} onChange={(e) => setProfile({ ...profile, toneOfVoice: e.target.value })} /></label>
            <label className="field-span">Target Audience<input value={profile.targetAudience} onChange={(e) => setProfile({ ...profile, targetAudience: e.target.value })} placeholder="VP Sales, RevOps leaders, B2B SaaS growth teams" /></label>
            <label className="field-span">Messaging Guidelines<textarea rows={2} value={profile.messagingGuidelines} onChange={(e) => setProfile({ ...profile, messagingGuidelines: e.target.value })} /></label>
            <label>Approved Claims<textarea rows={2} value={profile.approvedClaims} onChange={(e) => setProfile({ ...profile, approvedClaims: e.target.value })} /></label>
            <label>Forbidden Terms (comma-separated)<textarea rows={2} value={profile.forbiddenTerms} onChange={(e) => setProfile({ ...profile, forbiddenTerms: e.target.value })} placeholder="cheap, guaranteed #1, spam" /></label>
          </div>
          <div><button type="submit" className="primary-button">Save Brand Profile</button></div>
        </form>
      </div>

      <div className="detail-grid">
        <div className="detail-card">
          <h2>Content Consistency Checker</h2>
          <form className="record-form" style={{ padding: 0 }} onSubmit={handleCheckConsistency}>
            <label>Marketing Copy to Verify<textarea rows={4} value={checkText} onChange={(e) => setCheckText(e.target.value)} placeholder="Paste email, ad, or landing page copy..." /></label>
            <div><button type="submit" className="secondary-button">Check Brand Compliance</button></div>
          </form>
          {checkResult && (
            <div style={{ marginTop: '12px', padding: '10px', borderRadius: '8px', background: checkResult.compliant ? '#edf7f2' : '#fff3f1' }}>
              <strong>Score: {checkResult.score}/100 · {checkResult.compliant ? 'Compliant' : 'Needs Revision'}</strong>
              {checkResult.violations?.map((v) => <div key={v} style={{ color: '#a9443d', fontSize: '12px', marginTop: '4px' }}>• {v}</div>)}
              {checkResult.suggestions?.map((s) => <div key={s} className="muted" style={{ fontSize: '12px', marginTop: '4px' }}>• {s}</div>)}
            </div>
          )}
        </div>

        <div className="detail-card">
          <h2>Approved Brand Assets</h2>
          <form className="record-form" style={{ padding: 0, marginBottom: '12px' }} onSubmit={handleAddAsset}>
            <div className="form-grid">
              <label>Asset Name *<input required value={assetForm.name} onChange={(e) => setAssetForm({ ...assetForm, name: e.target.value })} /></label>
              <label>Type
                <select value={assetForm.assetType} onChange={(e) => setAssetForm({ ...assetForm, assetType: e.target.value })}>
                  <option value="COPY_BLOCK">Approved Copy</option>
                  <option value="LOGO">Logo</option>
                  <option value="GUIDELINE">Guideline Doc</option>
                </select>
              </label>
              <label className="field-span">URL or Copy<input value={assetForm.contentText} onChange={(e) => setAssetForm({ ...assetForm, contentText: e.target.value })} /></label>
            </div>
            <div><button type="submit" className="secondary-button">Add Asset</button></div>
          </form>
          {assets.length === 0 ? <p className="muted">No brand assets added yet.</p> : assets.map((a) => (
            <div key={a.id} style={{ borderTop: '1px solid var(--line)', padding: '8px 0' }}>
              <strong>{a.name}</strong> <span className="status-tag status-active">{a.assetType}</span>
              <div className="muted" style={{ fontSize: '11px' }}>{a.contentText || a.url || '—'}</div>
            </div>
          ))}
        </div>
      </div>
    </section>
  );
}
