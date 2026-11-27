'use client';

import { useEffect, useState } from 'react';
import { useRouter } from 'next/navigation';
import {
  formatUserInitialName,
  isValidCompanyName,
  isValidOptionalText,
  isValidPersonName,
  isValidPhone,
  isValidWebsite,
} from '../../lib/validation';

const COMPANY_SIZES = [
  { value: '', label: 'Select size (optional)' },
  { value: 'MICRO', label: '1–10 employees (Micro)' },
  { value: 'SMALL', label: '11–50 employees (Small)' },
  { value: 'MEDIUM', label: '51–250 employees (Medium)' },
  { value: 'LARGE', label: '251–1,000 employees (Large)' },
  { value: 'ENTERPRISE', label: '1,000+ employees (Enterprise)' },
];

const SLUG_PATTERN = /^[a-z0-9]+(-[a-z0-9]+)*$/;

function toSlug(value) {
  return (value || '')
    .trim()
    .toLowerCase()
    .replace(/[^a-z0-9]+/g, '-')
    .replace(/^-+|-+$/g, '')
    .slice(0, 80);
}

export default function OnboardingWizard({ user }) {
  const router = useRouter();
  const [step, setStep] = useState(1);
  const [slugEdited, setSlugEdited] = useState(false);
  const [slugStatus, setSlugStatus] = useState(null); // { checking, available, slug }
  const [error, setError] = useState('');
  const [fieldErrors, setFieldErrors] = useState({});
  const [busy, setBusy] = useState(false);

  const [form, setForm] = useState({
    firstName: user?.firstName || '',
    lastName: user?.lastName || '',
    jobTitle: user?.jobTitle || '',
    phone: user?.phone || '',
    workspaceName: '',
    workspaceSlug: '',
    website: '',
    companySize: '',
    industry: '',
  });

  function updateField(key, value) {
    setForm((prev) => {
      const next = { ...prev, [key]: value };
      if (key === 'workspaceName' && !slugEdited) {
        next.workspaceSlug = toSlug(value);
      }
      return next;
    });
    if (key === 'workspaceSlug' || (key === 'workspaceName' && !slugEdited)) {
      setSlugStatus(null);
    }
    setFieldErrors((prev) => ({ ...prev, [key]: undefined }));
    setError('');
  }

  useEffect(() => {
    const slug = form.workspaceSlug.trim();
    if (!slug || !SLUG_PATTERN.test(slug)) {
      return;
    }
    let active = true;
    const timer = setTimeout(async () => {
      setSlugStatus({ checking: true, available: null, slug });
      try {
        const res = await fetch(`/api/auth/slug-available?slug=${encodeURIComponent(slug)}`, { cache: 'no-store' });
        const data = await res.json().catch(() => ({}));
        if (active && res.ok) {
          setSlugStatus({ checking: false, available: Boolean(data.available), slug: data.slug });
        }
      } catch {
        if (active) setSlugStatus(null);
      }
    }, 250);
    return () => {
      active = false;
      clearTimeout(timer);
    };
  }, [form.workspaceSlug]);

  function validateStep1() {
    const errors = {};
    if (!form.firstName.trim()) {
      errors.firstName = 'First name is required.';
    } else if (!isValidPersonName(form.firstName)) {
      errors.firstName = 'Please enter a valid first name.';
    }
    if (!form.lastName.trim()) {
      errors.lastName = 'Last name is required.';
    } else if (!isValidPersonName(form.lastName)) {
      errors.lastName = 'Please enter a valid last name.';
    }
    if (!form.phone.trim()) {
      errors.phone = 'Phone number is required.';
    } else if (!isValidPhone(form.phone)) {
      errors.phone = 'Please enter a valid phone number.';
    }
    if (!isValidOptionalText(form.jobTitle)) {
      errors.jobTitle = 'Please enter a valid job title.';
    }
    setFieldErrors(errors);
    return Object.keys(errors).length === 0;
  }

  function validateStep2() {
    const errors = {};
    if (!form.workspaceName.trim()) {
      errors.workspaceName = 'Workspace / company name is required.';
    } else if (!isValidCompanyName(form.workspaceName)) {
      errors.workspaceName = 'Please enter a valid company name.';
    }
    const slug = form.workspaceSlug.trim();
    if (!slug) {
      errors.workspaceSlug = 'Workspace identifier is required.';
    } else if (!SLUG_PATTERN.test(slug)) {
      errors.workspaceSlug = 'Use lowercase letters, numbers, and hyphens only.';
    } else if (slugStatus && !slugStatus.checking && slugStatus.available === false) {
      errors.workspaceSlug = 'This workspace identifier is already in use.';
    }
    if (!form.website.trim()) {
      errors.website = 'Company website is required.';
    } else if (!isValidWebsite(form.website)) {
      errors.website = 'Please enter a valid company website (e.g. https://acme.com).';
    }
    if (!isValidOptionalText(form.industry)) {
      errors.industry = 'Please enter a valid industry.';
    }
    setFieldErrors(errors);
    return Object.keys(errors).length === 0;
  }

  function handleNext() {
    setError('');
    if (step === 1 && validateStep1()) setStep(2);
    else if (step === 2 && validateStep2()) setStep(3);
  }

  function handleBack() {
    setError('');
    setStep((prev) => Math.max(1, prev - 1));
  }

  async function handleComplete(event) {
    event.preventDefault();
    if (busy) return;
    setError('');
    setBusy(true);

    try {
      const response = await fetch('/api/auth/onboarding', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          firstName: form.firstName.trim(),
          lastName: form.lastName.trim(),
          jobTitle: form.jobTitle.trim() || null,
          phone: form.phone.trim() || null,
          workspaceName: form.workspaceName.trim(),
          workspaceSlug: form.workspaceSlug.trim() || null,
          website: form.website.trim() || null,
          companySize: form.companySize || null,
          industry: form.industry.trim() || null,
        }),
      });
      const payload = await response.json().catch(() => ({}));
      if (!response.ok) {
        if (payload.fieldErrors) setFieldErrors(payload.fieldErrors);
        throw new Error(payload.message || 'Could not complete workspace setup.');
      }
      router.push('/');
      router.refresh();
    } catch (err) {
      setError(err.message);
    } finally {
      setBusy(false);
    }
  }

  async function handleSignOut() {
    await fetch('/api/auth/logout', { method: 'POST' });
    router.push('/login');
    router.refresh();
  }

  return (
    <div className="onboarding-page">
      <header className="onboarding-topbar">
        <div className="brand">
          <span className="brand-symbol">F</span>
          <span>
            FORZA<span className="brand-light">CRM</span>
          </span>
        </div>
        <div className="onboarding-user-meta">
          <span className="muted">
            {formatUserInitialName(
              form.firstName || user?.firstName,
              form.lastName || user?.lastName,
              user?.email
            )}
          </span>
          <button type="button" className="quiet-button" onClick={handleSignOut}>
            Sign out
          </button>
        </div>
      </header>

      <main className="onboarding-main">
        <div className="onboarding-card">
          <ol className="onboarding-stepper" aria-label="Onboarding steps">
            {[
              [1, 'Personal profile'],
              [2, 'Create workspace'],
              [3, 'Review & finish'],
            ].map(([num, label]) => (
              <li
                key={num}
                className={`step-item ${step === num ? 'is-current' : step > num ? 'is-complete' : ''}`}
              >
                <span className="step-badge">{step > num ? '✓' : num}</span>
                <span>{label}</span>
              </li>
            ))}
          </ol>

          {error ? (
            <div className="error-banner" role="alert">
              {error}
            </div>
          ) : null}

          <form onSubmit={handleComplete} noValidate>
            {step === 1 ? (
              <section className="onboarding-step" aria-labelledby="step-1-title">
                <p className="eyebrow">STEP 1 OF 3</p>
                <h1 id="step-1-title">Confirm your personal profile</h1>
                <p className="muted">Tell your team who you are. You can update these details later.</p>

                <div className="auth-grid-two">
                  <div className="auth-field">
                    <label htmlFor="ob-first-name">
                      First name <span className="required-mark" aria-hidden="true">*</span>
                    </label>
                    <input
                      id="ob-first-name"
                      type="text"
                      value={form.firstName}
                      onChange={(e) => updateField('firstName', e.target.value)}
                      required
                    />
                    {fieldErrors.firstName ? <span className="field-error" role="alert">{fieldErrors.firstName}</span> : null}
                  </div>
                  <div className="auth-field">
                    <label htmlFor="ob-last-name">
                      Last name <span className="required-mark" aria-hidden="true">*</span>
                    </label>
                    <input
                      id="ob-last-name"
                      type="text"
                      value={form.lastName}
                      onChange={(e) => updateField('lastName', e.target.value)}
                      required
                    />
                    {fieldErrors.lastName ? <span className="field-error" role="alert">{fieldErrors.lastName}</span> : null}
                  </div>
                </div>

                <div className="auth-grid-two">
                  <div className="auth-field">
                    <label htmlFor="ob-job-title">Job title (optional)</label>
                    <input
                      id="ob-job-title"
                      type="text"
                      value={form.jobTitle}
                      onChange={(e) => updateField('jobTitle', e.target.value)}
                      placeholder="Head of Operations"
                    />
                    {fieldErrors.jobTitle ? <span className="field-error" role="alert">{fieldErrors.jobTitle}</span> : null}
                  </div>
                  <div className="auth-field">
                    <label htmlFor="ob-phone">
                      Phone <span className="required-mark" aria-hidden="true">*</span>
                    </label>
                    <input
                      id="ob-phone"
                      type="tel"
                      value={form.phone}
                      onChange={(e) => updateField('phone', e.target.value)}
                      placeholder="+1 555 010 2020"
                      required
                    />
                    {fieldErrors.phone ? <span className="field-error" role="alert">{fieldErrors.phone}</span> : null}
                  </div>
                </div>

                <div className="onboarding-actions">
                  <span />
                  <button type="button" className="primary-button" onClick={handleNext}>
                    Continue
                  </button>
                </div>
              </section>
            ) : null}

            {step === 2 ? (
              <section className="onboarding-step" aria-labelledby="step-2-title">
                <p className="eyebrow">STEP 2 OF 3</p>
                <h1 id="step-2-title">Create your workspace</h1>
                <p className="muted">Your workspace keeps your contacts, companies, and team data isolated.</p>

                <div className="auth-field">
                  <label htmlFor="ob-workspace-name">
                    Workspace / company name <span className="required-mark" aria-hidden="true">*</span>
                  </label>
                  <input
                    id="ob-workspace-name"
                    type="text"
                    value={form.workspaceName}
                    onChange={(e) => updateField('workspaceName', e.target.value)}
                    placeholder="Acme Operations"
                    required
                  />
                  {fieldErrors.workspaceName ? <span className="field-error" role="alert">{fieldErrors.workspaceName}</span> : null}
                </div>

                <div className="auth-field">
                  <label htmlFor="ob-workspace-slug">
                    Workspace identifier <span className="required-mark" aria-hidden="true">*</span>
                  </label>
                  <input
                    id="ob-workspace-slug"
                    type="text"
                    value={form.workspaceSlug}
                    onChange={(e) => {
                      setSlugEdited(true);
                      updateField('workspaceSlug', e.target.value.toLowerCase());
                    }}
                    placeholder="acme-operations"
                    required
                  />
                  {slugStatus?.checking ? (
                    <span className="form-hint">Checking availability…</span>
                  ) : slugStatus?.available === true ? (
                    <span className="slug-ok">Identifier &ldquo;{slugStatus.slug}&rdquo; is available.</span>
                  ) : slugStatus?.available === false ? (
                    <span className="field-error" role="alert">Identifier &ldquo;{slugStatus.slug}&rdquo; is already taken.</span>
                  ) : (
                    <span className="form-hint">Lowercase letters, numbers, and hyphens only.</span>
                  )}
                  {fieldErrors.workspaceSlug ? <span className="field-error" role="alert">{fieldErrors.workspaceSlug}</span> : null}
                </div>

                <div className="auth-grid-two">
                  <div className="auth-field">
                    <label htmlFor="ob-website">
                      Company website <span className="required-mark" aria-hidden="true">*</span>
                    </label>
                    <input
                      id="ob-website"
                      type="url"
                      value={form.website}
                      onChange={(e) => updateField('website', e.target.value)}
                      placeholder="https://acme.example.com"
                      required
                    />
                    {fieldErrors.website ? <span className="field-error" role="alert">{fieldErrors.website}</span> : null}
                  </div>
                  <div className="auth-field">
                    <label htmlFor="ob-company-size">Company size (optional)</label>
                    <select
                      id="ob-company-size"
                      value={form.companySize}
                      onChange={(e) => updateField('companySize', e.target.value)}
                    >
                      {COMPANY_SIZES.map((option) => (
                        <option key={option.value} value={option.value}>
                          {option.label}
                        </option>
                      ))}
                    </select>
                  </div>
                </div>

                <div className="auth-field">
                  <label htmlFor="ob-industry">Industry (optional)</label>
                  <input
                    id="ob-industry"
                    type="text"
                    value={form.industry}
                    onChange={(e) => updateField('industry', e.target.value)}
                    placeholder="Software, Logistics, Financial Services"
                  />
                  {fieldErrors.industry ? <span className="field-error" role="alert">{fieldErrors.industry}</span> : null}
                </div>

                <div className="onboarding-actions">
                  <button type="button" className="secondary-button" onClick={handleBack}>
                    Back
                  </button>
                  <button type="button" className="primary-button" onClick={handleNext}>
                    Review setup
                  </button>
                </div>
              </section>
            ) : null}

            {step === 3 ? (
              <section className="onboarding-step" aria-labelledby="step-3-title">
                <p className="eyebrow">STEP 3 OF 3</p>
                <h1 id="step-3-title">Review and launch workspace</h1>
                <p className="muted">Verify your profile and workspace details before entering FORZA-CRM.</p>

                <div className="review-grid">
                  <div className="review-card">
                    <h2>Your profile</h2>
                    <dl className="review-list">
                      <div>
                        <dt>Name</dt>
                        <dd>{`${form.firstName.trim()} ${form.lastName.trim()}`}</dd>
                      </div>
                      <div>
                        <dt>Email</dt>
                        <dd>{user?.email}</dd>
                      </div>
                      <div>
                        <dt>Job title</dt>
                        <dd>{form.jobTitle.trim() || '—'}</dd>
                      </div>
                      <div>
                        <dt>Phone</dt>
                        <dd>{form.phone.trim() || '—'}</dd>
                      </div>
                    </dl>
                  </div>

                  <div className="review-card">
                    <h2>Workspace configuration</h2>
                    <dl className="review-list">
                      <div>
                        <dt>Workspace name</dt>
                        <dd>{form.workspaceName.trim()}</dd>
                      </div>
                      <div>
                        <dt>Identifier</dt>
                        <dd>{form.workspaceSlug.trim() || toSlug(form.workspaceName)}</dd>
                      </div>
                      <div>
                        <dt>Website</dt>
                        <dd>{form.website.trim() || '—'}</dd>
                      </div>
                      <div>
                        <dt>Role</dt>
                        <dd>Workspace Owner (OWNER)</dd>
                      </div>
                      <div>
                        <dt>Industry</dt>
                        <dd>{form.industry.trim() || '—'}</dd>
                      </div>
                    </dl>
                  </div>
                </div>

                <div className="onboarding-actions">
                  <button type="button" className="secondary-button" onClick={handleBack} disabled={busy}>
                    Back
                  </button>
                  <button type="submit" className="primary-button" disabled={busy}>
                    {busy ? 'Creating workspace…' : 'Complete setup'}
                  </button>
                </div>
              </section>
            ) : null}
          </form>
        </div>
      </main>
    </div>
  );
}
