import { cookies } from 'next/headers';
import { ACCESS_TOKEN_COOKIE, callBackendAuth, setAuthCookie } from '../../../../lib/auth-server';

export async function POST(request) {
  const cookieStore = await cookies();
  const token = cookieStore.get(ACCESS_TOKEN_COOKIE)?.value;
  if (!token) {
    return Response.json({ code: 'authentication_required', message: 'Sign in required.' }, { status: 401 });
  }
  const body = await request.json().catch(() => null);
  if (!body) {
    return Response.json({ code: 'invalid_request', message: 'Invalid request body.' }, { status: 400 });
  }
  const result = await callBackendAuth('/api/v1/onboarding/complete', { method: 'POST', body, token });
  if (!result.ok) {
    return Response.json(result.payload, { status: result.status });
  }
  setAuthCookie(cookieStore, result.payload.accessToken, result.payload.expiresAt);
  return Response.json(
    { user: result.payload.user, organization: result.payload.organization, expiresAt: result.payload.expiresAt },
    { status: 201, headers: { 'Cache-Control': 'no-store' } }
  );
}
