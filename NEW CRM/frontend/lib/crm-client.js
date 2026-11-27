export class CrmApiError extends Error {
  constructor(message, status, code) {
    super(message);
    this.name = 'CrmApiError';
    this.status = status;
    this.code = code;
  }
}

export async function crmRequest(resource, options = {}) {
  const response = await fetch(`/api/crm/${resource}`, {
    ...options,
    cache: 'no-store',
    headers: { ...(options.body ? { 'Content-Type': 'application/json' } : {}), ...options.headers },
  });
  if (response.status === 204) return null;
  const payload = await response.json().catch(() => ({}));
  if (!response.ok) {
    if (response.status === 401 && typeof window !== 'undefined') {
      window.location.assign('/login?reason=session_expired');
    }
    throw new CrmApiError(payload.message || 'The request could not be completed.', response.status, payload.code);
  }
  return payload;
}

export function recordName(record) {
  return record.fullName || record.name || '';
}

export function formatDate(value) {
  if (!value) return '—';
  return new Intl.DateTimeFormat(undefined, { dateStyle: 'medium' }).format(new Date(value));
}
