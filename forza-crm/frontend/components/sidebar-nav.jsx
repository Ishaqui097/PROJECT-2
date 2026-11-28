'use client';

import Link from 'next/link';
import { usePathname } from 'next/navigation';
import { useState } from 'react';
import { NAV_AREAS } from '../lib/navigation';

function resolveAreaFromPath(pathname) {
  if (pathname.startsWith('/marketing')) return 'marketing';
  if (pathname.startsWith('/sales')) return 'sales';
  if (pathname.startsWith('/search') || pathname.startsWith('/activities') || pathname.startsWith('/mail')) return 'data';
  if (pathname.startsWith('/reports')) return 'analytics';
  if (pathname.startsWith('/workflows')) return 'automation';
  if (pathname.startsWith('/settings')) return 'admin';
  return 'crm';
}

function isItemActive(pathname, item) {
  if (!item.href) return false;
  const baseHref = item.href.split('?')[0].split('#')[0];
  if (item.matchExact || baseHref === '/') return pathname === '/';
  if (item.href.includes('?') || item.href.includes('#')) return false;
  return pathname === baseHref || pathname.startsWith(`${baseHref}/`);
}

export default function SidebarNav({ org, workspaceInitials, user, userInitials }) {
  const pathname = usePathname();
  const routeArea = resolveAreaFromPath(pathname);
  const [selectedArea, setSelectedArea] = useState(null);
  const activeAreaId = selectedArea || routeArea;
  const activeArea = NAV_AREAS.find((area) => area.id === activeAreaId) || NAV_AREAS[0];

  function handleAction(action) {
    if (action === 'open-ai' && typeof window !== 'undefined') {
      window.dispatchEvent(new CustomEvent('forza:open-ai'));
    }
  }

  return (
    <aside className="sidebar" aria-label="Main navigation">
      <div className="nav-rail" role="tablist" aria-label="Primary business areas">
        <Link className="rail-brand" href="/" aria-label="FORZA-CRM home">
          <span className="brand-symbol">F</span>
        </Link>

        <div className="rail-items">
          {NAV_AREAS.map((area) => {
            const isCurrent = area.id === activeAreaId;
            return (
              <button
                key={area.id}
                type="button"
                role="tab"
                aria-selected={isCurrent}
                className={`nav-rail-btn ${isCurrent ? 'is-active' : ''}`}
                onClick={() => setSelectedArea(area.id)}
                title={area.label}
              >
                <span className="nav-rail-icon" aria-hidden="true">{area.icon}</span>
                <span className="nav-rail-label">{area.railLabel || area.label}</span>
              </button>
            );
          })}
        </div>

        <div className="rail-footer">
          <span className="profile-avatar" title={user?.displayName || user?.email}>{userInitials}</span>
        </div>
      </div>

      <div className="nav-panel">
        <div className="workspace-switcher">
          <span className="workspace-avatar">{workspaceInitials}</span>
          <span>
            <strong>{org.name}</strong>
            <small>{org.slug} · {org.role}</small>
          </span>
        </div>

        <nav className="nav-tree" aria-label="Workspace modules">
          <div className="nav-area-heading">{activeArea.label}</div>
          {activeArea.categories.map((category) => (
            <div className={`nav-group ${category.divider ? 'has-divider' : ''}`} key={category.id}>
              {category.label && <div className="nav-group-label">{category.label}</div>}
              <div className="nav-list">
                {category.items.map((item) => {
                  if (item.action) {
                    return (
                      <button
                        key={item.label}
                        type="button"
                        className="nav-item nav-action-btn"
                        onClick={() => handleAction(item.action)}
                      >
                        <span className="nav-icon" aria-hidden="true">{item.icon}</span>
                        <span>{item.label}</span>
                      </button>
                    );
                  }
                  const active = isItemActive(pathname, item);
                  return (
                    <Link
                      key={item.label}
                      href={item.href}
                      className={`nav-item ${active ? 'active' : ''}`}
                      aria-current={active ? 'page' : undefined}
                    >
                      <span className="nav-icon" aria-hidden="true">{item.icon}</span>
                      <span>{item.label}</span>
                      {item.badge && <span className="nav-badge">{item.badge}</span>}
                    </Link>
                  );
                })}
              </div>
            </div>
          ))}
        </nav>

        <div className="sidebar-bottom">
          <div className="profile-row">
            <span className="profile-avatar">{userInitials}</span>
            <span>
              <strong>{user.displayName || user.email}</strong>
              <small>{user.email}</small>
            </span>
          </div>
        </div>
      </div>
    </aside>
  );
}
