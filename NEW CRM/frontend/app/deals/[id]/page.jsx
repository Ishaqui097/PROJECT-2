import AppShell from '../../../components/app-shell';
import DealDetails from '../../../components/crm/deal-details';

export async function generateMetadata({ params }) {
  const { id } = await params;
  return { title: `Deal ${id} | FORZA-CRM` };
}

export default async function DealDetailPage({ params }) {
  const { id } = await params;
  return <AppShell><main className="content-wrap"><DealDetails id={id} /></main></AppShell>;
}
