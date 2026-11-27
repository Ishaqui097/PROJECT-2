'use client';

import { useState } from 'react';
import Link from 'next/link';
import { useRouter } from 'next/navigation';
import PasswordField, { isPasswordStrong } from './password-field';
import { isValidPersonName } from '../../lib/validation';

const EMAIL_PATTERN = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

export default function SignupForm() {
  const router = useRouter();
  const [form, setForm] = useState({
    firstName: '',
    lastName: '',
    email: '',
    password: '',
    confirmPassword: '',
  });
  const [fieldErrors, setFieldErrors] = useState({});
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);

  function updateField(key, value) {
    setForm((prev) => ({ ...prev, [key]: value }));
    setFieldErrors((prev) => ({ ...prev, [key]: undefined }));
  }

  function validateClient() {
    const nextErrors = {};
    if (!form.firstName.trim()) {
      nextErrors.firstName = 'First name is required.';
    } else if (!isValidPersonName(form.firstName)) {
      nextErrors.firstName = 'Please enter a valid first name.';
    }
    if (!form.lastName.trim()) {
      nextErrors.lastName = 'Last name is required.';
    } else if (!isValidPersonName(form.lastName)) {
      nextErrors.lastName = 'Please enter a valid last name.';
    }
    if (!form.email.trim()) {
      nextErrors.email = 'Work email is required.';
    } else if (!EMAIL_PATTERN.test(form.email.trim())) {
      nextErrors.email = 'Enter a valid work email address.';
    }
    if (!isPasswordStrong(form.password)) {
      nextErrors.password = 'Password must meet all requirements below.';
    }
    if (form.password !== form.confirmPassword) {
      nextErrors.confirmPassword = 'Passwords do not match.';
    }
    setFieldErrors(nextErrors);
    return Object.keys(nextErrors).length === 0;
  }

  async function handleSubmit(event) {
    event.preventDefault();
    setError('');
    if (!validateClient()) return;

    setBusy(true);
    try {
      const response = await fetch('/api/auth/signup', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          firstName: form.firstName.trim(),
          lastName: form.lastName.trim(),
          email: form.email.trim(),
          password: form.password,
          confirmPassword: form.confirmPassword,
        }),
      });
      const payload = await response.json().catch(() => ({}));
      if (!response.ok) {
        if (payload.fieldErrors) setFieldErrors(payload.fieldErrors);
        throw new Error(payload.message || 'Could not create your account.');
      }
      router.push('/onboarding');
      router.refresh();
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

      <div className="auth-grid-two">
        <div className="auth-field">
          <label htmlFor="signup-first-name">
            First name <span className="required-mark" aria-hidden="true">*</span>
          </label>
          <input
            id="signup-first-name"
            name="firstName"
            type="text"
            autoComplete="given-name"
            value={form.firstName}
            onChange={(e) => updateField('firstName', e.target.value)}
            placeholder="Aarav"
            required
          />
          {fieldErrors.firstName ? <span className="field-error" role="alert">{fieldErrors.firstName}</span> : null}
        </div>

        <div className="auth-field">
          <label htmlFor="signup-last-name">
            Last name <span className="required-mark" aria-hidden="true">*</span>
          </label>
          <input
            id="signup-last-name"
            name="lastName"
            type="text"
            autoComplete="family-name"
            value={form.lastName}
            onChange={(e) => updateField('lastName', e.target.value)}
            placeholder="Sharma"
            required
          />
          {fieldErrors.lastName ? <span className="field-error" role="alert">{fieldErrors.lastName}</span> : null}
        </div>
      </div>

      <div className="auth-field">
        <label htmlFor="signup-email">
          Work email <span className="required-mark" aria-hidden="true">*</span>
        </label>
        <input
          id="signup-email"
          name="email"
          type="email"
          autoComplete="email"
          value={form.email}
          onChange={(e) => updateField('email', e.target.value)}
          placeholder="aarav@company.com"
          required
        />
        {fieldErrors.email ? <span className="field-error" role="alert">{fieldErrors.email}</span> : null}
      </div>

      <PasswordField
        id="signup-password"
        name="password"
        label="Password"
        value={form.password}
        onChange={(e) => updateField('password', e.target.value)}
        autoComplete="new-password"
        placeholder="Create a strong password"
        showRequirements
        error={fieldErrors.password}
      />

      <PasswordField
        id="signup-confirm-password"
        name="confirmPassword"
        label="Confirm password"
        value={form.confirmPassword}
        onChange={(e) => updateField('confirmPassword', e.target.value)}
        autoComplete="new-password"
        placeholder="Re-enter your password"
        error={fieldErrors.confirmPassword}
      />

      <button type="submit" className="primary-button auth-submit" disabled={busy}>
        {busy ? 'Creating account…' : 'Create account'}
      </button>

      <p className="auth-switch">
        Already have an account? <Link className="text-link" href="/login">Sign in</Link>
      </p>
    </form>
  );
}
