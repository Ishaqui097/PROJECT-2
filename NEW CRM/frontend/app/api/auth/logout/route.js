import { cookies } from 'next/headers';
import { ACCESS_TOKEN_COOKIE, callBackendAuth, clearAuthCookie } from '../../../../lib/auth-server';

export async function POST() {
  const cookieStore = await cookies();
  const token = cookieStore.get(ACCESS_TOKEN_COOKIE)?.value;
  if (token) {
    await callBackendAuth('/api/v1/auth/logout', { method: 'POST', token });
  }
  clearAuthCookie(cookieStore);
  return new Response(null, { status: 204, headers: { 'Cache-Control': 'no-store' } });
}
