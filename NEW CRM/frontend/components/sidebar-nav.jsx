'use client';

import Link from 'next/link';
import { usePathname } from 'next/navigation';

const modules = [
  { label: 'Dashboard', href: '/', icon: '▦' },
  { label: 'Contacts', href: '/contacts', icon: '◉' },
  { label: 'Companies', href: '/companies', icon: '▤' },
  { label: 'Leads', icon: '◇' },
  { label: 'Deals', icon: '↗' },
  { label: 'Activities', icon: '◷' },
];

export default function SidebarNav() {
  const pathname = usePathname();
  return <nav className="nav-list" aria-label="Workspace modules">
    {modules.map((item) => item.href ? <Link href={item.href} className={`nav-item ${pathname === item.href || (item.href !== '/' && pathname.startsWith(`${item.href}/`)) ? 'active' : ''}`} aria-current={pathname === item.href ? 'page' : undefined} key={item.label}><span className="nav-icon">{item.icon}</span>{item.label}</Link> : <div className="nav-item planned-nav" aria-disabled="true" title="Planned for a later phase" key={item.label}><span className="nav-icon">{item.icon}</span>{item.label}<span className="nav-soon">Soon</span></div>)}
  </nav>;
}
