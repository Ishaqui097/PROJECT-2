import { redirect } from 'next/navigation';
import AuthShell from '../../components/auth/auth-shell';
import LoginForm from '../../components/auth/login-form';
import { getServerSession } from '../../lib/auth-server';

export const metadata = {
  title: 'Sign in | FORZA-CRM',
};

export default async function LoginPage({ searchParams }) {
  const session = await getServerSession();
  if (session.authenticated) {
    redirect(session.user?.onboardingCompleted && session.organization ? '/' : '/onboarding');
  }

  const params = await searchParams;
  const sessionExpired = params?.reason === 'session_expired' || session.expired;
  const localAuthEnabled = process.env.NODE_ENV === 'development' && process.env.LOCAL_AUTH_ENABLED === 'true';

  return (
    <AuthShell
      title="Sign in to FORZA-CRM"
      subtitle="Access your organization's customer workspace."
    >
      <LoginForm sessionExpired={sessionExpired} localAuthEnabled={localAuthEnabled} />
    </AuthShell>
  );
}
