import { cookies } from 'next/headers';
import { ACCESS_TOKEN_COOKIE, callBackendAuth, clearAuthCookie } from '../../../../lib/auth-server';

export async function GET() {
  const cookieStore = await cookies();
  const token = cookieStore.get(ACCESS_TOKEN_COOKIE)?.value;
  if (!token) {
    return Response.json({ code: 'authentication_required', message: 'Sign in required.' }, { status: 401 });
  }
  const result = await callBackendAuth('/api/v1/auth/me', { method: 'GET', token });
  if (!result.ok) {
    if (result.status === 401) clearAuthCookie(cookieStore);
    return Response.json(result.payload, { status: result.status });
  }
  return Response.json(result.payload, { status: 200, headers: { 'Cache-Control': 'no-store' } });
}
