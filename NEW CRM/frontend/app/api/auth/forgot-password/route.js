import { callBackendAuth } from '../../../../lib/auth-server';

export async function POST(request) {
  const body = await request.json().catch(() => null);
  if (!body) {
    return Response.json({ code: 'invalid_request', message: 'Invalid request body.' }, { status: 400 });
  }
  const result = await callBackendAuth('/api/v1/auth/forgot-password', { method: 'POST', body });
  return Response.json(result.payload, { status: result.status, headers: { 'Cache-Control': 'no-store' } });
}
