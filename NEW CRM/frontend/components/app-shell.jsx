import Link from 'next/link';

const modules = [
  { label: 'Dashboard', icon: '▦', active: true },
  { label: 'Contacts', icon: '◉' }, { label: 'Companies', icon: '▤' },
  { label: 'Leads', icon: '◇' }, { label: 'Deals', icon: '↗' }, { label: 'Activities', icon: '◷' },
];

export default function AppShell({ children }) {
  return <div className="app-frame">
    <aside className="sidebar" aria-label="Main navigation">
      <Link className="brand" href="/" aria-label="FORZA-CRM home"><span className="brand-symbol">F</span><span>FORZA<span className="brand-light">CRM</span></span></Link>
      <div className="workspace-switcher"><span className="workspace-avatar">W</span><span><strong>My workspace</strong><small>Workspace setup</small></span><span className="switch-chevron">⌄</span></div>
      <p className="nav-label">WORKSPACE</p>
      <nav className="nav-list" aria-label="Workspace modules">{modules.map((item) => item.active ? <Link href="/" className="nav-item active" aria-current="page" key={item.label}><span className="nav-icon">{item.icon}</span>{item.label}</Link> : <div className="nav-item planned-nav" aria-disabled="true" title="Planned for a later phase" key={item.label}><span className="nav-icon">{item.icon}</span>{item.label}<span className="nav-soon">Soon</span></div>)}</nav>
      <div className="sidebar-bottom"><div className="help-card"><span>⌘</span><div><strong>Built with intention</strong><small>Simple tools. Clear next steps.</small></div></div><div className="profile-row"><span className="profile-avatar">ID</span><span><strong>Identity provider</strong><small>Not configured</small></span></div></div>
    </aside>
    <div className="main-column"><header className="topbar"><div className="breadcrumb"><span>Workspace</span><span className="crumb-separator">/</span><strong>Overview</strong></div><div className="topbar-actions"><span className="secure-label">Phase 1 foundation</span></div></header>{children}<footer className="app-footer"><span>FORZA-CRM</span><span>Foundation · Workspace setup</span></footer></div>
  </div>;
}
