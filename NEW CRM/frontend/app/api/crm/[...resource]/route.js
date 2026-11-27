import { cookies } from 'next/headers';

const backendUrl = process.env.BACKEND_API_URL || 'http://localhost:8080';
const uuidPattern = /^[0-9a-f]{8}-[0-9a-f]{4}-[1-8][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/i;

function resolveBackendPath(parts) {
  if (parts.length === 1 && parts[0] === 'session') return '/api/v1/session';
  if (parts.length === 2 && parts[0] === 'workspace' && parts[1] === 'current') return '/api/v1/workspace/current';
  if (parts.length === 1 && ['contacts', 'companies'].includes(parts[0])) return `/api/v1/${parts[0]}`;
  if (parts.length === 2 && ['contacts', 'companies'].includes(parts[0]) && uuidPattern.test(parts[1])) {
    return `/api/v1/${parts[0]}/${parts[1]}`;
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
      signal: AbortSignal.timeout(15000),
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
export const DELETE = proxy;
