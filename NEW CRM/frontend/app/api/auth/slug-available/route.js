import { cookies } from 'next/headers';
import { ACCESS_TOKEN_COOKIE, callBackendAuth } from '../../../../lib/auth-server';

export async function GET(request) {
  const cookieStore = await cookies();
  const token = cookieStore.get(ACCESS_TOKEN_COOKIE)?.value;
  if (!token) {
    return Response.json({ code: 'authentication_required', message: 'Sign in required.' }, { status: 401 });
  }
  const slug = new URL(request.url).searchParams.get('slug') || '';
  const result = await callBackendAuth(`/api/v1/onboarding/slug-available?slug=${encodeURIComponent(slug)}`, {
    method: 'GET',
    token,
  });
  return Response.json(result.payload, { status: result.status, headers: { 'Cache-Control': 'no-store' } });
}
