'use client';

import { useState } from 'react';
import Link from 'next/link';
import { useRouter } from 'next/navigation';
import PasswordField from './password-field';

export default function LoginForm({ sessionExpired = false, localAuthEnabled = false }) {
  const router = useRouter();
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [rememberMe, setRememberMe] = useState(false);
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);

  async function handleSubmit(event) {
    event.preventDefault();
    setError('');
    if (!email.trim() || !password) {
      setError('Enter your email and password.');
      return;
    }

    setBusy(true);
    try {
      const response = await fetch('/api/auth/login', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ email: email.trim(), password, rememberMe }),
      });
      const payload = await response.json().catch(() => ({}));
      if (!response.ok) {
        throw new Error(payload.message || 'Invalid email or password.');
      }
      if (!payload.user?.onboardingCompleted || !payload.organization) {
        router.push('/onboarding');
      } else {
        router.push('/');
      }
      router.refresh();
    } catch (err) {
      setError(err.message);
    } finally {
      setBusy(false);
    }
  }

  async function handleLocalDemoLogin() {
    setError('');
    setBusy(true);
    try {
      const response = await fetch('/api/auth/local-session', { method: 'POST' });
      const payload = await response.json().catch(() => ({}));
      if (!response.ok) throw new Error(payload.message || 'Could not create the local session.');
      router.push('/');
      router.refresh();
    } catch (err) {
      setError(err.message);
    } finally {
      setBusy(false);
    }
  }

  return (
    <form className="auth-form" onSubmit={handleSubmit} noValidate>
      {sessionExpired && !error ? (
        <div className="error-banner" role="status">
          Your session expired. Sign in again to continue.
        </div>
      ) : null}

      {error ? (
        <div className="error-banner" role="alert">
          {error}
        </div>
      ) : null}

      <div className="auth-field">
        <label htmlFor="login-email">Work email</label>
        <input
          id="login-email"
          name="email"
          type="email"
          autoComplete="email"
          value={email}
          onChange={(e) => setEmail(e.target.value)}
          placeholder="you@company.com"
          required
        />
      </div>

      <PasswordField
        id="login-password"
        name="password"
        label="Password"
        value={password}
        onChange={(e) => setPassword(e.target.value)}
        autoComplete="current-password"
        placeholder="Enter your password"
      />

      <div className="auth-row-between">
        <label className="auth-checkbox">
          <input
            type="checkbox"
            checked={rememberMe}
            onChange={(e) => setRememberMe(e.target.checked)}
          />
          <span>Keep me signed in</span>
        </label>
        <Link className="text-link auth-inline-link" href="/forgot-password">
          Forgot password?
        </Link>
      </div>

      <button type="submit" className="primary-button auth-submit" disabled={busy}>
        {busy ? 'Signing in…' : 'Sign in'}
      </button>

      {localAuthEnabled ? (
        <button
          type="button"
          className="secondary-button auth-submit"
          disabled={busy}
          onClick={handleLocalDemoLogin}
        >
          Local sign in
        </button>
      ) : null}

      <p className="auth-switch">
        New to FORZA-CRM? <Link className="text-link" href="/signup">Create an account</Link>
      </p>
    </form>
  );
}
