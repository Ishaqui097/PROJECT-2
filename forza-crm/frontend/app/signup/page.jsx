import { redirect } from 'next/navigation';
import AuthShell from '../../components/auth/auth-shell';
import SignupForm from '../../components/auth/signup-form';
import { getServerSession } from '../../lib/auth-server';

export const metadata = {
  title: 'Create account | FORZA-CRM',
};

export default async function SignupPage() {
  const session = await getServerSession();
  if (session.authenticated) {
    redirect(session.user?.onboardingCompleted && session.organization ? '/' : '/onboarding');
  }

  return (
    <AuthShell
      title="Create your FORZA-CRM account"
      subtitle="Set up your credentials to launch your organization workspace."
    >
      <SignupForm />
    </AuthShell>
  );
}
