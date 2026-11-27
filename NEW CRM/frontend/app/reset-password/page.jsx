import { redirect } from 'next/navigation';
import AuthShell from '../../components/auth/auth-shell';
import ResetPasswordForm from '../../components/auth/reset-password-form';
import { getServerSession } from '../../lib/auth-server';

export const metadata = {
  title: 'Set new password | FORZA-CRM',
};

export default async function ResetPasswordPage({ searchParams }) {
  const session = await getServerSession();
  if (session.authenticated) {
    redirect(session.user?.onboardingCompleted && session.organization ? '/' : '/onboarding');
  }

  const params = await searchParams;
  const token = typeof params?.token === 'string' ? params.token : '';

  return (
    <AuthShell
      title="Choose a new password"
      subtitle="Your reset link is single-use and expires after 30 minutes."
    >
      <ResetPasswordForm initialToken={token} />
    </AuthShell>
  );
}
