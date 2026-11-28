'use client';

import Link from 'next/link';
import { useCallback, useEffect, useMemo, useState } from 'react';
import { crmRequest, formatDate } from '../../lib/crm-client';

const FOLDERS = [
  ['INBOX', 'Inbox'], ['STARRED', 'Starred'], ['SENT', 'Sent'], ['DRAFT', 'Drafts'],
  ['ARCHIVE', 'Archive'], ['SPAM', 'Spam'], ['TRASH', 'Trash'],
];

function initials(name, email) {
  const value = (name || email || '?').trim();
  return value.split(/\s+/).slice(0, 2).map((part) => part[0]).join('').toUpperCase();
}

function extractAddress(value) {
  return value?.match(/<([^>]+)>/)?.[1] || value || '';
}

function AttachmentPicker({ compose, setCompose, onError }) {
  async function addFiles(event) {
    const files = Array.from(event.target.files || []);
    if (files.length + (compose.attachments?.length || 0) > 10) { onError('Attach up to 10 files per email.'); return; }
    try {
      const attachments = await Promise.all(files.map((file) => new Promise((resolve, reject) => {
        const reader = new FileReader();
        reader.onload = () => resolve({ fileName: file.name, contentType: file.type || 'application/octet-stream', contentBase64: String(reader.result).split(',')[1] });
        reader.onerror = reject;
        reader.readAsDataURL(file);
      })));
      const currentSize = (compose.attachments || []).reduce((sum, file) => sum + Math.floor(file.contentBase64.length * 0.75), 0);
      const addedSize = attachments.reduce((sum, file) => sum + Math.floor(file.contentBase64.length * 0.75), 0);
      if (currentSize + addedSize > 15 * 1024 * 1024) { onError('Attachments must total 15 MB or less.'); return; }
      setCompose((current) => ({ ...current, attachments: [...(current.attachments || []), ...attachments] }));
      onError('');
    } catch { onError('Unable to read the selected attachment.'); }
    event.target.value = '';
  }
  return <div className="mail-attachment-picker"><label>Attach files<input type="file" multiple onChange={addFiles} /></label>{compose.attachments?.map((file, index) => <div className="mail-attachment-chip" key={`${file.fileName}-${index}`}>{file.fileName}<button type="button" onClick={() => setCompose((current) => ({ ...current, attachments: current.attachments.filter((_, i) => i !== index) }))}>Remove</button></div>)}</div>;
}

