import { cookies } from 'next/headers';

const backendUrl = (process.env.BACKEND_API_URL || 'http://localhost:8080').trim().replace(/\/+$/, '');
const uuidPattern = /^[0-9a-f]{8}-[0-9a-f]{4}-[1-8][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/i;

function resolveBackendPath(parts) {
  if (parts.length === 1 && parts[0] === 'session') return '/api/v1/session';
  if (parts.length === 1 && parts[0] === 'search') return '/api/v1/search';
  if (parts.length === 2 && parts[0] === 'reports' && parts[1] === 'overview') return '/api/v1/reports/overview';
  if (parts.length === 3 && parts[0] === 'reports' && parts[1] === 'export' && ['contacts', 'companies', 'leads', 'deals'].includes(parts[2])) {
    return `/api/v1/reports/export/${parts[2]}`;
  }
  if (parts.length === 1 && parts[0] === 'workflows') return '/api/v1/workflows';
  if (parts.length === 2 && parts[0] === 'workflows' && uuidPattern.test(parts[1])) return `/api/v1/workflows/${parts[1]}`;
  if (parts.length === 3 && parts[0] === 'workflows' && uuidPattern.test(parts[1]) && parts[2] === 'toggle') {
    return `/api/v1/workflows/${parts[1]}/toggle`;
  }
  if (parts.length === 4 && parts[0] === 'workflows' && parts[1] === 'notifications' && uuidPattern.test(parts[2]) && parts[3] === 'read') {
    return `/api/v1/workflows/notifications/${parts[2]}/read`;
  }
  if (parts.length === 1 && parts[0] === 'settings') return '/api/v1/settings';
  if (parts.length === 2 && parts[0] === 'settings' && ['options', 'custom-fields', 'workspace'].includes(parts[1])) {
    return `/api/v1/settings/${parts[1]}`;
  }
  if (parts.length === 3 && parts[0] === 'settings' && ['options', 'custom-fields'].includes(parts[1]) && uuidPattern.test(parts[2])) {
    return `/api/v1/settings/${parts[1]}/${parts[2]}`;
  }
  if (parts.length === 2 && parts[0] === 'dashboard' && parts[1] === 'summary') return '/api/v1/dashboard/summary';
  if (parts.length === 2 && parts[0] === 'workspace' && parts[1] === 'current') return '/api/v1/workspace/current';
  if (parts.length === 2 && parts[0] === 'ai' && ['status', 'chat'].includes(parts[1])) return `/api/v1/ai/${parts[1]}`;
  if (parts.length === 2 && parts[0] === 'mail' && parts[1] === 'accounts') return '/api/v1/mail/accounts';
  if (parts.length === 2 && parts[0] === 'mail' && parts[1] === 'ai') return '/api/v1/mail/ai';
  if (parts.length === 4 && parts[0] === 'mail' && parts[1] === 'connections' && ['GOOGLE', 'MICROSOFT'].includes(parts[2]) && parts[3] === 'authorize') return `/api/v1/mail/connections/${parts[2]}/authorize`;
  if (parts.length === 2 && parts[0] === 'mail' && ['messages', 'sync', 'send'].includes(parts[1])) return `/api/v1/mail/${parts[1]}`;
  if (parts.length === 3 && parts[0] === 'mail' && parts[1] === 'messages' && uuidPattern.test(parts[2])) return `/api/v1/mail/messages/${parts[2]}`;
  if (parts.length === 3 && parts[0] === 'mail' && parts[1] === 'accounts' && uuidPattern.test(parts[2])) return `/api/v1/mail/accounts/${parts[2]}`;
  if (parts.length === 2 && parts[0] === 'deals' && parts[1] === 'board') return '/api/v1/deals/board';
  if (parts.length === 1 && ['contacts', 'companies', 'leads', 'deals', 'activities'].includes(parts[0])) {
    return `/api/v1/${parts[0]}`;
  }
  if (parts.length === 2 && ['contacts', 'companies', 'leads', 'deals', 'activities'].includes(parts[0]) && uuidPattern.test(parts[1])) {
    return `/api/v1/${parts[0]}/${parts[1]}`;
  }
  if (parts.length === 3 && parts[0] === 'deals' && uuidPattern.test(parts[1]) && parts[2] === 'stage') {
    return `/api/v1/deals/${parts[1]}/stage`;
  }
  if (parts.length === 3 && parts[0] === 'activities' && uuidPattern.test(parts[1]) && parts[2] === 'complete') {
    return `/api/v1/activities/${parts[1]}/complete`;
  }
  if (parts.length === 3 && parts[0] === 'leads' && uuidPattern.test(parts[1]) && parts[2] === 'convert') {
    return `/api/v1/leads/${parts[1]}/convert`;
  }
  if (parts.length === 3 && parts[0] === 'contacts' && uuidPattern.test(parts[1]) && parts[2] === 'timeline') {
    return `/api/v1/contacts/${parts[1]}/timeline`;
  }
  if (parts.length === 3 && parts[0] === 'companies' && uuidPattern.test(parts[1]) && parts[2] === 'contacts') {
    return `/api/v1/companies/${parts[1]}/contacts`;
  }
  if (
    parts.length === 4 &&
    parts[0] === 'companies' &&
    uuidPattern.test(parts[1]) &&
    parts[2] === 'contacts' &&
    uuidPattern.test(parts[3])
  ) {
    return `/api/v1/companies/${parts[1]}/contacts/${parts[3]}`;
  }
  if (
    parts.length >= 2 &&
    parts.length <= 5 &&
    parts[0] === 'marketing' &&
    parts.every((part) => /^[a-z0-9-]+$/i.test(part))
  ) {
    return `/api/v1/${parts.join('/')}`;
  }
  return null;
}

async function proxy(request, context) {
  const { resource = [] } = await context.params;
  const backendPath = resolveBackendPath(resource);
  if (!backendPath) return Response.json({ code: 'not_found', message: 'CRM endpoint not found.' }, { status: 404 });

  const token = (await cookies()).get('forza_access_token')?.value;
  if (!token) return Response.json({ code: 'authentication_required', message: 'Sign in to access CRM records.' }, { status: 401 });

  const headers = new Headers({ Authorization: `Bearer ${token}`, Accept: 'application/json' });
  const contentType = request.headers.get('content-type');
  if (contentType) headers.set('Content-Type', contentType);
  const requestId = request.headers.get('x-request-id');
  if (requestId) headers.set('X-Request-Id', requestId);

  try {
    const url = new URL(`${backendUrl}${backendPath}`);
    url.search = new URL(request.url).search;
    const response = await fetch(url, {
      method: request.method,
      headers,
      body: ['GET', 'HEAD'].includes(request.method) ? undefined : await request.arrayBuffer(),
      cache: 'no-store',
      signal: AbortSignal.timeout(45000),
    });
    const responseHeaders = new Headers();
    for (const name of ['content-type', 'x-request-id', 'location']) {
      const value = response.headers.get(name);
      if (value) responseHeaders.set(name, value);
    }
    return new Response(response.body, { status: response.status, headers: responseHeaders });
  } catch {
    return Response.json({ code: 'backend_unavailable', message: 'The CRM API could not be reached.' }, { status: 502 });
  }
}

export const GET = proxy;
export const POST = proxy;
export const PUT = proxy;
export const PATCH = proxy;
export const DELETE = proxy;
