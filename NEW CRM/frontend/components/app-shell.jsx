import Link from 'next/link';
import SidebarNav from './sidebar-nav';
import LocalAccessControl from './local-access-control';

export default function AppShell({ children }) {
  return <div className="app-frame">
    <aside className="sidebar" aria-label="Main navigation">
      <Link className="brand" href="/" aria-label="FORZA-CRM home"><span className="brand-symbol">F</span><span>FORZA<span className="brand-light">CRM</span></span></Link>
      <div className="workspace-switcher"><span className="workspace-avatar">W</span><span><strong>My workspace</strong><small>Workspace setup</small></span><span className="switch-chevron">⌄</span></div>
      <p className="nav-label">WORKSPACE</p>
      <SidebarNav />
      <div className="sidebar-bottom"><div className="help-card"><span>⌘</span><div><strong>Built with intention</strong><small>Simple tools. Clear next steps.</small></div></div><div className="profile-row"><span className="profile-avatar">ID</span><span><strong>Identity provider</strong><small>Not configured</small></span></div></div>
    </aside>
    <div className="main-column"><header className="topbar"><div className="breadcrumb"><Link href="/">Workspace</Link><span className="crumb-separator">/</span><strong>FORZA-CRM</strong></div><LocalAccessControl enabled={process.env.NODE_ENV === 'development' && process.env.LOCAL_AUTH_ENABLED === 'true'} /></header>{children}<footer className="app-footer"><span>FORZA-CRM</span><span>Customer relationships · Operations</span></footer></div>
  </div>;
}
