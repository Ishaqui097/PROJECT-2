import AppShell from '../components/app-shell';
import BackendStatus from '../components/backend-status';

const roadmap = [
  ['Contacts & companies', 'Customer records and connected company profiles'],
  ['Leads', 'Qualification, ownership and follow-up'],
  ['Deals & pipelines', 'Opportunities, stages and forecast context'],
  ['Activities', 'Tasks, meetings, calls and notes'],
];

export default function HomePage() {
  return <AppShell><main className="content-wrap">
    <div className="page-heading"><div><p className="eyebrow">YOUR WORKSPACE</p><h1>Good morning.</h1><p className="muted">Your CRM foundation is ready to configure.</p></div><BackendStatus /></div>
    <section className="welcome-card" aria-labelledby="welcome-title"><div className="welcome-copy"><span className="welcome-kicker">A clearer way to work</span><h2 id="welcome-title">Bring the next action into focus.</h2><p>FORZA-CRM is being built around connected customer context, reliable workflows and decisions you can act on.</p></div><div className="welcome-mark" aria-hidden="true">F</div></section>
    <section className="section-block" aria-labelledby="foundation-title"><div className="section-heading"><div><p className="eyebrow">FOUNDATION</p><h2 id="foundation-title">The workspace is taking shape</h2></div><span className="phase-pill"><span /> Phase 1</span></div>
      <div className="roadmap-grid">{roadmap.map(([title, detail], index) => <article className="roadmap-card" key={title}><span className="roadmap-number">0{index + 1}</span><h3>{title}</h3><p>{detail}</p><span className="planned-label">Planned</span></article>)}</div>
    </section>
    <section className="principles-card" aria-label="Product principles">
      <div><span className="principle-icon">↗</span><div><h3>Action oriented</h3><p>Surface what needs attention and the next useful step.</p></div></div>
      <div><span className="principle-icon">◎</span><div><h3>Connected context</h3><p>Keep customer relationships and business activity together.</p></div></div>
      <div><span className="principle-icon">⌁</span><div><h3>Built for trust</h3><p>Keep access scoped, data validated and changes accountable.</p></div></div>
    </section>
  </main></AppShell>;
}
