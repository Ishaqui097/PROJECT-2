import AppShell from '../../components/app-shell';
import SettingsWorkspace from '../../components/crm/settings-workspace';

export const metadata = { title: 'Settings | FORZA-CRM' };

export default function SettingsPage() {
  return <AppShell><main className="content-wrap"><SettingsWorkspace /></main></AppShell>;
}
