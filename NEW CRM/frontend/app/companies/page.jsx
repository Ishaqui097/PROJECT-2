import AppShell from '../../components/app-shell';
import CompaniesWorkspace from '../../components/crm/companies-workspace';

export const metadata = { title: 'Companies | FORZA-CRM' };
export default function CompaniesPage() { return <AppShell><main className="content-wrap"><CompaniesWorkspace /></main></AppShell>; }
