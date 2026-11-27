import AppShell from '../../../components/app-shell';
import ContactDetails from '../../../components/crm/contact-details';

export async function generateMetadata({ params }) {
  const { id } = await params;
  return { title: `Contact ${id} | FORZA-CRM` };
}
export default async function ContactDetailPage({ params }) {
  const { id } = await params;
  return <AppShell><main className="content-wrap"><ContactDetails id={id} /></main></AppShell>;
}
