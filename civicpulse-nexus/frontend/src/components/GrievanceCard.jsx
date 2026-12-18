import { ArrowUpRight, Clock3, MapPin, MoreHorizontal } from 'lucide-react'
export default function GrievanceCard({ grievance, onView, onAssign, onClose }) {
  const g = grievance
  if (!g) return <article className="priority-card"><div className="empty-history">No grievance records available.</div></article>
  return (
    <article className="priority-card">
      <div className="priority-heading"><div><div className="eyebrow"><span className="priority-dot" /> PRIORITY GRIEVANCE</div><h3>{g.category} <span>·</span> {g.id}</h3></div><button className="icon-button" aria-label="More grievance actions" onClick={onView}><MoreHorizontal size={19} /></button></div>
      <div className="priority-person"><div className="person-avatar">RK</div><div><strong>{g.citizenName}</strong><span>{g.citizenId} <i /> Ward {g.ward || 12}</span></div><span className={`badge ${g.status === 'Resolved' ? 'badge-green' : 'badge-blue'}`}>{g.status}</span></div>
      <p className="priority-description">“{g.description}”</p>
      <div className="priority-meta"><span><MapPin size={14} />{g.location}</span><span><Clock3 size={14} />Due {new Date(g.slaDeadline).toLocaleDateString('en-IN', { day: '2-digit', month: 'short', year: 'numeric' })}</span></div>
      <div className="priority-details">
        <div><small>ASSIGNED DEPARTMENT</small><strong>{g.assignedDepartment || 'Unassigned'}</strong></div>
        <div><small>ESCALATION</small><strong className="escalation-value">Level {g.escalationLevel || 1} <span>→</span> Level {Math.min((g.escalationLevel || 1) + 1, 3)}</strong></div>
        <div><small>RESOLUTION UPDATE</small><strong>{g.resolutionDetails || 'Awaiting update'}</strong></div>
      </div>
      <div className="priority-footer"><span><span className="eta-dot" /> ETA {g.eta || 'Pending update'}</span><div><button className="text-button" onClick={onView}>View details <ArrowUpRight size={14} /></button><button className="button button-outline button-small" onClick={onAssign}>Assign</button><button className="button button-primary button-small" onClick={onClose}>Close grievance</button></div></div>
    </article>
  )
}
