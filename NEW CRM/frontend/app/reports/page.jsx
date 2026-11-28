import AppShell from '../../components/app-shell';
import ReportsWorkspace from '../../components/crm/reports-workspace';

export const metadata = { title: 'Reports | FORZA-CRM' };

export default function ReportsPage() {
  return <AppShell><main className="content-wrap"><ReportsWorkspace /></main></AppShell>;
}
