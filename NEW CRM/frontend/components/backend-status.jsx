import { getBackendStatus } from '../lib/backend';

export default async function BackendStatus() {
  const status = await getBackendStatus();
  return <div className={`service-status ${status.ok ? 'is-online' : 'is-offline'}`} role="status" aria-live="polite"><span className="status-dot" /><span><strong>API {status.ok ? 'available' : 'not connected'}</strong><small>{status.ok ? 'Backend health check passed' : 'Start the backend to connect'}</small></span></div>;
}
