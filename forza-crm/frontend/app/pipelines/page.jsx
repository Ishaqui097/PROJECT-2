import AppShell from '../../components/app-shell';
import PipelinesWorkspace from '../../components/crm/pipelines-workspace';

export const metadata = { title: 'Pipelines | FORZA-CRM' };

export default function PipelinesPage() {
  return <AppShell><main className="content-wrap"><PipelinesWorkspace /></main></AppShell>;
}
