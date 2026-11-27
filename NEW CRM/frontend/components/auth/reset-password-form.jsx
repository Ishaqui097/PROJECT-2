'use client';

import { useState } from 'react';
import Link from 'next/link';
import PasswordField, { isPasswordStrong } from './password-field';

export default function ResetPasswordForm({ initialToken = '' }) {
  const [token, setToken] = useState(initialToken);
  const [password, setPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [error, setError] = useState('');
  const [successMessage, setSuccessMessage] = useState('');
  const [busy, setBusy] = useState(false);

  async function handleSubmit(event) {
    event.preventDefault();
    setError('');
    setSuccessMessage('');

    if (!token.trim()) {
      setError('Reset token is missing or invalid.');
      return;
    }
    if (!isPasswordStrong(password)) {
      setError('Password must meet all security requirements.');
      return;
    }
    if (password !== confirmPassword) {
      setError('Passwords do not match.');
      return;
    }

    setBusy(true);
    try {
      const response = await fetch('/api/auth/reset-password', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          token: token.trim(),
          password,
          confirmPassword,
        }),
      });
      const payload = await response.json().catch(() => ({}));
      if (!response.ok) {
        throw new Error(payload.message || 'Could not reset password.');
      }
      setSuccessMessage(payload.message || 'Password updated successfully.');
      setPassword('');
      setConfirmPassword('');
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

      {successMessage ? (
        <div className="success-banner" role="status">
          <p style={{ margin: '0 0 6px' }}>{successMessage}</p>
          <Link className="text-link" href="/login">
            Sign in with your new password
          </Link>
        </div>
      ) : null}

      {!initialToken ? (
        <div className="auth-field">
          <label htmlFor="reset-token">Reset token</label>
          <input
            id="reset-token"
            name="token"
            type="text"
            value={token}
            onChange={(e) => setToken(e.target.value)}
            placeholder="Paste your reset token"
            required
          />
        </div>
      ) : null}

      <PasswordField
        id="reset-password"
        name="password"
        label="New password"
        value={password}
        onChange={(e) => setPassword(e.target.value)}
        autoComplete="new-password"
        placeholder="Enter a new password"
        showRequirements
      />

      <PasswordField
        id="reset-confirm-password"
        name="confirmPassword"
        label="Confirm new password"
        value={confirmPassword}
        onChange={(e) => setConfirmPassword(e.target.value)}
        autoComplete="new-password"
        placeholder="Re-enter your new password"
      />

      <button type="submit" className="primary-button auth-submit" disabled={busy || Boolean(successMessage)}>
        {busy ? 'Updating password…' : 'Update password'}
      </button>

      <p className="auth-switch">
        <Link className="text-link" href="/login">Back to sign in</Link>
      </p>
    </form>
  );
}
