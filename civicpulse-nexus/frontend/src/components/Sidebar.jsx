import {
  Activity, ChevronLeft, ChevronRight, CircleHelp, ClipboardList, LayoutDashboard,
  UsersRound, Waves, Workflow, X, Building2, BadgeCheck, ScrollText, ClipboardCheck, FolderCheck, HandCoins,
} from 'lucide-react'

const links = [
  ['Dashboard', LayoutDashboard],
  ['Citizens', UsersRound],
  ['Services', Waves],
  ['Grievances', ClipboardList],
  ['Complaint Tracking', Activity],
  ['Escalation Workflow', Workflow],
  ['SLA Monitoring', CircleHelp],
  ['Welfare & Budget', HandCoins],
  ['Permits', Building2],
  ['Certificate Management', BadgeCheck],
  ['License Tracking', ScrollText],
  ['Approval Workflow', ClipboardCheck],
  ['Document Verification', FolderCheck],
]

export default function Sidebar({ active, onNavigate, collapsed, onCollapse, open, onClose }) {
  return (
    <>
      {open && <button className="sidebar-backdrop" aria-label="Close menu" onClick={onClose} />}
      <aside className={`sidebar ${collapsed ? 'is-collapsed' : ''} ${open ? 'is-open' : ''}`}>
        <div className="brand">
          <div className="brand-mark"><span /><span /><span /></div>
          {!collapsed && <div><strong>CivicPulse</strong><small>NEXUS · SMART GOVERNANCE</small></div>}
          <button className="icon-button mobile-close" onClick={onClose} aria-label="Close navigation"><X size={18} /></button>
        </div>
        <div className="workspace-label">{!collapsed && 'WORKSPACE'}</div>
        <nav className="nav-list" aria-label="Main navigation">
          {links.map(([label, Icon]) => (
            <button key={label} onClick={() => { onNavigate(label); onClose() }} className={`nav-item ${active === label ? 'active' : ''}`} title={collapsed ? label : undefined}>
              <Icon size={18} strokeWidth={1.8} /><span>{label}</span>
              {active === label && <i />}
            </button>
          ))}
        </nav>
        {!collapsed && <div className="sidebar-bottom">
          <div className="help-card"><div className="help-icon"><CircleHelp size={17} /></div><strong>Need a hand?</strong><p>Visit the admin help center for guidance.</p><button onClick={() => window.alert('Contact your CivicPulse administrator for platform support.')}>Open help center <ChevronRight size={14} /></button></div>
          <div className="sidebar-foot"><span className="online-dot" /> All systems operational <span>v1.0.0</span></div>
        </div>}
        <button className="collapse-button" onClick={onCollapse} aria-label={collapsed ? 'Expand sidebar' : 'Collapse sidebar'}>
          {collapsed ? <ChevronRight size={16} /> : <ChevronLeft size={16} />}
        </button>
      </aside>
    </>
  )
}
