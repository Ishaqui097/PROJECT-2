import AppShell from '../components/app-shell';
import BackendStatus from '../components/backend-status';
import DashboardWorkspace from '../components/crm/dashboard-workspace';

export default function HomePage() {
  return (
    <AppShell>
      <main className="content-wrap">
        <div className="page-heading">
          <div>
            <p className="eyebrow">YOUR WORKSPACE</p>
            <h1>CRM Dashboard</h1>
            <p className="muted">Live pipeline, revenue, and activity metrics across your organization.</p>
          </div>
          <BackendStatus />
        </div>
        <DashboardWorkspace />
      </main>
    </AppShell>
  );
}