export default function MailWorkspace({ initialNotice = '' }) {
  const [accounts, setAccounts] = useState([]);
  const [accountId, setAccountId] = useState('');
  const [folder, setFolder] = useState('INBOX');
  const [messages, setMessages] = useState([]);
  const [selectedId, setSelectedId] = useState('');
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [total, setTotal] = useState(0);
  const [queryText, setQueryText] = useState('');
  const [query, setQuery] = useState('');
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState(initialNotice);
  const [compose, setCompose] = useState(null);
  const [aiBusy, setAiBusy] = useState(false);
  const [aiResult, setAiResult] = useState('');
  const [aiError, setAiError] = useState('');
  const [crmRecords, setCrmRecords] = useState({ contacts: [], companies: [], leads: [], deals: [] });

  const selected = useMemo(() => messages.find((message) => message.id === selectedId) || null, [messages, selectedId]);
  const loadAccounts = useCallback(async () => {
    const result = await crmRequest('mail/accounts');
    setAccounts(result);
    setAccountId((current) => result.some((account) => account.id === current) ? current : result[0]?.id || '');
    return result;
  }, []);

  const loadMailbox = useCallback(async (forceSync = true) => {
    setLoading(true); setError('');
    try {
      const owned = accounts.length ? accounts : await loadAccounts();
      if (!owned.length) { setMessages([]); setTotal(0); setTotalPages(0); setSelectedId(''); return; }
      const activeAccountId = owned.some((account) => account.id === accountId) ? accountId : owned[0].id;
      if (forceSync) {
        setBusy(true);
        await crmRequest('mail/sync', { method: 'POST', body: JSON.stringify({ accountId: activeAccountId, folder, query: query || null }) });
      }
      const params = new URLSearchParams({ folder, page: String(page), size: '30', sort: 'receivedAt', direction: 'desc', accountId: activeAccountId });
      if (query) params.set('q', query);
      const result = await crmRequest(`mail/messages?${params}`);
      setMessages(result.content || []); setTotal(result.totalElements || 0); setTotalPages(result.totalPages || 0);
      setSelectedId((current) => result.content?.some((message) => message.id === current) ? current : '');
    } catch (requestError) { setError(requestError.message); setMessages([]); }
    finally { setLoading(false); setBusy(false); }
  }, [accounts, accountId, folder, page, query, loadAccounts]);

  useEffect(() => {
    let active = true;
    crmRequest('mail/accounts').then((result) => {
      if (!active) return;
      setAccounts(result);
      setAccountId(result[0]?.id || '');
      if (!result.length) setLoading(false);
    }).catch((requestError) => { if (active) { setError(requestError.message); setLoading(false); } });
    return () => { active = false; };
  }, []);
  useEffect(() => {
    if (!accounts.length) return undefined;
    let active = true;
    Promise.all(['contacts', 'companies', 'leads', 'deals'].map((kind) => crmRequest(`${kind}?page=0&size=100`).then((result) => [kind, result.content || []])))
      .then((entries) => { if (active) setCrmRecords(Object.fromEntries(entries)); })
      .catch(() => { if (active) setCrmRecords({ contacts: [], companies: [], leads: [], deals: [] }); });
    return () => { active = false; };
  }, [accounts.length]);
  useEffect(() => {
    if (!accounts.length) return undefined;
    let active = true;
    Promise.resolve().then(() => { if (active) return loadMailbox(true); return undefined; });
    return () => { active = false; };
  }, [accounts.length, accountId, folder, page, query, loadMailbox]);

  async function connect(provider) {
    setError(''); setBusy(true);
    try {
      const result = await crmRequest(`mail/connections/${provider}/authorize`, { method: 'POST', body: '{}' });
      window.location.assign(result.authorizationUrl);
    } catch (requestError) { setError(requestError.message); setBusy(false); }
  }

  async function disconnect(account) {
    if (!window.confirm(`Disconnect ${account.emailAddress} and remove its cached messages from FORZA?`)) return;
    try { await crmRequest(`mail/accounts/${account.id}`, { method: 'DELETE' }); setNotice('Email account disconnected.'); await loadAccounts(); setMessages([]); setSelectedId(''); }
    catch (requestError) { setError(requestError.message); }
  }

  async function updateMessage(message, patch, successText) {
    setBusy(true); setError('');
    try {
      const updated = await crmRequest(`mail/messages/${message.id}`, { method: 'PATCH', body: JSON.stringify(patch) });
      setMessages((current) => current.map((item) => item.id === updated.id ? updated : item));
      setNotice(successText);
      if (patch.folder && patch.folder !== folder) setSelectedId('');
    } catch (requestError) { setError(requestError.message); }
    finally { setBusy(false); }
  }

  function submitSearch(event) { event.preventDefault(); setPage(0); setQuery(queryText.trim()); }
  function startReply(kind) {
    if (!selected) return;
    const subject = selected.subject.toLowerCase().startsWith('re:') ? selected.subject : `Re: ${selected.subject}`;
    const target = kind === 'forward' ? '' : extractAddress(selected.senderEmail);
    const allRecipients = kind === 'replyAll' ? [...(selected.to || []), ...(selected.cc || [])].map((recipient) => recipient.email).filter((email) => email && email.toLowerCase() !== selected.accountEmail.toLowerCase() && email.toLowerCase() !== target.toLowerCase()) : [];
    setCompose({ to: target, cc: allRecipients.join(', '), bcc: '', subject: kind === 'forward' ? `Fwd: ${selected.subject}` : subject, body: kind === 'forward' ? `\n\n---------- Forwarded message ----------\nFrom: ${selected.senderEmail}\nSubject: ${selected.subject}\n\n${selected.bodyText}` : `\n\nOn ${formatDate(selected.receivedAt)}, ${selected.senderEmail} wrote:\n${selected.bodyText}`, inReplyToMessageId: kind === 'forward' ? null : selected.id, attachments: [] });
  }

  async function send(event) {
    event.preventDefault(); setBusy(true); setError('');
    const parse = (raw) => raw.split(/[;,]/).map((part) => part.trim()).filter(Boolean).map((email) => ({ email: extractAddress(email) }));
    try {
      await crmRequest('mail/send', { method: 'POST', body: JSON.stringify({ accountId, to: parse(compose.to), cc: parse(compose.cc), bcc: parse(compose.bcc), subject: compose.subject, body: compose.body, attachments: compose.attachments || [], inReplyToMessageId: compose.inReplyToMessageId || null }) });
      setCompose(null); setNotice('Provider accepted the message for delivery.');
      await loadMailbox(true);
    } catch (requestError) { setError(requestError.message); }
    finally { setBusy(false); }
  }

  async function askMailAi(action) {
    if (!selected || aiBusy) return;
    setAiBusy(true); setAiError(''); setAiResult('');
    try {
      const result = await crmRequest('mail/ai', { method: 'POST', body: JSON.stringify({ messageId: selected.id, action }) });
      if (action === 'DRAFT_REPLY') {
        const recipient = extractAddress(selected.senderEmail);
        setCompose({ to: recipient, cc: '', bcc: '', subject: selected.subject?.toLowerCase().startsWith('re:') ? selected.subject : `Re: ${selected.subject || ''}`, body: result.content, inReplyToMessageId: selected.id, attachments: [] });
        setNotice('AI draft ready. Review it before sending.');
      } else setAiResult(result.content);
    } catch (requestError) { setAiError(requestError.message); }
    finally { setAiBusy(false); }
  }

  return <section className="mail-workspace" aria-labelledby="mail-heading">
    <header className="mail-heading">
      <div><p className="eyebrow">COMMUNICATIONS</p><h1 id="mail-heading">Mail</h1><p className="muted">Your connected mailbox, linked to the CRM.</p></div>
      <div className="mail-heading-actions">
        {accounts.length > 0 && <label className="mail-account-select"><span className="sr-only">Connected account</span><select value={accountId} onChange={(event) => { setAccountId(event.target.value); setPage(0); }} aria-label="Connected email account">{accounts.map((account) => <option key={account.id} value={account.id}>{account.emailAddress}{account.status !== 'CONNECTED' ? ' · reconnect required' : ''}</option>)}</select></label>}
        <button type="button" className="primary-button" disabled={!accounts.some((account) => account.id === accountId)} onClick={() => setCompose({ to: '', cc: '', bcc: '', subject: '', body: '', inReplyToMessageId: null, attachments: [] })}>Compose</button>
      </div>
    </header>
    {notice && <div className="success-banner" role="status">{notice}<button type="button" className="mail-dismiss" onClick={() => setNotice('')} aria-label="Dismiss notification">×</button></div>}
    {error && <div className="error-banner" role="alert">{error}</div>}
    <div className="mail-layout">
      <aside className="mail-sidebar" aria-label="Mail folders">
        <button type="button" className="mail-compose-button" disabled={!accounts.length} onClick={() => setCompose({ to: '', cc: '', bcc: '', subject: '', body: '', inReplyToMessageId: null, attachments: [] })}>＋ Compose</button>
        <nav>{FOLDERS.map(([value, label]) => <button type="button" key={value} className={`mail-folder ${folder === value ? 'active' : ''}`} aria-current={folder === value ? 'page' : undefined} onClick={() => { setFolder(value); setPage(0); setSelectedId(''); }}><span>{label}</span>{folder === value && <span className="mail-folder-count">{total}</span>}</button>)}</nav>
        <div className="mail-connected"><div className="mail-connected-label">Connected accounts</div>
          {accounts.map((account) => <div className="mail-connected-account" key={account.id}><span className={`provider-dot ${account.provider.toLowerCase()}`} /> <span title={account.emailAddress}>{account.emailAddress}</span><button type="button" aria-label={`Disconnect ${account.emailAddress}`} onClick={() => disconnect(account)}>×</button></div>)}
          <button className="mail-connect-link" type="button" disabled={busy} onClick={() => connect('GOOGLE')}>Connect Google</button>
          <button className="mail-connect-link" type="button" disabled={busy} onClick={() => connect('MICROSOFT')}>Connect Microsoft</button>
        </div>
      </aside>
      <section className="mail-list-panel" aria-label={`${FOLDERS.find(([value]) => value === folder)?.[1]} email list`}>
        <form className="mail-search" onSubmit={submitSearch}><label className="sr-only" htmlFor="mail-search-input">Search mail</label><input id="mail-search-input" type="search" placeholder="Search this mailbox" value={queryText} onChange={(event) => setQueryText(event.target.value)} /><button className="secondary-button" type="submit">Search</button><button className="quiet-button" type="button" disabled={busy || !accounts.length} onClick={() => loadMailbox(true)} aria-label="Sync mailbox">↻</button></form>
        {loading ? <div className="mail-state" role="status"><span className="spinner" /> Syncing mailbox…</div>
          : !accounts.length ? <div className="mail-state"><strong>Connect an email account</strong><p>FORZA Mail reads and sends through your Google Workspace or Microsoft 365 account.</p></div>
            : !messages.length ? <div className="mail-state"><strong>{query ? 'No matching messages' : `No messages in ${FOLDERS.find(([value]) => value === folder)?.[1]}`}</strong><p>Sync the mailbox or try another folder.</p></div>
              : <><div className="mail-message-list">{messages.map((message) => <button className={`mail-message-row ${!message.read ? 'unread' : ''} ${selectedId === message.id ? 'selected' : ''}`} key={message.id} type="button" onClick={() => { setSelectedId(message.id); if (!message.read) updateMessage(message, { read: true }, 'Marked as read.'); }}>
                <span className="mail-row-avatar">{initials(message.senderName, message.senderEmail)}</span><span className="mail-row-content"><span className="mail-row-top"><strong>{message.senderName || message.senderEmail}</strong><time>{new Date(message.receivedAt).toLocaleDateString()}</time></span><span className="mail-row-subject">{message.subject || '(no subject)'}</span><span className="mail-row-preview">{message.bodyText?.slice(0, 115) || 'No preview available'}</span></span><span className="mail-row-star" aria-label={message.starred ? 'Starred' : 'Not starred'}>{message.starred ? '★' : ''}</span>
              </button>)}</div><div className="mail-pagination"><span>{total} message{total === 1 ? '' : 's'}</span><div><button className="secondary-button" type="button" disabled={page <= 0} onClick={() => setPage((value) => value - 1)}>Previous</button><span>Page {page + 1} of {Math.max(1, totalPages)}</span><button className="secondary-button" type="button" disabled={page + 1 >= totalPages} onClick={() => setPage((value) => value + 1)}>Next</button></div></div></>}
      </section>
      <section className="mail-reading-panel" aria-label="Email contents">
        {selected ? <>
          <div className="mail-reading-actions">
            <button className="quiet-button" type="button" disabled={busy} onClick={() => updateMessage(selected, { folder: folder === 'SPAM' ? 'INBOX' : 'ARCHIVE' }, folder === 'SPAM' ? 'Moved to Inbox.' : 'Archived.')}>{folder === 'SPAM' ? 'Not spam' : 'Archive'}</button>
            <button className="quiet-button" type="button" disabled={busy} onClick={() => updateMessage(selected, { folder: 'SPAM' }, 'Moved to Spam.')}>Report spam</button>
            <button className="quiet-button danger-text" type="button" disabled={busy} onClick={() => updateMessage(selected, { folder: 'TRASH' }, 'Moved to Trash.')}>Delete</button>
            <button className="quiet-button" type="button" disabled={busy} onClick={() => updateMessage(selected, { starred: !selected.starred }, selected.starred ? 'Removed star.' : 'Starred.')}>{selected.starred ? '★ Starred' : '☆ Star'}</button>
          </div>
          <article className="mail-message-detail"><h2>{selected.subject || '(no subject)'}</h2><div className="mail-message-meta"><span className="mail-row-avatar">{initials(selected.senderName, selected.senderEmail)}</span><div><strong>{selected.senderName || selected.senderEmail}</strong><span>{selected.senderEmail} · {formatDate(selected.receivedAt)}</span><span>To: {selected.to?.map((item) => item.email).join(', ') || selected.accountEmail}</span></div></div><pre className="mail-body-text">{selected.bodyText || 'This message has no plain-text body.'}</pre>
            {selected.hasAttachments && <p className="mail-attachment-note">This message includes attachments. Open it in your provider to download them.</p>}
            {(selected.contactId || selected.companyId || selected.leadId || selected.dealId) && <div className="mail-crm-links">CRM relationship: {selected.contactId && <Link href={`/contacts/${selected.contactId}`}>Open contact</Link>}{selected.companyId && <Link href={`/companies/${selected.companyId}`}>Open company</Link>}{selected.leadId && <Link href={`/leads/${selected.leadId}`}>Open lead</Link>}{selected.dealId && <Link href={`/deals/${selected.dealId}`}>Open deal</Link>}</div>}
            <div className="mail-crm-associations" aria-label="Link email to a CRM record"><strong>Link to CRM</strong>
              {[
                ['contactId', 'contacts', 'Contact', (record) => record.fullName || `${record.firstName || ''} ${record.lastName || ''}`.trim()],
                ['companyId', 'companies', 'Company', (record) => record.name],
                ['leadId', 'leads', 'Lead', (record) => record.fullName || `${record.firstName || ''} ${record.lastName || ''}`.trim()],
                ['dealId', 'deals', 'Deal', (record) => record.title],
              ].map(([field, collection, label, display]) => <label key={field}><span>{label}</span><select aria-label={`Link email to ${label.toLowerCase()}`} value={selected[field] || ''} disabled={busy || crmRecords[collection].length === 0} onChange={(event) => { if (event.target.value) updateMessage(selected, { [field]: event.target.value }, `Email linked to ${label.toLowerCase()}.`); }}><option value="">{crmRecords[collection].length ? `Choose ${label.toLowerCase()}…` : `No ${label.toLowerCase()} records available`}</option>{crmRecords[collection].map((record) => <option key={record.id} value={record.id}>{display(record)}{record.email ? ` · ${record.email}` : ''}</option>)}</select></label>)}
            </div>
          </article>{aiError && <div className="error-banner" role="alert">{aiError}</div>}{aiResult && <section className="mail-ai-result" aria-live="polite"><strong>FORZA AI</strong><p>{aiResult}</p><button className="quiet-button" type="button" onClick={() => setAiResult('')}>Dismiss</button></section>}<div className="mail-reply-actions"><button className="secondary-button" type="button" onClick={() => startReply('reply')}>Reply</button><button className="secondary-button" type="button" onClick={() => startReply('replyAll')}>Reply all</button><button className="secondary-button" type="button" onClick={() => startReply('forward')}>Forward</button><button className="quiet-button" type="button" disabled={aiBusy} onClick={() => askMailAi('SUMMARY')}>{aiBusy ? 'Thinking…' : 'AI summary'}</button><button className="quiet-button" type="button" disabled={aiBusy} onClick={() => askMailAi('SALES_INSIGHT')}>Sales insights</button><button className="quiet-button" type="button" disabled={aiBusy} onClick={() => askMailAi('NEXT_ACTION')}>Suggest next action</button><button className="quiet-button" type="button" disabled={aiBusy} onClick={() => askMailAi('DRAFT_REPLY')}>Draft reply with AI</button><button className="quiet-button" type="button" onClick={() => updateMessage(selected, { read: !selected.read }, selected.read ? 'Marked unread.' : 'Marked as read.')}>{selected.read ? 'Mark unread' : 'Mark read'}</button></div><p className="mail-ai-disclosure">AI uses this email and its linked contact context with the backend-configured AI provider. Review generated text before sending.</p>
        </> : <div className="mail-state mail-reading-empty"><span className="mail-empty-icon">✉</span><strong>Select a message to read</strong><p>Your email content stays in your connected provider and is cached in your private workspace for search and CRM context.</p></div>}
      </section>
    </div>
    {compose && <div className="dialog-backdrop" role="presentation" onMouseDown={(event) => { if (event.target === event.currentTarget && !busy) setCompose(null); }}><section className="mail-compose-window" role="dialog" aria-modal="true" aria-labelledby="compose-title"><header><h2 id="compose-title">New message</h2><button type="button" className="icon-close" onClick={() => setCompose(null)} aria-label="Close compose">×</button></header><form onSubmit={send}><label>To<input autoFocus required type="text" placeholder="name@example.com" value={compose.to} onChange={(event) => setCompose({ ...compose, to: event.target.value })} /></label><label>CC<input type="text" value={compose.cc} onChange={(event) => setCompose({ ...compose, cc: event.target.value })} /></label><label>BCC<input type="text" value={compose.bcc} onChange={(event) => setCompose({ ...compose, bcc: event.target.value })} /></label><label>Subject<input maxLength={998} value={compose.subject} onChange={(event) => setCompose({ ...compose, subject: event.target.value })} /></label><label className="mail-compose-body">Message<textarea required value={compose.body} onChange={(event) => setCompose({ ...compose, body: event.target.value })} /></label><div className="mail-compose-footer"><span>Sending from {accounts.find((account) => account.id === accountId)?.emailAddress}</span><button className="primary-button" type="submit" disabled={busy}>{busy ? 'Sending…' : 'Send'}</button></div></form><AttachmentPicker compose={compose} setCompose={setCompose} onError={setError} /></section></div>}
  </section>;
}
