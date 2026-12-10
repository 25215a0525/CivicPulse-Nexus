import { useState } from 'react'
import { Activity, Check, Circle, Clock3, MapPin, Search } from 'lucide-react'

const workflow = ['Citizen Registration', 'Grievance Submission', 'Department Assignment', 'Processing', 'Escalation', 'Resolution', 'Closure']
export default function ComplaintTracking({ grievances, onSelect, selectedId, history }) {
  const [search, setSearch] = useState('')
  const filtered = grievances.filter((g) => `${g.id} ${g.citizenName} ${g.category}`.toLowerCase().includes(search.toLowerCase()))
  const active = filtered.find((g) => g.id === selectedId) || filtered[0]
  const progressMap = { Submitted: 1, 'In Progress': 3, Escalated: 4, Resolved: 5, Closed: 6 }
  const progress = active ? progressMap[active.status] ?? 1 : 0
  const timeline = active ? [
    { title: 'Citizen registered', detail: `${active.citizenName} · ${active.citizenId}`, date: active.createdAt || 'On record', done: true },
    { title: 'Grievance submitted', detail: `${active.category} · ${active.location}`, date: active.createdAt || 'On record', done: true },
    { title: 'Department assignment', detail: active.assignedDepartment || 'Awaiting assignment', date: active.assignedAt || 'Pending', done: Boolean(active.assignedDepartment) },
    { title: active.status === 'Escalated' ? 'Escalated for review' : 'Processing', detail: active.status === 'Escalated' ? `Level ${active.escalationLevel} review` : active.status, date: active.updatedAt || 'In progress', done: ['In Progress', 'Escalated', 'Resolved', 'Closed'].includes(active.status) },
    { title: 'Resolution', detail: active.resolutionDetails || 'Resolution update pending', date: active.resolvedAt || 'Pending', done: ['Resolved', 'Closed'].includes(active.status) },
    { title: 'Case closed', detail: 'Citizen notified', date: active.closedAt || 'Pending', done: active.status === 'Closed' },
  ] : []
  return <div className="page-enter">
    <div className="page-title-row"><div><div className="eyebrow">END-TO-END VISIBILITY</div><h1>Complaint tracking</h1><p>Follow every case from first contact through final resolution.</p></div><div className="tracking-live"><i /> Workflow active</div></div>
    <div className="tracking-layout"><section className="panel case-selector"><div className="panel-heading"><div><h2>Cases</h2><p>{grievances.length} tracked complaints</p></div></div><label className="table-search tracking-search"><Search size={15} /><input placeholder="Find a case..." value={search} onChange={(e) => setSearch(e.target.value)} /></label><div className="case-list">{filtered.map((g) => <button key={g.id} className={`case-option ${active?.id === g.id ? 'chosen' : ''}`} onClick={() => onSelect(g.id)}><span className={`case-status-mark ${g.status === 'Resolved' || g.status === 'Closed' ? 'mark-green' : g.status === 'Escalated' ? 'mark-red' : 'mark-blue'}`} /><span><strong>{g.category}</strong><small>{g.id} · {g.citizenName}</small></span><i className={`badge ${g.status === 'Resolved' || g.status === 'Closed' ? 'badge-green' : 'badge-blue'}`}>{g.status}</i></button>)}</div></section>
    {active ? <section className="panel tracking-main"><div className="tracking-case-head"><div><div className="eyebrow">CASE OVERVIEW</div><h2>{active.id} {active.sample && <i className="demo-tag">DEMO</i>}</h2><p>{active.category} · {active.citizenName} · Ward {active.ward || '—'}</p></div><span className={`badge ${active.status === 'Resolved' || active.status === 'Closed' ? 'badge-green' : 'badge-blue'}`}>{active.status}</span></div>
      <div className="tracking-facts"><div><small>ASSIGNED DEPARTMENT</small><strong>{active.assignedDepartment || 'Unassigned'}</strong></div><div><small>ESCALATION LEVEL</small><strong>Level {active.escalationLevel || 1}</strong></div><div><small>SLA DEADLINE</small><strong><Clock3 size={14} />{active.slaDeadline ? new Date(active.slaDeadline).toLocaleDateString() : 'Not set'}</strong></div><div><small>LOCATION</small><strong><MapPin size={14} />{active.location}</strong></div></div>
      <div className="workflow-strip">{workflow.map((step, index) => <div key={step} className={`workflow-step ${index < progress ? 'step-done' : index === progress ? 'step-active' : ''}`}><span>{index < progress ? <Check size={12} /> : index + 1}</span><small>{step}</small>{index < workflow.length - 1 && <i />}</div>)}</div>
      <div className="timeline-title"><div><Activity size={16} /><strong>Resolution history</strong></div><span>{history.length || timeline.filter((item) => item.done).length} updates</span></div><div className="timeline">{[...timeline, ...history.map((h) => ({ title: h.title || h.eventType, detail: h.description || h.details, date: h.createdAt, done: true }))].map((item, index) => <div className={`timeline-item ${item.done ? 'timeline-done' : ''}`} key={`${item.title}-${index}`}><div className="timeline-node">{item.done ? <Check size={11} /> : <Circle size={8} />}</div><div><strong>{item.title}</strong><p>{item.detail}</p></div><time>{item.date && item.date !== 'Pending' && item.date !== 'On record' ? new Date(item.date).toLocaleString() : item.date}</time></div>)}</div>
    </section> : <section className="panel empty-tracking">Select a grievance to view its timeline.</section>}</div>
  </div>
}
