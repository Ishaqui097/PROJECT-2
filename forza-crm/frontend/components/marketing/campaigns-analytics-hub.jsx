'use client';

import { useEffect, useState } from 'react';
import { crmRequest } from '../../lib/crm-client';
import { KpiRow, StatusPill, formatMoney } from './marketing-shared';

export function CampaignsWorkspace() {
  const [campaigns, setCampaigns] = useState([]);
  const [segments, setSegments] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');
  const [tab, setTab] = useState('campaigns');
  const [selectedSegmentEval, setSelectedSegmentEval] = useState(null);

  const [form, setForm] = useState({
    name: '',
    channel: 'MULTI_CHANNEL',
    objective: 'LEAD_GEN',
    status: 'DRAFT',
    budget: '5000',
    actualSpend: '0',
    utmCampaign: '',
    targetSegmentId: '',
    description: '',
  });

  const [segForm, setSegForm] = useState({
    name: '',
    description: '',
    targetEntity: 'ALL',
    search: '',
    minScore: '',
    status: '',
    requireEmail: false,
  });

  const [importForm, setImportForm] = useState({
    csvContent: 'firstName,lastName,email,phone,company,jobTitle\n',
    defaultSource: 'Marketing Import',
    campaignId: '',
  });

  async function loadAll() {
    try {
      const [campData, segData] = await Promise.all([
        crmRequest('marketing/campaigns'),
        crmRequest('marketing/segments'),
      ]);
      setCampaigns(Array.isArray(campData) ? campData : []);
      setSegments(Array.isArray(segData) ? segData : []);
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    Promise.all([crmRequest('marketing/campaigns'), crmRequest('marketing/segments')])
      .then(([campData, segData]) => {
        setCampaigns(Array.isArray(campData) ? campData : []);
        setSegments(Array.isArray(segData) ? segData : []);
      })
      .catch((err) => setError(err.message))
      .finally(() => setLoading(false));
  }, []);

  async function handleCreateCampaign(e) {
    e.preventDefault();
    setError('');
    setSuccess('');
    try {
      await crmRequest('marketing/campaigns', {
        method: 'POST',
        body: JSON.stringify({
          ...form,
          budget: Number(form.budget || 0),
          actualSpend: Number(form.actualSpend || 0),
          targetSegmentId: form.targetSegmentId || null,
        }),
      });
      setForm({ name: '', channel: 'MULTI_CHANNEL', objective: 'LEAD_GEN', status: 'DRAFT', budget: '5000', actualSpend: '0', utmCampaign: '', targetSegmentId: '', description: '' });
      setSuccess('Campaign created and saved to PostgreSQL.');
      await loadAll();
    } catch (err) {
      setError(err.message);
    }
  }

  async function handleStatusChange(id, status) {
    setError('');
    try {
      await crmRequest(`marketing/campaigns/${id}/status`, {
        method: 'POST',
        body: JSON.stringify({ status }),
      });
      await loadAll();
    } catch (err) {
      setError(err.message);
    }
  }

  async function handleDeleteCampaign(id) {
    setError('');
    try {
      await crmRequest(`marketing/campaigns/${id}`, { method: 'DELETE' });
      await loadAll();
    } catch (err) {
      setError(err.message);
    }
  }

  async function handleCreateSegment(e) {
    e.preventDefault();
    setError('');
    setSuccess('');
    try {
      const criteria = {};
      if (segForm.search) criteria.search = segForm.search;
      if (segForm.minScore) criteria.minScore = Number(segForm.minScore);
      if (segForm.status) criteria.status = segForm.status;
      if (segForm.requireEmail) criteria.requireEmail = true;

      await crmRequest('marketing/segments', {
        method: 'POST',
        body: JSON.stringify({
          name: segForm.name,
          description: segForm.description,
          targetEntity: segForm.targetEntity,
          criteriaJson: JSON.stringify(criteria),
          isDynamic: true,
        }),
      });
      setSegForm({ name: '', description: '', targetEntity: 'ALL', search: '', minScore: '', status: '', requireEmail: false });
      setSuccess('Dynamic audience segment created and evaluated.');
      await loadAll();
    } catch (err) {
      setError(err.message);
    }
  }

  async function handleEvaluateSegment(id) {
    setError('');
    try {
      const data = await crmRequest(`marketing/segments/${id}/evaluate`);
      setSelectedSegmentEval(data);
    } catch (err) {
      setError(err.message);
    }
  }

  async function handleImportCsv(e) {
    e.preventDefault();
    setError('');
    setSuccess('');
    try {
      const res = await crmRequest('marketing/audience/import', {
        method: 'POST',
        body: JSON.stringify({
          ...importForm,
          campaignId: importForm.campaignId || null,
        }),
      });
      setSuccess(`Import finished: ${res.createdLeads} leads created, ${res.skippedDuplicates} duplicates skipped, ${res.errors} errors.`);
    } catch (err) {
      setError(err.message);
    }
  }

  const totalBudget = campaigns.reduce((sum, item) => sum + Number(item.campaign?.budget || 0), 0);
  const totalWon = campaigns.reduce((sum, item) => sum + Number(item.wonRevenue || 0), 0);
  const activeCount = campaigns.filter((item) => item.campaign?.status === 'ACTIVE').length;

  return (
    <section className="crm-page">
      <div className="crm-page-heading">
        <div>
          <p className="eyebrow">MARKETING HUB · CAMPAIGNS & AUDIENCES</p>
          <h1>Campaigns</h1>
          <p className="muted">Multi-channel campaign orchestration, dynamic CRM segmentation, attribution, and CSV audience import/export.</p>
        </div>
        <div style={{ display: 'flex', gap: '8px' }}>
          <button type="button" className={tab === 'campaigns' ? 'primary-button' : 'secondary-button'} onClick={() => setTab('campaigns')}>Campaigns</button>
          <button type="button" className={tab === 'segments' ? 'primary-button' : 'secondary-button'} onClick={() => setTab('segments')}>Dynamic Segments</button>
          <button type="button" className={tab === 'import' ? 'primary-button' : 'secondary-button'} onClick={() => setTab('import')}>CSV Import</button>
        </div>
      </div>

      {error && <div className="error-banner">{error}</div>}
      {success && <div className="success-banner">{success}</div>}

      <KpiRow items={[
        { label: 'Total Campaigns', value: campaigns.length, hint: `${activeCount} active` },
        { label: 'Dynamic Segments', value: segments.length, hint: 'Auto-evaluated from CRM' },
        { label: 'Planned Budget', value: formatMoney(totalBudget) },
        { label: 'Attributed Revenue', value: formatMoney(totalWon), hint: 'Closed-won deals linked' },
      ]} />

      {tab === 'campaigns' && (
        <>
          <div className="detail-card" style={{ marginBottom: '16px' }}>
            <h2>Create Marketing Campaign</h2>
            <form className="record-form" style={{ padding: 0 }} onSubmit={handleCreateCampaign}>
              <div className="form-grid">
                <label>
                  Campaign Name *
                  <input required value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} placeholder="Q4 Enterprise Launch" />
                </label>
                <label>
                  Channel
                  <select value={form.channel} onChange={(e) => setForm({ ...form, channel: e.target.value })}>
                    <option value="MULTI_CHANNEL">Multi-Channel</option>
                    <option value="EMAIL">Email</option>
                    <option value="PAID_ADS">Paid Ads</option>
                    <option value="SEO">SEO</option>
                    <option value="AEO">AEO</option>
                    <option value="SMS">SMS</option>
                    <option value="EVENTS">Events</option>
                  </select>
                </label>
                <label>
                  Objective
                  <select value={form.objective} onChange={(e) => setForm({ ...form, objective: e.target.value })}>
                    <option value="LEAD_GEN">Lead Generation</option>
                    <option value="PIPELINE">Pipeline Acceleration</option>
                    <option value="AWARENESS">Brand Awareness</option>
                    <option value="NURTURE">Lead Nurturing</option>
                    <option value="EVENT">Event Registration</option>
                  </select>
                </label>
                <label>
                  Target Segment
                  <select value={form.targetSegmentId} onChange={(e) => setForm({ ...form, targetSegmentId: e.target.value })}>
                    <option value="">All CRM Audience</option>
                    {segments.map((s) => <option key={s.id} value={s.id}>{s.name} ({s.lastEvaluatedCount})</option>)}
                  </select>
                </label>
                <label>
                  Budget (USD)
                  <input type="number" min="0" value={form.budget} onChange={(e) => setForm({ ...form, budget: e.target.value })} />
                </label>
                <label>
                  UTM Campaign Tag
                  <input value={form.utmCampaign} onChange={(e) => setForm({ ...form, utmCampaign: e.target.value })} placeholder="q4-enterprise-launch" />
                </label>
                <label className="field-span">
                  Description
                  <input value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} placeholder="Campaign brief, target personas, and success criteria" />
                </label>
              </div>
              <div><button type="submit" className="primary-button">Create Campaign</button></div>
            </form>
          </div>

          <div className="table-card">
            <div className="table-scroll">
              {loading ? <div className="loading-state"><span className="spinner" /> Loading campaigns...</div> : (
                <table>
                  <thead>
                    <tr>
                      <th>Campaign</th>
                      <th>Channel</th>
                      <th>Status</th>
                      <th>Budget / Spend</th>
                      <th>CRM Impact</th>
                      <th>Won Revenue</th>
                      <th>Actions</th>
                    </tr>
                  </thead>
                  <tbody>
                    {campaigns.length === 0 ? (
                      <tr><td colSpan={7} style={{ textAlign: 'center', padding: '24px' }}>No marketing campaigns created yet.</td></tr>
                    ) : campaigns.map(({ campaign, leadsCount, contactsCount, dealsCount, pipelineValue, wonRevenue }) => (
                      <tr key={campaign.id}>
                        <td>
                          <strong className="record-primary">{campaign.name}</strong>
                          <span className="record-secondary">{campaign.objective} {campaign.utmCampaign ? `· utm=${campaign.utmCampaign}` : ''}</span>
                        </td>
                        <td>{campaign.channel}</td>
                        <td><StatusPill status={campaign.status} /></td>
                        <td>{formatMoney(campaign.budget)} / {formatMoney(campaign.actualSpend)}</td>
                        <td>{leadsCount} leads · {contactsCount} contacts · {dealsCount} deals ({formatMoney(pipelineValue)})</td>
                        <td>{formatMoney(wonRevenue)}</td>
                        <td>
                          <div className="row-actions">
                            {campaign.status !== 'ACTIVE' && (
                              <button type="button" className="quiet-button" onClick={() => handleStatusChange(campaign.id, 'ACTIVE')}>Launch</button>
                            )}
                            {campaign.status === 'ACTIVE' && (
                              <button type="button" className="quiet-button" onClick={() => handleStatusChange(campaign.id, 'PAUSED')}>Pause</button>
                            )}
                            {campaign.status !== 'ARCHIVED' && (
                              <button type="button" className="quiet-button" onClick={() => handleStatusChange(campaign.id, 'ARCHIVED')}>Archive</button>
                            )}
                            <button type="button" className="quiet-button danger-text" onClick={() => handleDeleteCampaign(campaign.id)}>Delete</button>
                          </div>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              )}
            </div>
          </div>
        </>
      )}

      {tab === 'segments' && (
        <>
          <div className="detail-card" style={{ marginBottom: '16px' }}>
            <h2>Create Dynamic Audience Segment</h2>
            <form className="record-form" style={{ padding: 0 }} onSubmit={handleCreateSegment}>
              <div className="form-grid">
                <label>
                  Segment Name *
                  <input required value={segForm.name} onChange={(e) => setSegForm({ ...segForm, name: e.target.value })} placeholder="High-Score Qualified Leads" />
                </label>
                <label>
                  Target Entity
                  <select value={segForm.targetEntity} onChange={(e) => setSegForm({ ...segForm, targetEntity: e.target.value })}>
                    <option value="ALL">Contacts & Leads</option>
                    <option value="LEADS">Leads Only</option>
                    <option value="CONTACTS">Contacts Only</option>
                  </select>
                </label>
                <label>
                  Search Keyword (Name/Company/Title)
                  <input value={segForm.search} onChange={(e) => setSegForm({ ...segForm, search: e.target.value })} placeholder="VP, SaaS, etc." />
                </label>
                <label>
                  Minimum Lead Score (0–100)
                  <input type="number" min="0" max="100" value={segForm.minScore} onChange={(e) => setSegForm({ ...segForm, minScore: e.target.value })} placeholder="50" />
                </label>
              </div>
              <label style={{ display: 'flex', flexDirection: 'row', alignItems: 'center', gap: '8px' }}>
                <input type="checkbox" style={{ width: 'auto', minHeight: 'auto' }} checked={segForm.requireEmail} onChange={(e) => setSegForm({ ...segForm, requireEmail: e.target.checked })} />
                Require valid email address
              </label>
              <div><button type="submit" className="primary-button">Create & Evaluate Segment</button></div>
            </form>
          </div>

          <div className="table-card" style={{ marginBottom: '16px' }}>
            <div className="table-scroll">
              <table>
                <thead>
                  <tr>
                    <th>Segment</th>
                    <th>Target</th>
                    <th>Matched Records</th>
                    <th>Actions</th>
                  </tr>
                </thead>
                <tbody>
                  {segments.length === 0 ? (
                    <tr><td colSpan={4} style={{ textAlign: 'center', padding: '20px' }}>No dynamic segments created yet.</td></tr>
                  ) : segments.map((seg) => (
                    <tr key={seg.id}>
                      <td>
                        <strong className="record-primary">{seg.name}</strong>
                        <span className="record-secondary">{seg.criteriaJson}</span>
                      </td>
                      <td>{seg.targetEntity}</td>
                      <td><strong>{seg.lastEvaluatedCount}</strong></td>
                      <td>
                        <div className="row-actions">
                          <button type="button" className="quiet-button" onClick={() => handleEvaluateSegment(seg.id)}>Evaluate Live</button>
                          <a className="quiet-button" href={`/api/crm/marketing/segments/${seg.id}/export`}>Export CSV</a>
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>

          {selectedSegmentEval && (
            <div className="detail-card">
              <h2>Live Segment Preview: {selectedSegmentEval.segment.name} ({selectedSegmentEval.matchedCount} matched)</h2>
              <p className="muted" style={{ marginBottom: '10px' }}>
                Email eligible: {selectedSegmentEval.emailEligibleCount} · SMS eligible: {selectedSegmentEval.smsEligibleCount}
              </p>
              <div className="table-scroll">
                <table>
                  <thead><tr><th>Type</th><th>Name</th><th>Email</th><th>Phone</th><th>Score</th><th>Opt-In</th></tr></thead>
                  <tbody>
                    {selectedSegmentEval.members.slice(0, 25).map((m) => (
                      <tr key={`${m.entityType}-${m.id}`}>
                        <td>{m.entityType}</td>
                        <td>{m.fullName}</td>
                        <td>{m.email || '—'}</td>
                        <td>{m.phone || '—'}</td>
                        <td>{m.score ?? '—'}</td>
                        <td>{m.suppressed ? 'Suppressed' : `Email: ${m.emailOptedIn ? 'Yes' : 'No'} / SMS: ${m.smsOptedIn ? 'Yes' : 'No'}`}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>
          )}
        </>
      )}

      {tab === 'import' && (
        <div className="detail-card">
          <h2>Audience CSV Import (With Duplicate Detection)</h2>
          <p className="muted" style={{ marginBottom: '12px' }}>
            Paste CSV rows (`firstName,lastName,email,phone,company,jobTitle`). Existing CRM emails are automatically skipped to prevent duplicates.
          </p>
          <form className="record-form" style={{ padding: 0 }} onSubmit={handleImportCsv}>
            <div className="form-grid">
              <label>
                Default Lead Source
                <input value={importForm.defaultSource} onChange={(e) => setImportForm({ ...importForm, defaultSource: e.target.value })} />
              </label>
              <label>
                Associate with Campaign (Optional)
                <select value={importForm.campaignId} onChange={(e) => setImportForm({ ...importForm, campaignId: e.target.value })}>
                  <option value="">None</option>
                  {campaigns.map(({ campaign }) => <option key={campaign.id} value={campaign.id}>{campaign.name}</option>)}
                </select>
              </label>
              <label className="field-span">
                CSV Content
                <textarea rows={6} value={importForm.csvContent} onChange={(e) => setImportForm({ ...importForm, csvContent: e.target.value })} />
              </label>
            </div>
            <div><button type="submit" className="primary-button">Run Duplicate-Safe Import</button></div>
          </form>
        </div>
      )}
    </section>
  );
}

export function MarketingAnalyticsWorkspace() {
  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    crmRequest('marketing/analytics')
      .then(setData)
      .catch((err) => setError(err.message))
      .finally(() => setLoading(false));
  }, []);

  return (
    <section className="crm-page">
      <div className="crm-page-heading">
        <div>
          <p className="eyebrow">MARKETING HUB · ATTRIBUTION & ROI</p>
          <h1>Marketing Analytics</h1>
          <p className="muted">Database-backed attribution across campaigns, leads, pipeline deals, closed-won revenue, email, SMS, ads, events, and CTAs.</p>
        </div>
      </div>

      {error && <div className="error-banner">{error}</div>}
      {loading ? <div className="loading-state"><span className="spinner" /> Loading marketing analytics...</div> : data && (
        <>
          <div className="detail-card" style={{ marginBottom: '16px', background: '#f8fbf9' }}>
            <strong>Attribution Methodology:</strong>{' '}
            <span className="muted">{data.attributionModelNote}</span>
          </div>

          <KpiRow items={[
            { label: 'Active Campaigns', value: `${data.activeCampaigns} / ${data.totalCampaigns}` },
            { label: 'Total Spend / Budget', value: `${formatMoney(data.totalSpend)} / ${formatMoney(data.totalBudget)}` },
            { label: 'Attributed Leads', value: data.attributedLeads, hint: `${data.totalCtaSubmissions} CTA · ${data.totalEventRegistrations} Events` },
            { label: 'Pipeline Influenced', value: formatMoney(data.pipelineInfluenced), hint: `${data.influencedDeals} deals` },
            { label: 'Won Revenue', value: formatMoney(data.wonRevenueAttributed), hint: data.estimatedRoiPercent != null ? `ROI: ${data.estimatedRoiPercent}%` : 'No spend recorded' },
          ]} />

          <div className="detail-grid">
            <article className="detail-card">
              <h2>Channel Execution Totals</h2>
              <dl className="detail-list">
                <div><dt>Emails Sent</dt><dd>{data.totalEmailSent}</dd></div>
                <div><dt>Emails Suppressed</dt><dd>{data.totalEmailSuppressed}</dd></div>
                <div><dt>SMS Sent</dt><dd>{data.totalSmsSent}</dd></div>
                <div><dt>Ad Conversions</dt><dd>{data.totalAdConversions}</dd></div>
                <div><dt>Event Registrations</dt><dd>{data.totalEventRegistrations}</dd></div>
                <div><dt>High-Intent Signals (≥70)</dt><dd>{data.highIntentSignals}</dd></div>
              </dl>
            </article>

            <article className="detail-card">
              <h2>Leads by Source (Live CRM)</h2>
              {Object.keys(data.leadsBySource || {}).length === 0 ? (
                <p className="muted">No leads recorded yet.</p>
              ) : (
                <div style={{ display: 'grid', gap: '8px' }}>
                  {Object.entries(data.leadsBySource).map(([src, count]) => (
                    <div key={src} style={{ display: 'flex', justifyContent: 'space-between', borderBottom: '1px solid var(--line)', paddingBottom: '6px' }}>
                      <span>{src}</span>
                      <strong>{count}</strong>
                    </div>
                  ))}
                </div>
              )}
            </article>
          </div>

          <div className="table-card">
            <div className="associated-heading"><h2>Campaign Attribution Breakdown</h2></div>
            <div className="table-scroll">
              <table>
                <thead>
                  <tr><th>Campaign</th><th>Channel</th><th>Spend</th><th>Leads</th><th>Deals</th><th>Pipeline</th><th>Won Revenue</th><th>ROI</th></tr>
                </thead>
                <tbody>
                  {(data.campaignBreakdown || []).length === 0 ? (
                    <tr><td colSpan={8} style={{ textAlign: 'center', padding: '20px' }}>Create campaigns and link leads/deals to see attribution.</td></tr>
                  ) : data.campaignBreakdown.map(({ campaign, leadsCount, dealsCount, pipelineValue, wonRevenue, roiPercent }) => (
                    <tr key={campaign.id}>
                      <td><strong>{campaign.name}</strong></td>
                      <td>{campaign.channel}</td>
                      <td>{formatMoney(campaign.actualSpend)}</td>
                      <td>{leadsCount}</td>
                      <td>{dealsCount}</td>
                      <td>{formatMoney(pipelineValue)}</td>
                      <td>{formatMoney(wonRevenue)}</td>
                      <td>{roiPercent != null ? `${roiPercent}%` : '—'}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>
        </>
      )}
    </section>
  );
}
