import Link from 'next/link';
import { redirect } from 'next/navigation';
import SidebarNav from './sidebar-nav';
import LocalAccessControl from './local-access-control';
import { getServerSession } from '../lib/auth-server';

function initialsFor(value, fallback) {
  if (!value) return fallback;
  const parts = value.trim().split(/\s+/).filter(Boolean);
  if (parts.length === 0) return fallback;
  if (parts.length === 1) return parts[0].slice(0, 2).toUpperCase();
  return (parts[0][0] + parts[parts.length - 1][0]).toUpperCase();
}

export default async function AppShell({ children }) {
  const session = await getServerSession();
  if (!session.authenticated) {
    redirect(session.expired ? '/login?reason=session_expired' : '/login');
  }
  if (!session.user?.onboardingCompleted || !session.organization) {
    redirect('/onboarding');
  }

  const org = session.organization;
  const user = session.user;
  const workspaceInitials = initialsFor(org.name, 'W');
  const userInitials = initialsFor(user.displayName || `${user.firstName || ''} ${user.lastName || ''}`, 'U');

  return (
    <div className="app-frame">
      <aside className="sidebar" aria-label="Main navigation">
        <Link className="brand" href="/" aria-label="FORZA-CRM home">
          <span className="brand-symbol">F</span>
          <span>
            FORZA<span className="brand-light">CRM</span>
          </span>
        </Link>
        <div className="workspace-switcher">
          <span className="workspace-avatar">{workspaceInitials}</span>
          <span>
            <strong>{org.name}</strong>
            <small>{org.slug} · {org.role}</small>
          </span>
        </div>
        <p className="nav-label">WORKSPACE</p>
        <SidebarNav />
        <div className="sidebar-bottom">
          <div className="help-card">
            <span>⌘</span>
            <div>
              <strong>Built with intention</strong>
              <small>Simple tools. Clear next steps.</small>
            </div>
          </div>
          <div className="profile-row">
            <span className="profile-avatar">{userInitials}</span>
            <span>
              <strong>{user.displayName || user.email}</strong>
              <small>{user.email}</small>
            </span>
          </div>
        </div>
      </aside>
      <div className="main-column">
        <header className="topbar">
          <div className="breadcrumb">
            <Link href="/">{org.name}</Link>
            <span className="crumb-separator">/</span>
            <strong>FORZA-CRM</strong>
          </div>
          <LocalAccessControl
            initialUser={user}
            initialOrganization={org}
          />
        </header>
        {children}
        <footer className="app-footer">
          <span>FORZA-CRM</span>
          <span>Customer relationships · Operations</span>
        </footer>
      </div>
    </div>
  );
}
