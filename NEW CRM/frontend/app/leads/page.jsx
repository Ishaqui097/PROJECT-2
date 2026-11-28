import AppShell from '../../components/app-shell';
import LeadsWorkspace from '../../components/crm/leads-workspace';

export const metadata = { title: 'Leads | FORZA-CRM' };

export default function LeadsPage() {
  return (
    <AppShell>
      <main className="content-wrap">
        <LeadsWorkspace />
      </main>
    </AppShell>
  );
}
