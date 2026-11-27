'use client';

import { useEffect, useRef } from 'react';

export default function RecordDialog({ title, onClose, children, wide = false }) {
  const dialogRef = useRef(null);
  useEffect(() => {
    dialogRef.current?.querySelector('input, select, textarea, button')?.focus();
    function onEscape(event) { if (event.key === 'Escape') onClose(); }
    window.addEventListener('keydown', onEscape);
    return () => window.removeEventListener('keydown', onEscape);
  }, [onClose]);
  return <div className="dialog-backdrop" onMouseDown={(event) => { if (event.target === event.currentTarget) onClose(); }}>
    <section ref={dialogRef} className={`record-dialog ${wide ? 'dialog-wide' : ''}`} role="dialog" aria-modal="true" aria-labelledby="dialog-title">
      <header className="dialog-header"><h2 id="dialog-title">{title}</h2><button className="icon-close" type="button" aria-label="Close dialog" onClick={onClose}>×</button></header>
      {children}
    </section>
  </div>;
}
