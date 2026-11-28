import AppShell from '../../../components/app-shell';
import LeadDetails from '../../../components/crm/lead-details';

export async function generateMetadata({ params }) {
  const { id } = await params;
  return { title: `Lead ${id} | FORZA-CRM` };
}

export default async function LeadDetailPage({ params }) {
  const { id } = await params;
  return (
    <AppShell>
      <main className="content-wrap">
        <LeadDetails id={id} />
      </main>
    </AppShell>
  );
}
