import { redirect } from 'next/navigation';
import OnboardingWizard from '../../components/onboarding/onboarding-wizard';
import { getServerSession } from '../../lib/auth-server';

export const metadata = {
  title: 'Workspace onboarding | FORZA-CRM',
};

export default async function OnboardingPage() {
  const session = await getServerSession();
  if (!session.authenticated) {
    redirect(session.expired ? '/login?reason=session_expired' : '/login');
  }
  if (session.user?.onboardingCompleted && session.organization) {
    redirect('/');
  }

  return <OnboardingWizard user={session.user} />;
}
