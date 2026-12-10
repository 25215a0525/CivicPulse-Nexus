import { ArrowRight, ArrowUpRight, CircleCheck, FilePlus2, Plus, Sparkles } from 'lucide-react'
import { Area, AreaChart, CartesianGrid, ResponsiveContainer, Tooltip, XAxis } from 'recharts'
import StatCard from '../components/StatCard.jsx'
import GrievanceCard from '../components/GrievanceCard.jsx'

const chartData = [
  { day: 'Mon', filed: 28, resolved: 21 }, { day: 'Tue', filed: 38, resolved: 30 },
  { day: 'Wed', filed: 31, resolved: 27 }, { day: 'Thu', filed: 52, resolved: 41 },
  { day: 'Fri', filed: 42, resolved: 36 }, { day: 'Sat', filed: 58, resolved: 47 },
  { day: 'Sun', filed: 46, resolved: 39 },
]

export default function Dashboard({ grievance, grievances, citizens, onNavigate, onView, onAssign, onClose, onAddGrievance, onAddCitizen }) {
  const resolved = grievances.filter((item) => item.status === 'Resolved' || item.status === 'Closed').length
  const rate = grievances.length ? Math.round((resolved / grievances.length) * 100) : 0
  return <div className="page-enter">
    <div className="welcome-row"><div><div className="eyebrow"><Sparkles size={13} /> YOUR CIVIC OPERATIONS, AT A GLANCE</div><h1>Good morning, Admin <span className="wave">✦</span></h1><p>Here’s what’s happening across your municipality today.</p></div><div className="welcome-actions"><button className="button button-outline" onClick={onAddCitizen}><Plus size={16} /> Add citizen</button><button className="button button-primary" onClick={onAddGrievance}><FilePlus2 size={16} /> New grievance</button></div></div>
    <div className="section-label"><span>OVERVIEW</span><span className="live-label"><i /> LIVE SNAPSHOT</span></div>
    <div className="stats-grid">
      <StatCard title="Applications / Month" value="24.7K" subtitle="Processed" kind="applications" trend="+10.4%" onClick={() => onNavigate('Approval Workflow')} />
      <StatCard title="Average Approval Time" value="2.4 days" subtitle="Municipal SLA" kind="approval" trend="-0.3d" onClick={() => onNavigate('Approval Workflow')} />
      <StatCard title="Certificates Issued" value="847K" subtitle="Verified" kind="certificates" trend="+6.7%" onClick={() => onNavigate('Certificate Management')} />
    </div>
    <div className="content-grid dashboard-grid">
      <section className="panel activity-panel">
        <div className="panel-heading"><div><div className="eyebrow">MUNICIPAL PERFORMANCE</div><h2>Grievance activity</h2><p>Filed vs. resolved over the last 7 days</p></div><button className="select-button">This week <span>⌄</span></button></div>
        <div className="chart-legend"><span><i className="legend-filed" /> Filed</span><span><i className="legend-resolved" /> Resolved</span><strong><CircleCheck size={14} /> {rate}% resolution rate</strong></div>
        <div className="activity-chart"><ResponsiveContainer width="100%" height="100%"><AreaChart data={chartData} margin={{ top: 10, right: 4, left: -24, bottom: 0 }}><defs><linearGradient id="filedGradient" x1="0" y1="0" x2="0" y2="1"><stop offset="0%" stopColor="#39cfc1" stopOpacity={0.22} /><stop offset="95%" stopColor="#39cfc1" stopOpacity={0} /></linearGradient><linearGradient id="resolvedGradient" x1="0" y1="0" x2="0" y2="1"><stop offset="0%" stopColor="#6686f4" stopOpacity={0.15} /><stop offset="95%" stopColor="#6686f4" stopOpacity={0} /></linearGradient></defs><CartesianGrid stroke="#203441" vertical={false} /><XAxis dataKey="day" axisLine={false} tickLine={false} tick={{ fill: '#78909e', fontSize: 11 }} dy={9} /><Tooltip contentStyle={{ background: '#132936', border: '1px solid #28404d', borderRadius: 10, color: '#eff6fa' }} /><Area type="monotone" dataKey="filed" stroke="#38d0c0" strokeWidth={2.2} fill="url(#filedGradient)" /><Area type="monotone" dataKey="resolved" stroke="#8495ff" strokeWidth={2.2} fill="url(#resolvedGradient)" /></AreaChart></ResponsiveContainer></div>
        <button className="panel-link" onClick={() => onNavigate('SLA Monitoring')}>View SLA performance <ArrowRight size={14} /></button>
      </section>
      <section className="panel quick-panel"><div className="panel-heading"><div><div className="eyebrow">GET THINGS DONE</div><h2>Quick actions</h2></div></div><div className="quick-actions">
        <button onClick={onAddCitizen}><span className="quick-icon quick-teal"><Plus size={17} /></span><span><strong>Register a citizen</strong><small>Add a new resident record</small></span><ArrowUpRight size={15} /></button>
        <button onClick={onAddGrievance}><span className="quick-icon quick-blue"><FilePlus2 size={17} /></span><span><strong>File a grievance</strong><small>Log a citizen complaint</small></span><ArrowUpRight size={15} /></button>
        <button onClick={() => onNavigate('Complaint Tracking')}><span className="quick-icon quick-violet"><ArrowRight size={17} /></span><span><strong>Track a complaint</strong><small>Follow a case’s progress</small></span><ArrowUpRight size={15} /></button>
      </div><div className="citizen-summary"><span className="summary-icon"><CircleCheck size={16} /></span><div><strong>{citizens.length} citizen record{citizens.length === 1 ? '' : 's'} in workspace</strong><small>Data updates as you register residents</small></div></div></section>
    </div>
    <div className="section-label recent-label"><span>NEEDS ATTENTION</span><button className="panel-link" onClick={() => onNavigate('Grievances')}>All grievances <ArrowRight size={14} /></button></div>
    <GrievanceCard grievance={grievance} onView={onView} onAssign={onAssign} onClose={onClose} />
    <div className="dashboard-footnote">* KPI benchmarks are illustrative demo figures. Operational metrics are calculated from workspace records.</div>
  </div>
}
