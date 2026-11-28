'use client';

import Link from 'next/link';
import { useEffect, useState } from 'react';
import { usePathname } from 'next/navigation';
import { crmRequest } from '../../lib/crm-client';

const QUICK_PROMPTS = [
  'Summarize our workspace CRM data',
  'Show recent leads and their scores',
  'List our companies and contact counts',
];

export default function AiAssistantDrawer() {
  const pathname = usePathname();
  const [open, setOpen] = useState(false);
  const [status, setStatus] = useState(null);
  const [input, setInput] = useState('');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const [messages, setMessages] = useState([]);

  useEffect(() => {
    const onOpen = () => setOpen(true);
    window.addEventListener('forza:open-ai', onOpen);
    return () => window.removeEventListener('forza:open-ai', onOpen);
  }, []);

  useEffect(() => {
    if (!open || status) return;
    crmRequest('ai/status')
      .then((data) => setStatus(data))
      .catch(() => {});
  }, [open, status]);

  function resolveContext() {
    const match = pathname.match(/^\/(contacts|companies|leads)\/([0-9a-f-]{36})$/i);
    if (!match) return { contextType: null, contextId: null };
    const map = { contacts: 'contact', companies: 'company', leads: 'lead' };
    return { contextType: map[match[1]] || null, contextId: match[2] };
  }

  async function sendPrompt(promptText) {
    const text = (promptText ?? input).trim();
    if (!text || busy) return;
    setError('');
    setInput('');
    setMessages((prev) => [...prev, { role: 'user', text }]);
    setBusy(true);
    try {
      const { contextType, contextId } = resolveContext();
      const data = await crmRequest('ai/chat', {
        method: 'POST',
        body: JSON.stringify({ message: text, contextType, contextId }),
      });
      setMessages((prev) => [
        ...prev,
        {
          role: 'assistant',
          text: data.reply,
          toolsUsed: data.toolsUsed || [],
          createdRecord: data.createdRecord || null,
          provider: data.provider,
        },
      ]);
    } catch (err) {
      setError(err.message || 'Could not reach FORZA AI.');
    } finally {
      setBusy(false);
    }
  }

  function handleSubmit(event) {
    event.preventDefault();
    sendPrompt();
  }

  return (
    <>
      <button
        type="button"
        className="secondary-button"
        onClick={() => setOpen(true)}
        aria-label="Open FORZA AI assistant"
      >
        ✦ FORZA AI
      </button>

      {open && (
        <div
          className="dialog-backdrop"
          role="dialog"
          aria-modal="true"
          aria-label="FORZA AI Assistant"
          style={{ justifyContent: 'flex-end', padding: 0 }}
        >
          <div
            style={{
              width: 'min(440px, 100vw)',
              height: '100vh',
              background: '#fff',
              borderLeft: '1px solid #dfe4e7',
              display: 'flex',
              flexDirection: 'column',
              boxShadow: '-8px 0 30px rgba(23,39,51,.12)',
            }}
          >
            <div
              style={{
                padding: '16px 20px',
                borderBottom: '1px solid #dfe4e7',
                display: 'flex',
                alignItems: 'center',
                justifyContent: 'space-between',
                gap: '12px',
              }}
            >
              <div>
                <strong style={{ display: 'block', fontSize: '15px' }}>FORZA AI Assistant</strong>
                <small className="muted">
                  {status?.configured
                    ? `Connected: ${status.provider} (${status.model})`
                    : 'CRM Tools Mode (set AI_API_KEY for LLM)'}
                </small>
              </div>
              <button type="button" className="quiet-button" onClick={() => setOpen(false)} aria-label="Close AI assistant">
                ✕
              </button>
            </div>

            <div style={{ flex: 1, overflowY: 'auto', padding: '16px 20px', display: 'grid', gap: '12px', alignContent: 'start' }}>
              {messages.length === 0 && (
                <div style={{ display: 'grid', gap: '8px' }}>
                  <p className="muted" style={{ fontSize: '13px', margin: 0 }}>
                    Ask questions about your workspace contacts, companies, and leads using live CRM data:
                  </p>
                  <div style={{ display: 'flex', flexWrap: 'wrap', gap: '6px' }}>
                    {QUICK_PROMPTS.map((prompt) => (
                      <button
                        key={prompt}
                        type="button"
                        className="secondary-button"
                        style={{ fontSize: '12px', padding: '6px 10px' }}
                        onClick={() => sendPrompt(prompt)}
                      >
                        {prompt}
                      </button>
                    ))}
                  </div>
                </div>
              )}

              {messages.map((msg, idx) => (
                <div
                  key={idx}
                  style={{
                    padding: '10px 12px',
                    borderRadius: '8px',
                    background: msg.role === 'user' ? '#eef6f3' : '#f8faf9',
                    border: '1px solid #e4eaed',
                    fontSize: '13px',
                    whiteSpace: 'pre-wrap',
                  }}
                >
                  <strong style={{ display: 'block', fontSize: '11px', marginBottom: '4px', color: '#4a5863' }}>
                    {msg.role === 'user' ? 'You' : 'FORZA AI'}
                  </strong>
                  <div>{msg.text}</div>
                  {msg.createdRecord && (
                    <div style={{ marginTop: '6px' }}>
                      <Link className="text-link" href={msg.createdRecord.href} onClick={() => setOpen(false)}>
                        Open {msg.createdRecord.type}: {msg.createdRecord.label} →
                      </Link>
                    </div>
                  )}
                  {msg.toolsUsed?.length > 0 && (
                    <div className="muted" style={{ marginTop: '6px', fontSize: '11px' }}>
                      Tools: {msg.toolsUsed.join(', ')}
                    </div>
                  )}
                </div>
              ))}

              {busy && (
                <div className="loading-state" role="status" style={{ padding: '8px 0' }}>
                  <span className="spinner" />Querying CRM data…
                </div>
              )}
              {error && <p className="inline-error" role="alert">{error}</p>}
            </div>

            <form
              onSubmit={handleSubmit}
              style={{
                padding: '12px 16px',
                borderTop: '1px solid #dfe4e7',
                display: 'flex',
                gap: '8px',
              }}
            >
              <input
                type="text"
                value={input}
                onChange={(e) => setInput(e.target.value)}
                placeholder="Ask FORZA AI about contacts, companies, leads…"
                maxLength={2000}
                style={{
                  flex: 1,
                  minHeight: '38px',
                  padding: '8px 10px',
                  border: '1px solid #dfe4e7',
                  borderRadius: '7px',
                  fontSize: '13px',
                }}
              />
              <button type="submit" className="primary-button" disabled={busy || !input.trim()}>
                Send
              </button>
            </form>
          </div>
        </div>
      )}
    </>
  );
}
