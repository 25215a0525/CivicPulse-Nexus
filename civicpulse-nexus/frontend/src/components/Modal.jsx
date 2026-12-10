import { X } from 'lucide-react'

export default function Modal({ title, subtitle, onClose, children, onSubmit, submitLabel = 'Save changes', wide = false }) {
  return <div className="modal-backdrop" role="presentation" onMouseDown={(event) => { if (event.target === event.currentTarget) onClose() }}>
    <section className={`modal ${wide ? 'modal-wide' : ''}`} role="dialog" aria-modal="true" aria-label={title}>
      <div className="modal-header"><div><h2>{title}</h2>{subtitle && <p>{subtitle}</p>}</div><button className="icon-button" onClick={onClose} aria-label="Close dialog"><X size={19} /></button></div>
      {onSubmit ? <form onSubmit={onSubmit}><div className="modal-body">{children}</div><div className="modal-footer"><button type="button" className="button button-quiet" onClick={onClose}>Cancel</button><button className="button button-primary">{submitLabel}</button></div></form> : <div className="modal-body">{children}</div>}
    </section>
  </div>
}
