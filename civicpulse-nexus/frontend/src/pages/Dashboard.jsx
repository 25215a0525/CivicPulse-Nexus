import { useCallback, useEffect, useState } from 'react'
import { AlertCircle, ArrowRight, ArrowUpRight, CircleCheck, Download, FilePlus2, Plus, Send, Sparkles } from 'lucide-react'
import { Area, AreaChart, Bar, BarChart, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts'
import StatCard from '../components/StatCard.jsx'
import GrievanceCard from '../components/GrievanceCard.jsx'
import { downloadReportingCsv, reportingApi } from '../api.js'

const formatNumber = (value, digits = 2) => Number(value || 0).toLocaleString('en-IN', {
  maximumFractionDigits: digits,
})
const formatCurrency = (value) => `₹${formatNumber(value)}`

export default function Dashboard({ grievance, grievances, citizens, onNavigate, onView, onAssign, onClose, onAddGrievance, onAddCitizen }) {
  const [reports, setReports] = useState(null)
  const [todayReport, setTodayReport] = useState(null)
  const [departments, setDepartments] = useState([])
  const [trend, setTrend] = useState([])
  const [reportsLoading, setReportsLoading] = useState(true)
  const [reportsError, setReportsError] = useState('')
  const [feedbackRating, setFeedbackRating] = useState('5')
  const [feedbackRemarks, setFeedbackRemarks] = useState('')
  const [feedbackMessage, setFeedbackMessage] = useState('')
  const [feedbackBusy, setFeedbackBusy] = useState(false)
  const [exportBusy, setExportBusy] = useState(false)

  const loadReports = useCallback(async () => {
    try {
      const [summary, today, departmentRows, trendRows] = await Promise.all([
        reportingApi('/reports/summary'),
        reportingApi('/reports/today'),
        reportingApi('/reports/departments'),
        reportingApi('/reports/trend?days=7'),
      ])
      setReports(summary)
      setTodayReport(today)
      setDepartments(departmentRows)
      setTrend(trendRows)
      setReportsError('')
    } catch (error) {
      setReports(null)
      setTodayReport(null)
      setDepartments([])
      setTrend([])
      setReportsError(error.message || 'Reporting service is unavailable.')
    } finally {
      setReportsLoading(false)
    }
  }, [])

  useEffect(() => {
    loadReports()
    const timer = window.setInterval(loadReports, 10000)
    return () => window.clearInterval(timer)
  }, [loadReports])

  const submitFeedback = async (event) => {
    event.preventDefault()
    setFeedbackBusy(true)
    setFeedbackMessage('')
    try {
      await reportingApi('/reports/feedback', {
        method: 'POST',
        body: { rating: Number(feedbackRating), remarks: feedbackRemarks.trim() || null },
      })
      setFeedbackMessage('Thank you. Your feedback was saved.')
      setFeedbackRemarks('')
      await loadReports()
    } catch (error) {
      setFeedbackMessage(error.message || 'Feedback could not be saved.')
    } finally {
      setFeedbackBusy(false)
    }
  }

  const exportCsv = async () => {
    setExportBusy(true)
    setFeedbackMessage('')
    try {
      await downloadReportingCsv()
    } catch (error) {
      setFeedbackMessage(error.message || 'CSV export could not be downloaded.')
    } finally {
      setExportBusy(false)
    }
  }

  const resolutionRate = reports?.resolutionRate
  const cards = [
    { title: 'Citizen satisfaction', value: reports ? `${formatNumber(reports.citizenSatisfaction)} / 5` : '—', subtitle: 'Average citizen rating', kind: 'satisfaction' },
    { title: 'Service SLA', value: reports ? `${formatNumber(reports.serviceSla)}%` : '—', subtitle: 'Resolved within deadline', kind: 'sla' },
    { title: 'Revenue collected', value: reports ? formatCurrency(reports.revenueCollected) : '—', subtitle: 'Certificate fees', kind: 'revenue' },
    { title: 'Welfare disbursed', value: reports ? formatCurrency(reports.welfareDisbursed) : '—', subtitle: 'Approved payments', kind: 'welfare' },
    { title: 'Resolution rate', value: reports ? `${formatNumber(reports.resolutionRate)}%` : '—', subtitle: 'Resolved vs. filed', kind: 'resolution' },
    { title: 'MTTR', value: reports ? `${formatNumber(reports.mttrHours)} h` : '—', subtitle: 'Average resolution time', kind: 'mttr' },
  ]
  const todayCards = [
    { label: 'Satisfaction', value: todayReport ? `${formatNumber(todayReport.citizenSatisfaction)} / 5` : '—' },
    { label: 'SLA', value: todayReport ? `${formatNumber(todayReport.serviceSla)}%` : '—' },
    { label: 'Revenue', value: todayReport ? formatCurrency(todayReport.revenueCollected) : '—' },
    { label: 'Welfare', value: todayReport ? formatCurrency(todayReport.welfareDisbursed) : '—' },
    { label: 'Resolution', value: todayReport ? `${formatNumber(todayReport.resolutionRate)}%` : '—' },
    { label: 'MTTR', value: todayReport ? `${formatNumber(todayReport.mttrHours)} h` : '—' },
  ]

  return <div className="page-enter">
    <div className="welcome-row">
      <div>
        <div className="eyebrow"><Sparkles size={13} /> YOUR CIVIC OPERATIONS, AT A GLANCE</div>
        <h1>Good morning, Admin <span className="wave">✦</span></h1>
        <p>Live reporting data refreshes every 10 seconds.</p>
      </div>
      <div className="welcome-actions">
        <button className="button button-outline" onClick={onAddCitizen}><Plus size={16} /> Add citizen</button>
        <button className="button button-primary" onClick={onAddGrievance}><FilePlus2 size={16} /> New grievance</button>
      </div>
    </div>

    {reportsError && <div className="reporting-error" role="alert"><AlertCircle size={16} /><span><strong>Reporting service unavailable.</strong> {reportsError} Metrics and charts are not being replaced with sample values.</span><button onClick={loadReports}>Retry</button></div>}
    <div className="section-label"><span>GOVERNANCE KPIs</span><span className="live-label"><i /> {reportsLoading ? 'LOADING LIVE DATA' : 'AUTO-REFRESH · 10 SEC'}</span></div>
    <div className="stats-grid reporting-stats">
      {cards.map((card) => <StatCard key={card.kind} {...card} trend={reports ? 'LIVE' : ''} period="all time" />)}
    </div>
    <section className="panel today-report-panel">
      <div className="panel-heading"><div><div className="eyebrow">DAILY SNAPSHOT</div><h2>Today’s report</h2><p>Reporting events and feedback recorded today</p></div></div>
      {todayReport ? <div className="today-report-grid">
        {todayCards.map((card) => <div className="today-report-metric" key={card.label}><span>{card.label}</span><strong>{card.value}</strong></div>)}
      </div> : <div className="report-empty">{reportsLoading ? 'Loading today’s report…' : 'Today’s report is unavailable.'}</div>}
    </section>

    <div className="content-grid dashboard-grid">
      <section className="panel activity-panel">
        <div className="panel-heading"><div><div className="eyebrow">MUNICIPAL PERFORMANCE</div><h2>Grievance activity</h2><p>Filed vs. resolved over the last 7 days</p></div><span className="select-button">Last 7 days</span></div>
        <div className="chart-legend"><span><i className="legend-filed" /> Filed</span><span><i className="legend-resolved" /> Resolved</span><strong><CircleCheck size={14} /> {reports ? `${formatNumber(resolutionRate)}% resolution rate` : 'No reporting data'}</strong></div>
        {trend.length ? <div className="activity-chart"><ResponsiveContainer width="100%" height="100%"><AreaChart data={trend} margin={{ top: 10, right: 4, left: -24, bottom: 0 }}>
          <defs><linearGradient id="filedGradient" x1="0" y1="0" x2="0" y2="1"><stop offset="0%" stopColor="#39cfc1" stopOpacity={0.22} /><stop offset="95%" stopColor="#39cfc1" stopOpacity={0} /></linearGradient><linearGradient id="resolvedGradient" x1="0" y1="0" x2="0" y2="1"><stop offset="0%" stopColor="#6686f4" stopOpacity={0.15} /><stop offset="95%" stopColor="#6686f4" stopOpacity={0} /></linearGradient></defs>
          <CartesianGrid stroke="#203441" vertical={false} /><XAxis dataKey="date" axisLine={false} tickLine={false} tick={{ fill: '#78909e', fontSize: 11 }} dy={9} tickFormatter={(value) => new Date(`${value}T00:00:00`).toLocaleDateString(undefined, { weekday: 'short' })} /><Tooltip contentStyle={{ background: '#132936', border: '1px solid #28404d', borderRadius: 10, color: '#eff6fa' }} />
          <Area type="monotone" dataKey="filed" name="Filed" stroke="#38d0c0" strokeWidth={2.2} fill="url(#filedGradient)" /><Area type="monotone" dataKey="resolved" name="Resolved" stroke="#8495ff" strokeWidth={2.2} fill="url(#resolvedGradient)" />
        </AreaChart></ResponsiveContainer></div> : <div className="report-empty">{reportsLoading ? 'Loading grievance trend…' : 'No grievance events were reported in this period.'}</div>}
        <button className="panel-link" onClick={() => onNavigate('SLA Monitoring')}>View SLA performance <ArrowRight size={14} /></button>
      </section>
      <section className="panel quick-panel">
        <div className="panel-heading"><div><div className="eyebrow">GET THINGS DONE</div><h2>Quick actions</h2></div></div>
        <div className="quick-actions">
          <button onClick={onAddCitizen}><span className="quick-icon quick-teal"><Plus size={17} /></span><span><strong>Register a citizen</strong><small>Add a new resident record</small></span><ArrowUpRight size={15} /></button>
          <button onClick={onAddGrievance}><span className="quick-icon quick-blue"><FilePlus2 size={17} /></span><span><strong>File a grievance</strong><small>Log a citizen complaint</small></span><ArrowUpRight size={15} /></button>
          <button onClick={() => onNavigate('Complaint Tracking')}><span className="quick-icon quick-violet"><ArrowRight size={17} /></span><span><strong>Track a complaint</strong><small>Follow a case’s progress</small></span><ArrowUpRight size={15} /></button>
        </div>
        <div className="citizen-summary"><span className="summary-icon"><CircleCheck size={16} /></span><div><strong>{citizens.length} citizen record{citizens.length === 1 ? '' : 's'} in workspace</strong><small>Data updates as you register residents</small></div></div>
      </section>
    </div>

    <div className="content-grid reporting-lower-grid">
      <section className="panel reporting-panel">
        <div className="panel-heading"><div><div className="eyebrow">SERVICE DELIVERY</div><h2>Department performance</h2><p>Filed grievances by department; hover for resolved counts.</p></div><button className="button button-outline button-small" onClick={exportCsv} disabled={exportBusy}><Download size={14} /> {exportBusy ? 'Exporting…' : 'Export CSV'}</button></div>
        {departments.length ? <div className="department-chart"><ResponsiveContainer width="100%" height="100%"><BarChart data={departments} margin={{ top: 14, right: 8, left: -16, bottom: 36 }}>
          <CartesianGrid stroke="#203441" vertical={false} /><XAxis dataKey="department" axisLine={false} tickLine={false} tick={{ fill: '#78909e', fontSize: 9 }} angle={-18} textAnchor="end" interval={0} /><YAxis allowDecimals={false} axisLine={false} tickLine={false} tick={{ fill: '#78909e', fontSize: 9 }} /><Tooltip contentStyle={{ background: '#132936', border: '1px solid #28404d', borderRadius: 10, color: '#eff6fa' }} /><Bar dataKey="filed" name="Filed" fill="#38cdbc" radius={[4, 4, 0, 0]} /><Bar dataKey="resolved" name="Resolved" fill="#8495ff" radius={[4, 4, 0, 0]} />
        </BarChart></ResponsiveContainer></div> : <div className="report-empty">{reportsLoading ? 'Loading departments…' : 'No department performance data is available yet.'}</div>}
        {departments.length > 0 && <div className="department-metrics-table">
          <div className="department-metrics-row department-metrics-header"><span>Department</span><span>Filed</span><span>Resolved</span><span>SLA</span><span>MTTR</span></div>
          {departments.map((department) => <div className="department-metrics-row" key={department.department}>
            <span>{department.department}</span><span>{department.filed}</span><span>{department.resolved}</span>
            <span>{formatNumber(department.serviceSla)}%</span><span>{formatNumber(department.mttrHours)} h</span>
          </div>)}
        </div>}
      </section>
      <section className="panel reporting-panel">
        <div className="panel-heading"><div><div className="eyebrow">CITIZEN VOICE</div><h2>Share service feedback</h2><p>Rate your experience from 1 to 5 stars.</p></div></div>
        <form className="report-feedback-form" onSubmit={submitFeedback}>
          <label className="form-field"><span>Rating</span><select required min="1" max="5" value={feedbackRating} onChange={(event) => setFeedbackRating(event.target.value)}>{[5, 4, 3, 2, 1].map((rating) => <option key={rating} value={rating}>{rating} {rating === 1 ? 'star' : 'stars'}</option>)}</select></label>
          <label className="form-field"><span>Comments (optional)</span><textarea maxLength={2000} rows={3} value={feedbackRemarks} onChange={(event) => setFeedbackRemarks(event.target.value)} placeholder="Tell us what went well or what needs improvement." /></label>
          <button className="button button-primary" type="submit" disabled={feedbackBusy}><Send size={14} /> {feedbackBusy ? 'Sending…' : 'Submit feedback'}</button>
          {feedbackMessage && <p className="report-feedback-message" role="status">{feedbackMessage}</p>}
        </form>
      </section>
    </div>

    <div className="section-label recent-label"><span>NEEDS ATTENTION</span><button className="panel-link" onClick={() => onNavigate('Grievances')}>All grievances <ArrowRight size={14} /></button></div>
    {grievance ? <GrievanceCard grievance={grievance} onView={onView} onAssign={onAssign} onClose={onClose} /> : <div className="report-empty">No grievance records are available.</div>}
  </div>
}
