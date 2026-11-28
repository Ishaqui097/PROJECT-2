import { cookies } from 'next/headers';

export const ACCESS_TOKEN_COOKIE = 'forza_access_token';
export const BACKEND_URL = (process.env.BACKEND_API_URL || 'http://localhost:8080').trim().replace(/\/+$/, '');

export function setAuthCookie(cookieStore, accessToken, expiresAt) {
  cookieStore.set(ACCESS_TOKEN_COOKIE, accessToken, {
    httpOnly: true,
    secure: process.env.NODE_ENV === 'production',
    sameSite: 'lax',
    path: '/',
    expires: expiresAt ? new Date(expiresAt) : undefined,
  });
}

export function clearAuthCookie(cookieStore) {
  cookieStore.delete(ACCESS_TOKEN_COOKIE);
}

export async function callBackendAuth(path, { method = 'POST', body, token } = {}) {
  const headers = new Headers({ Accept: 'application/json' });
  if (body !== undefined) headers.set('Content-Type', 'application/json');
  if (token) headers.set('Authorization', `Bearer ${token}`);

  try {
    const response = await fetch(`${BACKEND_URL}${path}`, {
      method,
      headers,
      body: body !== undefined ? JSON.stringify(body) : undefined,
      cache: 'no-store',
      signal: AbortSignal.timeout(45000),
    });
    const payload = response.status === 204 ? null : await response.json().catch(() => ({}));
    return { ok: response.ok, status: response.status, payload };
  } catch (err) {
    console.error('[auth-server] Backend request failed:', path, BACKEND_URL, err?.message || err);
    return {
      ok: false,
      status: 502,
      payload: { code: 'backend_unavailable', message: 'The CRM API could not be reached.' },
    };
  }
}

export async function getServerSession() {
  const cookieStore = await cookies();
  const token = cookieStore.get(ACCESS_TOKEN_COOKIE)?.value;
  if (!token) {
    return { authenticated: false, expired: false, user: null, organization: null, backendUnavailable: false };
  }

  const result = await callBackendAuth('/api/v1/auth/me', { method: 'GET', token });
  if (result.ok && result.payload) {
    return {
      authenticated: true,
      expired: false,
      user: result.payload,
      organization: result.payload.organization || null,
      backendUnavailable: false,
    };
  }
  if (result.status === 502) {
    return { authenticated: false, expired: false, user: null, organization: null, backendUnavailable: true };
  }
  return { authenticated: false, expired: result.status === 401, user: null, organization: null, backendUnavailable: false };
}
