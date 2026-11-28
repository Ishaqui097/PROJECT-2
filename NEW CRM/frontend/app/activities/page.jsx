import AppShell from '../../components/app-shell';
import ActivitiesWorkspace from '../../components/crm/activities-workspace';

export const metadata = { title: 'Activities | FORZA-CRM' };

export default function ActivitiesPage() {
  return <AppShell><main className="content-wrap"><ActivitiesWorkspace /></main></AppShell>;
}
