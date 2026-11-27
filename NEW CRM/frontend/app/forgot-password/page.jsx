import { redirect } from 'next/navigation';
import AuthShell from '../../components/auth/auth-shell';
import ForgotPasswordForm from '../../components/auth/forgot-password-form';
import { getServerSession } from '../../lib/auth-server';

export const metadata = {
  title: 'Reset password | FORZA-CRM',
};

export default async function ForgotPasswordPage() {
  const session = await getServerSession();
  if (session.authenticated) {
    redirect(session.user?.onboardingCompleted && session.organization ? '/' : '/onboarding');
  }

  return (
    <AuthShell
      title="Forgot your password?"
      subtitle="Enter your work email and we will prepare password reset instructions."
    >
      <ForgotPasswordForm />
    </AuthShell>
  );
}
