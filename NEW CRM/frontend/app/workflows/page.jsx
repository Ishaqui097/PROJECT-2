import AppShell from '../../components/app-shell';
import WorkflowsWorkspace from '../../components/crm/workflows-workspace';

export const metadata = { title: 'Workflows | FORZA-CRM' };

export default function WorkflowsPage() {
  return <AppShell><main className="content-wrap"><WorkflowsWorkspace /></main></AppShell>;
}
