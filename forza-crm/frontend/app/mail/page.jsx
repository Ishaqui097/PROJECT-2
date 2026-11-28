import AppShell from '../../components/app-shell';
import MailWorkspace from '../../components/mail/mail-workspace';
import './mail.css';

export const metadata = { title: 'Mail | FORZA-CRM' };

export default async function MailPage({ searchParams }) {
  const params = await searchParams;
  const notice = params?.connection === 'connected' ? 'Your email account is connected.' : params?.connection === 'error' ? 'Email account connection did not complete. Check provider settings and try again.' : '';
  return <AppShell><main className="content-wrap mail-content"><MailWorkspace initialNotice={notice} /></main></AppShell>;
}
