import { cookies } from 'next/headers';

const cookieName = 'forza_access_token';
const backendUrl = process.env.BACKEND_API_URL || 'http://localhost:8080';

export async function POST() {
  if (process.env.NODE_ENV !== 'development' || process.env.LOCAL_AUTH_ENABLED !== 'true') {
    return Response.json({ code: 'not_available', message: 'Local sign-in is disabled.' }, { status: 404 });
  }

  try {
    const response = await fetch(`${backendUrl}/api/dev/session`, {
      method: 'POST',
      cache: 'no-store',
      signal: AbortSignal.timeout(5000),
    });
    if (!response.ok) return Response.json({ code: 'local_auth_unavailable', message: 'Start the backend with the local profile first.' }, { status: 503 });
    const session = await response.json();
    if (typeof session.accessToken !== 'string' || session.accessToken.length < 40) {
      return Response.json({ code: 'local_auth_invalid', message: 'The local session response was invalid.' }, { status: 502 });
    }
    const cookieStore = await cookies();
    cookieStore.set(cookieName, session.accessToken, {
      httpOnly: true,
      secure: false,
      sameSite: 'lax',
      path: '/',
      expires: new Date(session.expiresAt),
    });
    return Response.json({ authenticated: true, expiresAt: session.expiresAt }, { headers: { 'Cache-Control': 'no-store' } });
  } catch {
    return Response.json({ code: 'backend_unavailable', message: 'The local API could not be reached.' }, { status: 502 });
  }
}

export async function DELETE() {
  const cookieStore = await cookies();
  cookieStore.delete(cookieName);
  return new Response(null, { status: 204 });
}
