import { Star, BadgeCheck, Landmark, Clock3, Banknote, HeartHandshake, ShieldCheck } from 'lucide-react'

const icons = { satisfaction: Star, sla: ShieldCheck, revenue: Banknote, welfare: HeartHandshake, resolution: BadgeCheck, mttr: Clock3 }
export default function StatCard({ title, value, subtitle, kind, trend, period }) {
  const Icon = icons[kind]
  return (
    <article className={`stat-card stat-${kind}`}>
      <div className="stat-top"><span className="stat-icon"><Icon size={19} /></span>{trend && <span className="stat-trend">{trend}</span>}</div>
      <p>{title}</p><div className="stat-value">{value}</div><div className="stat-bottom"><span className="stat-dot" />{subtitle}<span className="stat-period">{period}</span></div>
    </article>
  )
}
