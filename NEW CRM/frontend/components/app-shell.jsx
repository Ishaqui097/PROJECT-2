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
      <SidebarNav
        org={org}
        workspaceInitials={workspaceInitials}
        user={user}
        userInitials={userInitials}
      />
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
