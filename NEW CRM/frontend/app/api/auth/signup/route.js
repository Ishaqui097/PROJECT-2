import { cookies } from 'next/headers';
import { callBackendAuth, setAuthCookie } from '../../../../lib/auth-server';

export async function POST(request) {
  const body = await request.json().catch(() => null);
  if (!body) {
    return Response.json({ code: 'invalid_request', message: 'Invalid request body.' }, { status: 400 });
  }
  const result = await callBackendAuth('/api/v1/auth/signup', { method: 'POST', body });
  if (!result.ok) {
    return Response.json(result.payload, { status: result.status });
  }
  const cookieStore = await cookies();
  setAuthCookie(cookieStore, result.payload.accessToken, result.payload.expiresAt);
  return Response.json(
    { user: result.payload.user, organization: result.payload.organization, expiresAt: result.payload.expiresAt },
    { status: 201, headers: { 'Cache-Control': 'no-store' } }
  );
}
