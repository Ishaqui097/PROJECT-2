import Link from 'next/link';

export default function AuthShell({ title, subtitle, children, footer }) {
  return (
    <div className="auth-page">
      <aside className="auth-brand-panel" aria-label="FORZA-CRM overview">
        <Link className="auth-brand-logo" href="/login">
          <span className="brand-symbol">F</span>
          <span>
            FORZA<span className="auth-brand-light">CRM</span>
          </span>
        </Link>

        <div className="auth-brand-copy">
          <p className="auth-kicker">WORKSPACE PLATFORM</p>
          <h2>Built for teams that keep customer context clear.</h2>
          <p>
            Manage contacts, companies, and tenant-isolated customer operations in one focused workspace.
          </p>
        </div>

        <ul className="auth-highlights">
          <li>
            <span className="auth-check" aria-hidden="true">✓</span>
            <span>Organization-scoped data boundaries</span>
          </li>
          <li>
            <span className="auth-check" aria-hidden="true">✓</span>
            <span>Role-based workspace access control</span>
          </li>
          <li>
            <span className="auth-check" aria-hidden="true">✓</span>
            <span>Guided workspace onboarding in minutes</span>
          </li>
        </ul>
      </aside>

      <main className="auth-main">
        <div className="auth-card">
          <div className="auth-mobile-brand">
            <span className="brand-symbol">F</span>
            <span>FORZA-CRM</span>
          </div>
          <div className="auth-card-header">
            <h1>{title}</h1>
            {subtitle ? <p className="muted">{subtitle}</p> : null}
          </div>
          {children}
          {footer ? <div className="auth-card-footer">{footer}</div> : null}
        </div>
      </main>
    </div>
  );
}
