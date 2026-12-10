import { ArrowUpRight, UsersRound, ClipboardList, BadgeCheck, FileStack, TimerReset, Landmark } from 'lucide-react'

const icons = { citizens: UsersRound, grievances: ClipboardList, resolution: BadgeCheck, applications: FileStack, approval: TimerReset, certificates: Landmark }
export default function StatCard({ title, value, subtitle, kind, trend, onClick }) {
  const Icon = icons[kind]
  return (
    <button className={`stat-card stat-${kind}`} onClick={onClick}>
      <div className="stat-top"><span className="stat-icon"><Icon size={19} /></span><span className="stat-trend">{trend}<ArrowUpRight size={13} /></span></div>
      <p>{title}</p><div className="stat-value">{value}</div><div className="stat-bottom"><span className="stat-dot" />{subtitle}<span className="stat-period">this month</span></div>
    </button>
  )
}
