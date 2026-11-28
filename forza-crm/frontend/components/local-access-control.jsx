'use client';

import { useState } from 'react';
import { useRouter } from 'next/navigation';
import { formatUserInitialName } from '../lib/validation';
import AiAssistantDrawer from './crm/ai-assistant-drawer';

export default function LocalAccessControl({ initialUser, initialOrganization }) {
  const router = useRouter();
  const [busy, setBusy] = useState(false);

  async function signOut() {
    setBusy(true);
    try {
      await fetch('/api/auth/logout', { method: 'POST' });
    } finally {
      router.push('/login');
      router.refresh();
    }
  }

  const label = formatUserInitialName(
    initialUser?.firstName,
    initialUser?.lastName,
    initialUser?.displayName || initialUser?.email || initialUser?.subject || 'Authenticated'
  );
  const orgLabel = initialOrganization?.name ? ` · ${initialOrganization.name}` : '';

  return (
    <div className="access-control">
      <AiAssistantDrawer />
      <span className="access-message" role="status" aria-live="polite">
        {label}{orgLabel}
      </span>
      <button className="quiet-button" type="button" disabled={busy} onClick={signOut}>
        {busy ? 'Signing out…' : 'Sign out'}
      </button>
    </div>
  );
}
