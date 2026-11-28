'use client';

export function formatMoney(value) {
  const num = Number(value || 0);
  return new Intl.NumberFormat(undefined, { style: 'currency', currency: 'USD', maximumFractionDigits: 0 }).format(num);
}

export function formatDateTime(value) {
  if (!value) return '—';
  return new Intl.DateTimeFormat(undefined, { dateStyle: 'medium', timeStyle: 'short' }).format(new Date(value));
}

export function IntegrationBanner({ integrations = [], providerKeys = [], title }) {
  const relevant = providerKeys.length
    ? integrations.filter((item) => providerKeys.includes(item.providerKey))
    : integrations;

  if (!relevant.length) return null;

  return (
    <div className="detail-card" style={{ marginBottom: '16px' }}>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: '12px', flexWrap: 'wrap', marginBottom: '10px' }}>
        <h2 style={{ margin: 0 }}>{title || 'Integration & Provider Status'}</h2>
        <span className="muted" style={{ fontSize: '11px' }}>
          Live external actions require configured provider credentials
        </span>
      </div>
      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(240px, 1fr))', gap: '10px' }}>
        {relevant.map((item) => {
          const connected = item.status === 'CONNECTED';
          return (
            <div
              key={item.providerKey}
              style={{
                border: '1px solid var(--line)',
                borderRadius: '8px',
                padding: '10px 12px',
                background: connected ? '#f4fbf7' : '#fafbfc',
              }}
            >
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: '8px', marginBottom: '4px' }}>
                <strong style={{ fontSize: '12px' }}>{item.displayName}</strong>
                <span className={`status-tag ${connected ? 'status-active' : 'status-inactive'}`}>
                  {connected ? 'Connected' : 'Not Configured'}
                </span>
              </div>
              <p className="muted" style={{ fontSize: '11px', lineHeight: 1.45, margin: 0 }}>
                {item.statusMessage}
              </p>
            </div>
          );
        })}
      </div>
    </div>
  );
}

export function KpiRow({ items }) {
  return (
    <div
      style={{
        display: 'grid',
        gridTemplateColumns: 'repeat(auto-fit, minmax(165px, 1fr))',
        gap: '12px',
        marginBottom: '16px',
      }}
    >
      {items.map((kpi) => (
        <div key={kpi.label} className="detail-card" style={{ padding: '14px 16px' }}>
          <div className="eyebrow" style={{ marginBottom: '6px' }}>{kpi.label}</div>
          <div style={{ fontSize: '20px', fontWeight: 700, color: 'var(--ink)' }}>{kpi.value}</div>
          {kpi.hint && <div className="muted" style={{ fontSize: '11px', marginTop: '4px' }}>{kpi.hint}</div>}
        </div>
      ))}
    </div>
  );
}

export function StatusPill({ status }) {
  const s = String(status || '').toUpperCase();
  const good = ['ACTIVE', 'CONNECTED', 'SENT', 'OPTIMIZED', 'ATTENDED', 'REGISTERED', 'COMPLETED'].includes(s);
  const warn = ['BLOCKED_NO_PROVIDER', 'FAILED', 'PAUSED', 'NEEDS_OPTIMIZATION', 'CANCELLED', 'SKIPPED_SUPPRESSED'].includes(s);
  return (
    <span
      className={`status-tag ${good ? 'status-active' : 'status-inactive'}`}
      style={warn && !good ? { background: '#fff3f1', color: '#a9443d' } : undefined}
    >
      {s.replaceAll('_', ' ')}
    </span>
  );
}
