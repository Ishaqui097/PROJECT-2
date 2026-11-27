'use client';

import { useState } from 'react';
import Link from 'next/link';

export default function ForgotPasswordForm() {
  const [email, setEmail] = useState('');
  const [error, setError] = useState('');
  const [result, setResult] = useState(null);
  const [busy, setBusy] = useState(false);

  async function handleSubmit(event) {
    event.preventDefault();
    setError('');
    setResult(null);
    if (!email.trim()) {
      setError('Enter your work email address.');
      return;
    }

    setBusy(true);
    try {
      const response = await fetch('/api/auth/forgot-password', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ email: email.trim() }),
      });
      const payload = await response.json().catch(() => ({}));
      if (!response.ok) {
        throw new Error(payload.message || 'Unable to process password reset request.');
      }
      setResult(payload);
    } catch (err) {
      setError(err.message);
    } finally {
      setBusy(false);
    }
  }

  return (
    <form className="auth-form" onSubmit={handleSubmit} noValidate>
      {error ? (
        <div className="error-banner" role="alert">
          {error}
        </div>
      ) : null}

      {result ? (
        <div className="success-banner" role="status">
          <p style={{ margin: 0 }}>{result.message}</p>
          {result.devResetToken ? (
            <p className="dev-reset-note">
              Development mode (SMTP not configured):{' '}
              <Link className="text-link" href={`/reset-password?token=${encodeURIComponent(result.devResetToken)}`}>
                Continue to reset password
              </Link>
            </p>
          ) : null}
        </div>
      ) : null}

      <div className="auth-field">
        <label htmlFor="forgot-email">Work email</label>
        <input
          id="forgot-email"
          name="email"
          type="email"
          autoComplete="email"
          value={email}
          onChange={(e) => setEmail(e.target.value)}
          placeholder="you@company.com"
          required
        />
      </div>

      <button type="submit" className="primary-button auth-submit" disabled={busy}>
        {busy ? 'Sending instructions…' : 'Send reset instructions'}
      </button>

      <p className="auth-switch">
        Remembered your password? <Link className="text-link" href="/login">Back to sign in</Link>
      </p>
    </form>
  );
}
