import AppShell from '../../components/app-shell';
import DealsWorkspace from '../../components/crm/deals-workspace';

export const metadata = { title: 'Deals | FORZA-CRM' };

export default function DealsPage() {
  return <AppShell><main className="content-wrap"><DealsWorkspace /></main></AppShell>;
}
