const backendUrl = (process.env.BACKEND_API_URL || 'http://localhost:8080').trim().replace(/\/+$/, '');

export async function getBackendStatus() {
  try {
    const response = await fetch(`${backendUrl}/actuator/health`, { cache: 'no-store', signal: AbortSignal.timeout(15000) });
    if (!response.ok) return { ok: false };
    const body = await response.json();
    return { ok: body.status === 'UP' };
  } catch {
    return { ok: false };
  }
}
