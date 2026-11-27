'use client';

import { useState } from 'react';

export const PASSWORD_RULES = [
  { id: 'length', label: 'At least 8 characters', test: (v) => v.length >= 8 },
  { id: 'upper', label: 'One uppercase letter', test: (v) => /[A-Z]/.test(v) },
  { id: 'lower', label: 'One lowercase letter', test: (v) => /[a-z]/.test(v) },
  { id: 'digit', label: 'One number', test: (v) => /\d/.test(v) },
  { id: 'special', label: 'One special character', test: (v) => /[^A-Za-z0-9]/.test(v) },
];

export function isPasswordStrong(value) {
  return PASSWORD_RULES.every((rule) => rule.test(value));
}

export default function PasswordField({
  id,
  name,
  label,
  value,
  onChange,
  autoComplete,
  placeholder,
  required = true,
  showRequirements = false,
  error,
}) {
  const [visible, setVisible] = useState(false);

  return (
    <div className="auth-field">
      <label htmlFor={id}>
        {label}
        {required ? <span className="required-mark" aria-hidden="true">*</span> : null}
      </label>
      <div className="password-input-wrap">
        <input
          id={id}
          name={name}
          type={visible ? 'text' : 'password'}
          value={value}
          onChange={onChange}
          autoComplete={autoComplete}
          placeholder={placeholder}
          required={required}
          aria-invalid={error ? 'true' : undefined}
        />
        <button
          type="button"
          className="password-toggle"
          onClick={() => setVisible((prev) => !prev)}
          aria-label={visible ? `Hide ${label.toLowerCase()}` : `Show ${label.toLowerCase()}`}
          aria-pressed={visible}
        >
          {visible ? 'Hide' : 'Show'}
        </button>
      </div>
      {error ? <span className="field-error" role="alert">{error}</span> : null}
      {showRequirements ? (
        <ul className="password-rules" aria-label="Password requirements">
          {PASSWORD_RULES.map((rule) => {
            const passed = rule.test(value);
            return (
              <li key={rule.id} className={passed ? 'rule-pass' : 'rule-pending'}>
                <span aria-hidden="true">{passed ? '✓' : '○'}</span>
                <span>{rule.label}</span>
              </li>
            );
          })}
        </ul>
      ) : null}
    </div>
  );
}
