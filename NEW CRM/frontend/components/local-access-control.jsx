'use client';

import { useEffect, useState } from 'react';

export default function LocalAccessControl({ enabled }) {
  const [session, setSession] = useState(null);
  const [busy, setBusy] = useState(false);
  const [message, setMessage] = useState('Checking access…');

  async function refreshSession() {
    try {
      const response = await fetch('/api/crm/session', { cache: 'no-store' });
      const body = await response.json().catch(() => ({}));
      if (response.ok) {
        setSession(body);
        setMessage(`Connected as ${body.subject}`);
      } else {
        setSession(null);
        setMessage(response.status === 401 ? 'Sign-in required' : (body.message || 'API unavailable'));
      }
    } catch {
      setMessage('API unavailable');
    }
  }

  useEffect(() => {
    let active = true;
    fetch('/api/crm/session', { cache: 'no-store' })
      .then(async (response) => ({ response, body: await response.json().catch(() => ({})) }))
      .then(({ response, body }) => {
        if (!active) return;
        if (response.ok) { setSession(body); setMessage(`Connected as ${body.subject}`); }
        else { setSession(null); setMessage(response.status === 401 ? 'Sign-in required' : (body.message || 'API unavailable')); }
      })
      .catch(() => { if (active) setMessage('API unavailable'); });
    return () => { active = false; };
  }, []);

  async function signIn() {
    setBusy(true);
    setMessage('Connecting…');
    try {
      const response = await fetch('/api/auth/local-session', { method: 'POST' });
      const body = await response.json().catch(() => ({}));
      if (!response.ok) throw new Error(body.message || 'Could not create the local session.');
      await refreshSession();
      window.location.reload();
    } catch (error) {
      setMessage(error.message);
    } finally {
      setBusy(false);
    }
  }

  async function signOut() {
    setBusy(true);
    await fetch('/api/auth/local-session', { method: 'DELETE' });
    setSession(null);
    setMessage('Signed out');
    setBusy(false);
    window.location.reload();
  }

  return <div className="access-control">
    <span className="access-message" role="status" aria-live="polite">{message}</span>
    {session ? <button className="quiet-button" type="button" disabled={busy} onClick={signOut}>Sign out</button>
      : enabled ? <button className="quiet-button access-button" type="button" disabled={busy} onClick={signIn}>{busy ? 'Connecting…' : 'Local sign in'}</button>
        : <span className="access-not-configured">Authentication required</span>}
  </div>;
}
