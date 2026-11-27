import AppShell from '../../../components/app-shell';
import CompanyDetails from '../../../components/crm/company-details';

export async function generateMetadata({ params }) {
  const { id } = await params;
  return { title: `Company ${id} | FORZA-CRM` };
}
export default async function CompanyDetailPage({ params }) {
  const { id } = await params;
  return <AppShell><main className="content-wrap"><CompanyDetails id={id} /></main></AppShell>;
}
