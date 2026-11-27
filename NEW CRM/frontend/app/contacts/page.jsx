import AppShell from '../../components/app-shell';
import ContactsWorkspace from '../../components/crm/contacts-workspace';

export const metadata = { title: 'Contacts | FORZA-CRM' };
export default async function ContactsPage({ searchParams }) {
  const { companyId = '' } = await searchParams;
  return <AppShell><main className="content-wrap"><ContactsWorkspace initialCompanyId={companyId} /></main></AppShell>;
}
