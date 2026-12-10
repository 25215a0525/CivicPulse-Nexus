import { useMemo } from 'react'
import { AlertTriangle, BadgeCheck, Clock3, ShieldCheck } from 'lucide-react'
import { Bar, BarChart, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts'

export default function SLAMonitoring({ grievances }) {
  const stats = useMemo(() => {
    const closed = grievances.filter((g) => ['Resolved', 'Closed'].includes(g.status))
    const pending = grievances.filter((g) => !['Resolved', 'Closed'].includes(g.status))
    const overdue = pending.filter((g) => g.slaDeadline && new Date(g.slaDeadline) < new Date())
    const onTime = closed.filter((g) => !g.resolvedAt || !g.slaDeadline || new Date(g.resolvedAt) <= new Date(g.slaDeadline))
    const durationValues = closed.filter((g) => g.createdAt && g.resolvedAt).map((g) => (new Date(g.resolvedAt) - new Date(g.createdAt)) / 86400000)
    const average = durationValues.length ? durationValues.reduce((a, b) => a + b, 0) / durationValues.length : 0
    return { closed, pending, overdue, compliance: closed.length ? Math.round((onTime.length / closed.length) * 100) : 0, average }
  }, [grievances])
  const performance = useMemo(() => {
    const groups = new Map()
    grievances.forEach((g) => {
      const name = g.assignedDepartment || 'Unassigned'
      const group = groups.get(name) || { department: name, resolved: 0, pending: 0, overdue: 0 }
      if (['Resolved', 'Closed'].includes(g.status)) group.resolved += 1
      else { group.pending += 1; if (g.slaDeadline && new Date(g.slaDeadline) < new Date()) group.overdue += 1 }
      groups.set(name, group)
    })
    return [...groups.values()]
  }, [grievances])
  return <div className="page-enter">
    <div className="page-title-row"><div><div className="eyebrow">SERVICE COMMITMENT</div><h1>SLA monitoring</h1><p>Keep an eye on delivery timelines and service quality.</p></div><span className="tracking-live"><i /> Calculated from live records</span></div>
    <div className="sla-stats"><div className="panel sla-stat"><span className="sla-icon sla-total"><Clock3 size={18} /></span><small>TOTAL GRIEVANCES</small><strong>{grievances.length}</strong><span>Across all categories</span></div><div className="panel sla-stat"><span className="sla-icon sla-resolved"><BadgeCheck size={18} /></span><small>RESOLVED</small><strong>{stats.closed.length}</strong><span>Resolved or closed</span></div><div className="panel sla-stat"><span className="sla-icon sla-pending"><Clock3 size={18} /></span><small>PENDING</small><strong>{stats.pending.length}</strong><span>Awaiting resolution</span></div><div className="panel sla-stat"><span className="sla-icon sla-overdue"><AlertTriangle size={18} /></span><small>OVERDUE</small><strong>{stats.overdue.length}</strong><span>Past the SLA deadline</span></div></div>
    <div className="content-grid sla-content"><section className="panel sla-performance"><div className="panel-heading"><div><div className="eyebrow">SERVICE LEVEL</div><h2>Resolution compliance</h2><p>Closed cases completed by their deadline</p></div></div><div className="compliance-ring" style={{ '--percent': `${stats.compliance}%` }}><div><strong>{stats.compliance}%</strong><small>ON TIME</small></div></div><div className="sla-explainer"><span><ShieldCheck size={15} />{stats.closed.length} closed cases</span><strong>{stats.average ? `${stats.average.toFixed(1)} days` : '—'} <small>avg. resolution time</small></strong></div><div className="progress-block"><div><span>Pending cases</span><strong>{stats.pending.length}</strong></div><div className="progress-track"><i style={{ width: `${grievances.length ? stats.pending.length / grievances.length * 100 : 0}%` }} /></div><small>of all grievance records</small></div></section>
      <section className="panel department-performance"><div className="panel-heading"><div><div className="eyebrow">TEAM BREAKDOWN</div><h2>Department performance</h2><p>Case volumes by assigned team</p></div></div>{performance.length ? <div className="dept-chart"><ResponsiveContainer width="100%" height="100%"><BarChart data={performance} margin={{ top: 10, right: 0, left: -18, bottom: 4 }} barGap={5}><CartesianGrid stroke="#203441" vertical={false} /><XAxis dataKey="department" axisLine={false} tickLine={false} tick={{ fill: '#8197a5', fontSize: 10 }} /><YAxis axisLine={false} tickLine={false} tick={{ fill: '#8197a5', fontSize: 10 }} allowDecimals={false} /><Tooltip contentStyle={{ background: '#132936', border: '1px solid #28404d', borderRadius: 10, color: '#eff6fa' }} /><Bar dataKey="resolved" name="Resolved" fill="#35c9ab" radius={[4, 4, 0, 0]} /><Bar dataKey="pending" name="Pending" fill="#7385ed" radius={[4, 4, 0, 0]} /><Bar dataKey="overdue" name="Overdue" fill="#f17477" radius={[4, 4, 0, 0]} /></BarChart></ResponsiveContainer></div> : <div className="chart-empty">Department performance appears as cases are assigned.</div>}<div className="chart-legend dept-legend"><span><i className="legend-resolved" /> Resolved</span><span><i className="legend-filed" /> Pending</span><span><i className="legend-overdue" /> Overdue</span></div></section></div>
    <section className="panel table-panel deadline-panel"><div className="table-toolbar"><div><h2>Deadline monitoring</h2><p>Open cases ordered by SLA deadline</p></div></div><div className="table-scroll"><table><thead><tr><th>CASE</th><th>DEPARTMENT</th><th>STATUS</th><th>SLA DEADLINE</th><th>REMAINING TIME</th></tr></thead><tbody>{stats.pending.slice().sort((a, b) => new Date(a.slaDeadline || 8640000000000000) - new Date(b.slaDeadline || 8640000000000000)).map((g) => { const remaining = g.slaDeadline ? Math.ceil((new Date(g.slaDeadline) - new Date()) / 86400000) : null; return <tr key={g.id}><td><strong>{g.category}</strong><small className="sub-cell">{g.id} · {g.citizenName}</small></td><td>{g.assignedDepartment || 'Unassigned'}</td><td><span className="badge badge-blue">{g.status}</span></td><td>{g.slaDeadline ? new Date(g.slaDeadline).toLocaleDateString() : 'Not set'}</td><td>{remaining === null ? '—' : remaining < 0 ? <span className="condition-overdue"><AlertTriangle size={13} /> {Math.abs(remaining)} days overdue</span> : <span className="condition-ok"><Clock3 size={13} /> {remaining} days left</span>}</td></tr>})}{!stats.pending.length && <tr><td colSpan="5" className="empty-table"><BadgeCheck size={22} /><strong>No open cases</strong><span>All grievance records are resolved or closed.</span></td></tr>}</tbody></table></div></section>
  </div>
}
