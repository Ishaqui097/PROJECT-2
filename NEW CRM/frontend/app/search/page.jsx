import AppShell from '../../components/app-shell';
import GlobalSearchWorkspace from '../../components/crm/global-search-workspace';

export const metadata = { title: 'Global Search | FORZA-CRM' };

export default function SearchPage() {
  return <AppShell><main className="content-wrap"><GlobalSearchWorkspace /></main></AppShell>;
}
