import { useCallback, useEffect, useMemo, useState } from 'react'
import { api } from '../api.js'
import { getRoles, getUsername } from '../auth.js'

const screens = [
  'Welfare Dashboard',
  'Scheme Management',
  'Eligibility Verification',
  'Beneficiary Management',
  'Fund Disbursement',
  'Budget Tracking',
  'Expense Tracking',
  'Utilization Monitoring',
]

const currentMonth = () => new Date().toISOString().slice(0, 7)
const currentFiscalYear = () => {
  const date = new Date()
  const year = date.getMonth() >= 3 ? date.getFullYear() : date.getFullYear() - 1
  return `${year}-${String((year + 1) % 100).padStart(2, '0')}`
}
const money = (value) => new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR', maximumFractionDigits: 2 }).format(Number(value || 0))
function can(...roles) {
  const currentRoles = new Set(getRoles())
  return roles.some((role) => currentRoles.has(role))
}

function Field({ label, children }) {
  return <label className="welfare-field"><span>{label}</span>{children}</label>
}

function Button({ children, onClick, disabled, kind = 'primary', type = 'button' }) {
  return <button type={type} className={`button ${kind === 'outline' ? 'button-outline' : 'button-primary'}`} onClick={onClick} disabled={disabled}>{children}</button>
}

function Status({ value }) {
  const tone = ['ACTIVE', 'ELIGIBLE', 'PAID', 'HEALTHY'].includes(value) ? 'badge-green'
    : ['REJECTED', 'FAILED', 'CLOSED', 'CRITICAL'].includes(value) ? 'badge-red' : 'badge-blue'
  return <span className={`badge ${tone}`}>{value || '—'}</span>
}

export default function WelfareBudget() {
  const currentUsername = getUsername()
  const [screen, setScreen] = useState(screens[0])
  const [fiscalYear, setFiscalYear] = useState(currentFiscalYear())
  const [schemes, setSchemes] = useState([])
  const [beneficiaries, setBeneficiaries] = useState([])
  const [activeBeneficiaries, setActiveBeneficiaries] = useState([])
  const [beneficiaryTotal, setBeneficiaryTotal] = useState(0)
  const [beneficiaryPages, setBeneficiaryPages] = useState(0)
  const [beneficiaryPage, setBeneficiaryPage] = useState(0)
  const [beneficiaryQuery, setBeneficiaryQuery] = useState('')
  const [activeBeneficiaryQuery, setActiveBeneficiaryQuery] = useState('')
  const [disbursements, setDisbursements] = useState([])
  const [budgets, setBudgets] = useState([])
  const [report, setReport] = useState(null)
  const [schemeSummaries, setSchemeSummaries] = useState([])
  const [schemeDetailsId, setSchemeDetailsId] = useState(null)
  const [selectedBeneficiary, setSelectedBeneficiary] = useState(null)
  const [beneficiaryHistory, setBeneficiaryHistory] = useState([])
  const [historyLoading, setHistoryLoading] = useState(false)
  const [expenses, setExpenses] = useState([])
  const [categories, setCategories] = useState([])
  const [budgetId, setBudgetId] = useState('')
  const [loading, setLoading] = useState(true)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const [success, setSuccess] = useState('')
  const [eligibility, setEligibility] = useState(null)
  const [compliance, setCompliance] = useState(null)
  const [beneficiaryFilter, setBeneficiaryFilter] = useState({ schemeId: '', status: '' })
  const [schemeForm, setSchemeForm] = useState({
    code: '', name: '', department: '', description: '', allocatedBudget: '', benefitAmount: '',
    minAge: '18', maxAge: '120', maxAnnualIncome: '0', allowedWards: '', startDate: '', endDate: '',
  })
  const [eligibilityForm, setEligibilityForm] = useState({ schemeId: '', citizenId: '', declaredIncome: '' })
  const [enrollmentForm, setEnrollmentForm] = useState({ schemeId: '', citizenId: '', declaredIncome: '' })
  const [paymentForm, setPaymentForm] = useState({ beneficiaryId: '', paymentPeriod: currentMonth() })
  const [budgetForm, setBudgetForm] = useState({ department: '', allocatedAmount: '' })
  const [expenseForm, setExpenseForm] = useState({ category: '', amount: '', description: '' })

  const loadData = useCallback(async () => {
    setLoading(true)
    setError('')
    const results = await Promise.allSettled([
      api('/welfare/schemes'),
      api(`/welfare/beneficiaries?page=${beneficiaryPage}&size=20${beneficiaryFilter.schemeId ? `&schemeId=${encodeURIComponent(beneficiaryFilter.schemeId)}` : ''}${beneficiaryFilter.status ? `&status=${encodeURIComponent(beneficiaryFilter.status)}` : ''}${beneficiaryQuery.trim() ? `&q=${encodeURIComponent(beneficiaryQuery.trim())}` : ''}`),
      api(`/welfare/beneficiaries?status=ACTIVE&page=0&size=100${activeBeneficiaryQuery.trim() ? `&q=${encodeURIComponent(activeBeneficiaryQuery.trim())}` : ''}`),
      api('/welfare/disbursements'),
      api(`/budgets?fiscalYear=${encodeURIComponent(fiscalYear)}`),
      api(`/budgets/report?fiscalYear=${encodeURIComponent(fiscalYear)}`),
    ])
    const failures = []
    if (results[0].status === 'fulfilled') {
      setSchemes(results[0].value)
      const summaryResults = await Promise.allSettled(
        results[0].value.map((scheme) => api(`/welfare/schemes/${scheme.id}/summary`)),
      )
      setSchemeSummaries(summaryResults.filter((item) => item.status === 'fulfilled').map((item) => item.value))
      summaryResults.forEach((item, index) => {
        if (item.status === 'rejected') failures.push(`${results[0].value[index].code} summary: ${item.reason.message}`)
      })
    } else {
      setSchemes([])
      setSchemeSummaries([])
      failures.push(`Schemes: ${results[0].reason.message}`)
    }
    if (results[1].status === 'fulfilled') {
      setBeneficiaries(results[1].value.content || [])
      setBeneficiaryTotal(results[1].value.totalElements || 0)
      setBeneficiaryPages(results[1].value.totalPages || 0)
    } else {
      setBeneficiaries([])
      setBeneficiaryTotal(0)
      setBeneficiaryPages(0)
      failures.push(`Beneficiaries: ${results[1].reason.message}`)
    }
    if (results[2].status === 'fulfilled') setActiveBeneficiaries(results[2].value.content || [])
    else {
      setActiveBeneficiaries([])
      failures.push(`Active beneficiary list: ${results[2].reason.message}`)
    }
    if (results[3].status === 'fulfilled') setDisbursements(results[3].value)
    else {
      setDisbursements([])
      failures.push(`Disbursements: ${results[3].reason.message}`)
    }
    if (results[4].status === 'fulfilled') {
      setBudgets(results[4].value)
      setBudgetId((old) => old && results[4].value.some((item) => String(item.id) === old) ? old : String(results[4].value[0]?.id || ''))
    } else {
      setBudgets([])
      setBudgetId('')
      failures.push(`Budgets: ${results[4].reason.message}`)
    }
    if (results[5].status === 'fulfilled') setReport(results[5].value)
    else {
      setReport(null)
      failures.push(`Utilization report: ${results[5].reason.message}`)
    }
    if (failures.length) setError(failures.join(' · '))
    setLoading(false)
  }, [fiscalYear, beneficiaryFilter, beneficiaryPage, beneficiaryQuery, activeBeneficiaryQuery])

  useEffect(() => { loadData() }, [loadData])

  useEffect(() => {
    if (!budgetId) {
      setExpenses([])
      setCategories([])
      return
    }
    Promise.all([
      api(`/budgets/${encodeURIComponent(budgetId)}/expenses`),
      api(`/budgets/${encodeURIComponent(budgetId)}/categories`),
    ]).then(([expenseRows, categoryRows]) => {
      setExpenses(expenseRows)
      setCategories(categoryRows)
    }).catch((requestError) => setError(`Expense data: ${requestError.message}`))
  }, [budgetId, report])

  const updateForm = (setter) => (event) => setter((old) => ({ ...old, [event.target.name]: event.target.value }))
  const runAction = async (action, message) => {
    setBusy(true)
    setError('')
    setSuccess('')
    try {
      const result = await action()
      setSuccess(typeof result === 'string' ? result : message)
      await loadData()
      return true
    } catch (requestError) {
      setError(requestError.message || 'The operation failed.')
      return false
    } finally {
      setBusy(false)
    }
  }

  const submitScheme = (event) => {
    event.preventDefault()
    runAction(async () => {
      await api('/welfare/schemes', {
        method: 'POST',
        body: {
          ...schemeForm,
          allocatedBudget: schemeForm.allocatedBudget,
          benefitAmount: schemeForm.benefitAmount,
          minAge: Number(schemeForm.minAge),
          maxAge: Number(schemeForm.maxAge),
          maxAnnualIncome: schemeForm.maxAnnualIncome,
          allowedWards: schemeForm.allowedWards.split(',').map((ward) => Number(ward.trim())).filter(Number.isInteger),
        },
      })
      setSchemeForm({ code: '', name: '', department: '', description: '', allocatedBudget: '', benefitAmount: '', minAge: '18', maxAge: '120', maxAnnualIncome: '0', allowedWards: '', startDate: '', endDate: '' })
    }, 'Scheme saved.')
  }

  const checkEligibility = (event) => {
    event.preventDefault()
    setEligibility(null)
    runAction(async () => {
      const result = await api(`/welfare/schemes/${encodeURIComponent(eligibilityForm.schemeId)}/eligibility`, {
        method: 'POST',
        body: { citizenId: eligibilityForm.citizenId, declaredIncome: eligibilityForm.declaredIncome },
      })
      setEligibility(result)
    }, 'Eligibility check completed. No enrollment was saved.')
  }

  const enroll = (event) => {
    event.preventDefault()
    runAction(async () => {
      await api(`/welfare/schemes/${encodeURIComponent(enrollmentForm.schemeId)}/enroll`, {
        method: 'POST',
        body: { citizenId: enrollmentForm.citizenId, declaredIncome: enrollmentForm.declaredIncome },
      })
      setEnrollmentForm({ schemeId: '', citizenId: '', declaredIncome: '' })
    }, 'Enrollment recorded.')
  }

  const changeBeneficiaryStatus = (beneficiary, status) => {
    if (!window.confirm(`Change beneficiary ${beneficiary.citizenName} to ${status}?`)) return
    runAction(() => api(`/welfare/beneficiaries/${beneficiary.id}/status`, { method: 'PUT', body: { status } }), 'Beneficiary status updated.')
  }

  const showBeneficiaryHistory = async (beneficiary) => {
    setSelectedBeneficiary(beneficiary)
    setHistoryLoading(true)
    setError('')
    try {
      setBeneficiaryHistory(await api(`/welfare/beneficiaries/${beneficiary.id}/history`))
    } catch (requestError) {
      setBeneficiaryHistory([])
      setError(`Beneficiary history: ${requestError.message}`)
    } finally {
      setHistoryLoading(false)
    }
  }

  const paymentRequest = () => ({
    beneficiaryId: Number(paymentForm.beneficiaryId),
    paymentPeriod: paymentForm.paymentPeriod,
  })

  const checkPayment = (event) => {
    event.preventDefault()
    setCompliance(null)
    runAction(async () => setCompliance(await api('/welfare/disbursements/compliance', {
      method: 'POST', body: paymentRequest(),
    })), 'Compliance check completed.')
  }

  const createPayment = () => runAction(async () => {
    const created = await api('/welfare/disbursements', { method: 'POST', body: paymentRequest() })
    setCompliance(null)
    return `Pending disbursement ${created.id} created. Amount: ${money(created.amount)}.`
  }, 'Pending disbursement created.')

  const approvePayment = (payment) => {
    if (!window.confirm(`Approve payment ${payment.id} for ${money(payment.amount)}? This will mark it PAID.`)) return
    runAction(() => api(`/welfare/disbursements/${payment.id}/approve`, { method: 'PUT' }), 'Payment approved and queued for budget recording.')
  }

  const failPayment = (payment) => {
    const reason = window.prompt(`Why did payment ${payment.id} fail?`)
    if (!reason?.trim()) return
    runAction(() => api(`/welfare/disbursements/${payment.id}/fail`, { method: 'PUT', body: { reason } }), 'Payment marked failed. It can be retried.')
  }

  const submitBudget = (event) => {
    event.preventDefault()
    runAction(async () => {
      await api('/budgets', { method: 'POST', body: { ...budgetForm, fiscalYear } })
      setBudgetForm({ department: '', allocatedAmount: '' })
    }, 'Department budget created.')
  }

  const submitExpense = (event) => {
    event.preventDefault()
    if (!budgetId) {
      setError('Select a department budget before adding an expense.')
      return
    }
    runAction(async () => {
      await api(`/budgets/${encodeURIComponent(budgetId)}/expenses`, {
        method: 'POST',
        body: { ...expenseForm },
      })
      setExpenseForm({ category: '', amount: '', description: '' })
    }, 'Expense recorded.')
  }

  const selectedBudget = budgets.find((item) => String(item.id) === budgetId)
  const selectedSchemeDetails = schemes.find((item) => item.id === schemeDetailsId)
  const paidTotal = useMemo(() => disbursements.filter((item) => item.status === 'PAID')
    .reduce((sum, item) => sum + Number(item.amount), 0), [disbursements])
  const recentPayments = useMemo(() => [...disbursements]
    .sort((a, b) => String(b.paidAt || b.createdAt).localeCompare(String(a.paidAt || a.createdAt)))
    .slice(0, 8), [disbursements])

  const renderDashboard = () => <div className="page-enter">
    <div className="page-title-row"><div><div className="eyebrow">WELFARE & FINANCIAL OPERATIONS</div><h1>Welfare dashboard</h1><p>Live scheme, beneficiary, disbursement and budget data.</p></div><Button kind="outline" onClick={loadData} disabled={loading}>Refresh data</Button></div>
    <div className="welfare-kpis">
      <article className="panel welfare-kpi"><small>ACTIVE SCHEMES</small><strong>{schemes.filter((item) => item.status === 'ACTIVE').length}</strong><span>{schemes.length} total schemes</span></article>
      <article className="panel welfare-kpi"><small>BENEFICIARIES</small><strong>{beneficiaryTotal}</strong><span>Current filtered page contains {beneficiaries.length}</span></article>
      <article className="panel welfare-kpi"><small>PAID DISBURSEMENTS</small><strong>{money(paidTotal)}</strong><span>{disbursements.filter((item) => item.status === 'PAID').length} paid transactions</span></article>
      <article className="panel welfare-kpi"><small>ALLOCATED BUDGET · {fiscalYear}</small><strong>{money(report?.overallAllocatedAmount)}</strong><span>Spent {money(report?.overallSpentAmount)}</span></article>
    </div>
    <div className="welfare-grid">
      <section className="panel welfare-panel"><h2>Scheme utilization · {fiscalYear}</h2>{schemeSummaries.length ? <div className="table-scroll"><table><thead><tr><th>SCHEME</th><th>DEPARTMENT</th><th>STATUS</th><th>BENEFICIARIES</th><th>ALLOCATED</th><th>DISBURSED</th><th>UTILIZATION</th></tr></thead><tbody>{schemeSummaries.map((item) => {
        const scheme = item.scheme
        const percent = scheme.allocatedBudget > 0 ? (Number(item.paidAmount) / Number(scheme.allocatedBudget) * 100) : 0
        return <tr key={scheme.id}><td><strong>{scheme.name}</strong><small className="sub-cell">{scheme.code}</small></td><td>{scheme.department}</td><td><Status value={scheme.status} /></td><td>{item.beneficiaryCount}</td><td>{money(scheme.allocatedBudget)}</td><td>{money(item.paidAmount)}</td><td>{percent.toFixed(2)}%</td></tr>
      })}</tbody></table></div> : <p className="welfare-muted">No schemes are available in the backend yet.</p>}</section>
      <section className="panel welfare-panel"><h2>Recent disbursements</h2>{recentPayments.length ? <div className="welfare-record-list">{recentPayments.map((item) => <div className="welfare-record" key={item.id}><div><strong>{item.reference || `Payment ${item.id}`}</strong><small>{item.citizenId} · {item.paymentPeriod}</small></div><Status value={item.status} /><span>{money(item.amount)}</span></div>)}</div> : <p className="welfare-muted">No disbursements are recorded.</p>}</section>
    </div>
  </div>

  const renderSchemes = () => <div className="page-enter">
    <div className="page-title-row"><div><div className="eyebrow">PROGRAM ADMINISTRATION</div><h1>Scheme management</h1><p>Create schemes and control their lifecycle.</p></div></div>
    {can('ADMIN') && <form className="panel welfare-form" onSubmit={submitScheme}>
      <h2>Create a scheme</h2><div className="welfare-form-grid">
        <Field label="Scheme code"><input required maxLength="40" name="code" value={schemeForm.code} onChange={updateForm(setSchemeForm)} /></Field>
        <Field label="Scheme name"><input required maxLength="160" name="name" value={schemeForm.name} onChange={updateForm(setSchemeForm)} /></Field>
        <Field label="Department"><input required name="department" value={schemeForm.department} onChange={updateForm(setSchemeForm)} /></Field>
        <Field label="Allocated budget (INR)"><input required min="0.01" step="0.01" type="number" name="allocatedBudget" value={schemeForm.allocatedBudget} onChange={updateForm(setSchemeForm)} /></Field>
        <Field label="Benefit amount (INR)"><input required min="0.01" step="0.01" type="number" name="benefitAmount" value={schemeForm.benefitAmount} onChange={updateForm(setSchemeForm)} /></Field>
        <Field label="Maximum annual income (INR)"><input required min="0" step="0.01" type="number" name="maxAnnualIncome" value={schemeForm.maxAnnualIncome} onChange={updateForm(setSchemeForm)} /></Field>
        <Field label="Minimum age"><input required min="0" type="number" name="minAge" value={schemeForm.minAge} onChange={updateForm(setSchemeForm)} /></Field>
        <Field label="Maximum age"><input required min="0" type="number" name="maxAge" value={schemeForm.maxAge} onChange={updateForm(setSchemeForm)} /></Field>
        <Field label="Allowed ward numbers (comma separated)"><input required placeholder="1, 2, 3" name="allowedWards" value={schemeForm.allowedWards} onChange={updateForm(setSchemeForm)} /></Field>
        <Field label="Start date"><input required type="date" name="startDate" value={schemeForm.startDate} onChange={updateForm(setSchemeForm)} /></Field>
        <Field label="End date"><input required type="date" name="endDate" value={schemeForm.endDate} onChange={updateForm(setSchemeForm)} /></Field>
        <Field label="Description"><input name="description" value={schemeForm.description} onChange={updateForm(setSchemeForm)} /></Field>
      </div><Button type="submit" disabled={busy}>Save draft scheme</Button>
    </form>}
    <section className="panel welfare-panel"><h2>Scheme register</h2>{schemes.length ? <div className="table-scroll"><table><thead><tr><th>CODE / NAME</th><th>DEPARTMENT</th><th>BENEFIT</th><th>ALLOCATED</th><th>VALIDITY</th><th>STATUS</th><th>ACTIONS</th></tr></thead><tbody>
      {schemes.map((scheme) => <tr key={scheme.id}><td><strong>{scheme.code}</strong><small className="sub-cell">{scheme.name}</small></td><td>{scheme.department}</td><td>{money(scheme.benefitAmount)}</td><td>{money(scheme.allocatedBudget)}</td><td>{scheme.startDate} – {scheme.endDate}</td><td><Status value={scheme.status} /></td><td className="welfare-actions">
        <Button kind="outline" onClick={() => setSchemeDetailsId((id) => id === scheme.id ? null : scheme.id)}>Details</Button>
        {can('ADMIN') && scheme.status === 'DRAFT' && <Button onClick={() => runAction(() => api(`/welfare/schemes/${scheme.id}/activate`, { method: 'PUT' }), 'Scheme activated.') } disabled={busy}>Activate</Button>}
        {can('ADMIN') && scheme.status === 'ACTIVE' && <Button kind="outline" onClick={() => window.confirm(`Close scheme ${scheme.code}?`) && runAction(() => api(`/welfare/schemes/${scheme.id}/close`, { method: 'PUT' }), 'Scheme closed.')} disabled={busy}>Close</Button>}
      </td></tr>)}
    </tbody></table></div> : <p className="welfare-muted">No schemes found.</p>}</section>
    {selectedSchemeDetails && <section className="panel welfare-panel"><h2>{selectedSchemeDetails.name} · scheme details</h2><div className="welfare-detail-grid"><span>Code<strong>{selectedSchemeDetails.code}</strong></span><span>Department<strong>{selectedSchemeDetails.department}</strong></span><span>Age range<strong>{selectedSchemeDetails.minAge}–{selectedSchemeDetails.maxAge}</strong></span><span>Income limit<strong>{money(selectedSchemeDetails.maxAnnualIncome)}</strong></span><span>Allowed wards<strong>{selectedSchemeDetails.allowedWards.join(', ')}</strong></span><span>Validity<strong>{selectedSchemeDetails.startDate} – {selectedSchemeDetails.endDate}</strong></span></div><p className="welfare-muted">{selectedSchemeDetails.description || 'No description provided.'}</p></section>}
  </div>

  const renderEligibility = () => <div className="page-enter">
    <div className="page-title-row"><div><div className="eyebrow">PRE-ENROLLMENT CHECK</div><h1>Eligibility verification</h1><p>Run a non-persistent check against citizen and scheme data.</p></div></div>
    <form className="panel welfare-form" onSubmit={checkEligibility}><h2>Check scheme eligibility</h2><div className="welfare-form-grid">
      <Field label="Scheme"><select required name="schemeId" value={eligibilityForm.schemeId} onChange={updateForm(setEligibilityForm)}><option value="">Select a scheme</option>{schemes.map((scheme) => <option key={scheme.id} value={scheme.id}>{scheme.code} — {scheme.name}</option>)}</select></Field>
      <Field label="Citizen ID"><input required name="citizenId" value={eligibilityForm.citizenId} onChange={updateForm(setEligibilityForm)} /></Field>
      <Field label="Declared annual income (INR)"><input required min="0" step="0.01" type="number" name="declaredIncome" value={eligibilityForm.declaredIncome} onChange={updateForm(setEligibilityForm)} /></Field>
    </div><Button type="submit" disabled={busy || !can('ADMIN', 'OFFICER')}>Run eligibility check</Button></form>
    {eligibility && <section className="panel welfare-panel"><h2>Eligibility result · age {eligibility.age ?? 'not available'}</h2><Status value={eligibility.eligible ? 'ELIGIBLE' : 'REJECTED'} />{eligibility.failedReasons.length ? <ul className="welfare-errors">{eligibility.failedReasons.map((reason) => <li key={reason}>{reason}</li>)}</ul> : <p className="welfare-muted">All eligibility checks passed. This dry-run did not save an enrollment.</p>}</section>}
  </div>

  const renderBeneficiaries = () => <div className="page-enter">
    <div className="page-title-row"><div><div className="eyebrow">CITIZEN BENEFIT REGISTER</div><h1>Beneficiary management</h1><p>Filter, enroll, activate, suspend and reactivate beneficiaries.</p></div></div>
    <form className="panel welfare-form" onSubmit={enroll}><h2>Enroll a citizen</h2><div className="welfare-form-grid">
      <Field label="Scheme"><select required name="schemeId" value={enrollmentForm.schemeId} onChange={updateForm(setEnrollmentForm)}><option value="">Select a scheme</option>{schemes.map((scheme) => <option key={scheme.id} value={scheme.id}>{scheme.code} — {scheme.name}</option>)}</select></Field>
      <Field label="Citizen ID"><input required name="citizenId" value={enrollmentForm.citizenId} onChange={updateForm(setEnrollmentForm)} /></Field>
      <Field label="Declared annual income (INR)"><input required min="0" step="0.01" type="number" name="declaredIncome" value={enrollmentForm.declaredIncome} onChange={updateForm(setEnrollmentForm)} /></Field>
    </div><Button type="submit" disabled={busy || !can('ADMIN', 'OFFICER')}>Submit enrollment</Button></form>
    <section className="panel welfare-panel"><div className="welfare-panel-heading"><div><h2>Beneficiary register <small>{beneficiaryTotal} matches</small></h2><input className="welfare-inline-search" aria-label="Search beneficiaries" placeholder="Search name or citizen ID" value={beneficiaryQuery} onChange={(event) => { setBeneficiaryPage(0); setBeneficiaryQuery(event.target.value) }} /></div><div className="welfare-filters">
      <select aria-label="Filter by scheme" value={beneficiaryFilter.schemeId} onChange={(event) => { setBeneficiaryPage(0); setBeneficiaryFilter((old) => ({ ...old, schemeId: event.target.value })) }}><option value="">All schemes</option>{schemes.map((scheme) => <option key={scheme.id} value={scheme.id}>{scheme.code}</option>)}</select>
      <select aria-label="Filter by status" value={beneficiaryFilter.status} onChange={(event) => { setBeneficiaryPage(0); setBeneficiaryFilter((old) => ({ ...old, status: event.target.value })) }}><option value="">All statuses</option>{['ELIGIBLE', 'ACTIVE', 'SUSPENDED', 'REJECTED'].map((status) => <option key={status}>{status}</option>)}</select>
    </div></div>
    {beneficiaries.length ? <div className="table-scroll"><table><thead><tr><th>CITIZEN</th><th>SCHEME</th><th>DECLARED INCOME</th><th>ENROLLED</th><th>STATUS</th><th>ACTIONS</th></tr></thead><tbody>{beneficiaries.map((item) => <tr key={item.id}><td><strong>{item.citizenName}</strong><small className="sub-cell">{item.citizenId}</small>{item.rejectionReason && <small className="welfare-rejection">{item.rejectionReason}</small>}</td><td>{schemes.find((scheme) => scheme.id === item.schemeId)?.name || item.schemeId}</td><td>{money(item.declaredIncome)}</td><td>{item.enrolledAt ? new Date(item.enrolledAt).toLocaleDateString() : '—'}</td><td><Status value={item.status} /></td><td className="welfare-actions"><Button kind="outline" onClick={() => showBeneficiaryHistory(item)} disabled={historyLoading}>History</Button>{can('ADMIN', 'OFFICER') && item.status === 'ELIGIBLE' && <Button onClick={() => changeBeneficiaryStatus(item, 'ACTIVE')} disabled={busy}>Activate</Button>}{can('ADMIN', 'OFFICER') && item.status === 'ACTIVE' && <Button kind="outline" onClick={() => changeBeneficiaryStatus(item, 'SUSPENDED')} disabled={busy}>Suspend</Button>}{can('ADMIN', 'OFFICER') && item.status === 'SUSPENDED' && <Button onClick={() => changeBeneficiaryStatus(item, 'ACTIVE')} disabled={busy}>Reactivate</Button>}</td></tr>)}</tbody></table></div> : <p className="welfare-muted">No beneficiaries match the selected filters.</p>}
      {selectedBeneficiary && <section className="panel welfare-panel"><h2>Beneficiary details · {selectedBeneficiary.citizenName}</h2><div className="welfare-detail-grid"><span>Citizen ID<strong>{selectedBeneficiary.citizenId}</strong></span><span>Scheme<strong>{schemes.find((scheme) => scheme.id === selectedBeneficiary.schemeId)?.name || selectedBeneficiary.schemeId}</strong></span><span>Declared income<strong>{money(selectedBeneficiary.declaredIncome)}</strong></span><span>Enrolled<strong>{selectedBeneficiary.enrolledAt ? new Date(selectedBeneficiary.enrolledAt).toLocaleString() : '—'}</strong></span><span>Status<strong>{selectedBeneficiary.status}</strong></span><span>Rejection reason<strong>{selectedBeneficiary.rejectionReason || '—'}</strong></span></div><h3>Status history</h3>{historyLoading ? <p className="welfare-muted">Loading history…</p> : beneficiaryHistory.length ? <div className="welfare-record-list">{beneficiaryHistory.map((entry) => <div className="welfare-record" key={entry.id}><div><strong>{entry.previousStatus || '—'} → {entry.newStatus}</strong><small>{entry.actor} · {entry.createdAt ? new Date(entry.createdAt).toLocaleString() : '—'}</small><small>{entry.details || ''}</small></div></div>)}</div> : <p className="welfare-muted">No status history is available.</p>}</section>}
      {beneficiaryPages > 1 && <div className="welfare-pagination"><Button kind="outline" onClick={() => setBeneficiaryPage((page) => Math.max(0, page - 1))} disabled={beneficiaryPage === 0 || loading}>Previous</Button><span>Page {beneficiaryPage + 1} of {beneficiaryPages}</span><Button kind="outline" onClick={() => setBeneficiaryPage((page) => Math.min(beneficiaryPages - 1, page + 1))} disabled={beneficiaryPage + 1 >= beneficiaryPages || loading}>Next</Button></div>}
    </section>
  </div>

  const renderDisbursements = () => <div className="page-enter">
    <div className="page-title-row"><div><div className="eyebrow">CONTROLLED FUND RELEASE</div><h1>Fund disbursement</h1><p>Payments reserve scheme funds until commissioner approval.</p></div></div>
    <form className="panel welfare-form" onSubmit={checkPayment}><h2>Check and create a payment</h2><div className="welfare-form-grid">
      <Field label="Search active beneficiaries"><input aria-label="Search active beneficiaries by name or citizen ID" placeholder="Name or citizen ID" value={activeBeneficiaryQuery} onChange={(event) => setActiveBeneficiaryQuery(event.target.value)} /></Field>
      <Field label="Active beneficiary"><select required name="beneficiaryId" value={paymentForm.beneficiaryId} onChange={(event) => { setPaymentForm((old) => ({ ...old, beneficiaryId: event.target.value })); setCompliance(null) }}><option value="">Select a beneficiary</option>{activeBeneficiaries.map((item) => <option key={item.id} value={item.id}>{item.citizenName} · {item.citizenId}</option>)}</select></Field>
      <Field label="Payment period"><input required type="month" name="paymentPeriod" value={paymentForm.paymentPeriod} onChange={(event) => { setPaymentForm((old) => ({ ...old, paymentPeriod: event.target.value })); setCompliance(null) }} /></Field>
    </div><p className="welfare-muted">The selector loads up to 100 active matches; refine the search to find beneficiaries outside the first page.</p><div className="welfare-actions"><Button type="submit" disabled={busy || !can('ADMIN', 'OFFICER')}>Run compliance check</Button>{compliance?.compliant && <Button onClick={createPayment} disabled={busy || !can('ADMIN', 'OFFICER')}>Create pending payment · {money(compliance.amount)}</Button>}</div></form>
    {compliance && <section className="panel welfare-panel"><h2>Compliance result</h2><Status value={compliance.compliant ? 'COMPLIANT' : 'REJECTED'} />{compliance.compliant ? <p className="welfare-muted">Available allocation before reservation: {money(compliance.remainingAllocation)}.</p> : <ul className="welfare-errors">{compliance.violations.map((violation) => <li key={violation}>{violation}</li>)}</ul>}</section>}
    <section className="panel welfare-panel"><h2>Disbursement register</h2>{disbursements.length ? <div className="table-scroll"><table><thead><tr><th>REFERENCE / ID</th><th>BENEFICIARY</th><th>SCHEME</th><th>PERIOD</th><th>AMOUNT</th><th>STATUS</th><th>ACTIONS</th></tr></thead><tbody>{disbursements.map((item) => <tr key={item.id}><td><strong>{item.reference || `Payment ${item.id}`}</strong><small className="sub-cell">Created by {item.createdBy}</small>{item.failureReason && <small className="welfare-rejection">{item.failureReason}</small>}</td><td>{item.citizenId}</td><td>{item.schemeCode}</td><td>{item.paymentPeriod}</td><td>{money(item.amount)}</td><td><Status value={item.status} /></td><td className="welfare-actions">{item.status === 'PENDING' && can('COMMISSIONER') && <Button onClick={() => approvePayment(item)} disabled={busy || item.createdBy === currentUsername}>Approve</Button>}{item.status === 'PENDING' && can('ADMIN', 'OFFICER') && <Button kind="outline" onClick={() => failPayment(item)} disabled={busy}>Mark failed</Button>}</td></tr>)}</tbody></table></div> : <p className="welfare-muted">No disbursements recorded.</p>}</section>
  </div>

  const renderBudgets = () => <div className="page-enter">
    <div className="page-title-row"><div><div className="eyebrow">ANNUAL ALLOCATION</div><h1>Budget tracking</h1><p>Fiscal years follow India’s April-to-March calendar.</p></div><FiscalYearControl fiscalYear={fiscalYear} onChange={setFiscalYear} /></div>
    {can('ADMIN', 'COMMISSIONER') && <form className="panel welfare-form" onSubmit={submitBudget}><h2>Create department budget · {fiscalYear}</h2><div className="welfare-form-grid"><Field label="Department"><input required name="department" value={budgetForm.department} onChange={updateForm(setBudgetForm)} /></Field><Field label="Allocated amount (INR)"><input required min="0.01" step="0.01" type="number" name="allocatedAmount" value={budgetForm.allocatedAmount} onChange={updateForm(setBudgetForm)} /></Field></div><Button type="submit" disabled={busy}>Create budget</Button></form>}
    <section className="panel welfare-panel"><h2>Department budgets</h2>{budgets.length ? <div className="table-scroll"><table><thead><tr><th>DEPARTMENT</th><th>FISCAL YEAR</th><th>ALLOCATED</th><th>SPENT</th><th>REMAINING</th><th>VERSION</th></tr></thead><tbody>{budgets.map((item) => <tr key={item.id}><td><strong>{item.department}</strong></td><td>{item.fiscalYear}</td><td>{money(item.allocatedAmount)}</td><td>{money(item.spentAmount)}</td><td>{money(item.remainingAmount)}</td><td>{item.version}</td></tr>)}</tbody></table></div> : <p className="welfare-muted">No budgets exist for {fiscalYear}.</p>}</section>
  </div>

  const renderExpenses = () => <div className="page-enter">
    <div className="page-title-row"><div><div className="eyebrow">SPENDING LEDGER</div><h1>Expense tracking</h1><p>Manual expenses and event-recorded welfare payouts.</p></div><BudgetControl budgets={budgets} budgetId={budgetId} onChange={setBudgetId} /></div>
    {can('ADMIN', 'COMMISSIONER') && <form className="panel welfare-form" onSubmit={submitExpense}><h2>Record manual expense</h2><div className="welfare-form-grid"><Field label="Category"><input required name="category" value={expenseForm.category} onChange={updateForm(setExpenseForm)} /></Field><Field label="Amount (INR)"><input required min="0.01" step="0.01" type="number" name="amount" value={expenseForm.amount} onChange={updateForm(setExpenseForm)} /></Field><Field label="Description"><input required name="description" value={expenseForm.description} onChange={updateForm(setExpenseForm)} /></Field></div><Button type="submit" disabled={busy || !budgetId}>Record expense</Button></form>}
    <div className="welfare-grid"><section className="panel welfare-panel"><h2>Category totals</h2>{categories.length ? categories.map((item) => <div className="welfare-record" key={item.category}><strong>{item.category}</strong><span>{money(item.amount)}</span></div>) : <p className="welfare-muted">No expense categories found.</p>}</section><section className="panel welfare-panel"><h2>Selected budget</h2>{selectedBudget ? <><strong>{selectedBudget.department} · {selectedBudget.fiscalYear}</strong><p className="welfare-muted">Remaining: {money(selectedBudget.remainingAmount)}</p></> : <p className="welfare-muted">Select a budget to inspect its ledger.</p>}</section></div>
    <section className="panel welfare-panel"><h2>Expense ledger</h2>{expenses.length ? <div className="table-scroll"><table><thead><tr><th>CREATED</th><th>CATEGORY</th><th>DESCRIPTION</th><th>SOURCE</th><th>REFERENCE</th><th>AMOUNT</th></tr></thead><tbody>{expenses.map((item) => <tr key={item.id}><td>{item.createdAt ? new Date(item.createdAt).toLocaleString() : '—'}</td><td>{item.category}</td><td>{item.description}</td><td>{item.sourceType}</td><td>{item.sourceRef}</td><td>{money(item.amount)}</td></tr>)}</tbody></table></div> : <p className="welfare-muted">No expenses recorded against this budget.</p>}</section>
  </div>

  const renderUtilization = () => <div className="page-enter">
    <div className="page-title-row"><div><div className="eyebrow">FINANCIAL HEALTH</div><h1>Utilization monitoring</h1><p>Actual allocations and recorded expenses · {fiscalYear}</p></div><FiscalYearControl fiscalYear={fiscalYear} onChange={setFiscalYear} /></div>
    {report && <><div className="welfare-kpis"><article className="panel welfare-kpi"><small>OVERALL UTILIZATION</small><strong>{report.overallUtilizationPercentage}%</strong><Status value={report.overallStatus} /></article><article className="panel welfare-kpi"><small>OVERALL ALLOCATION</small><strong>{money(report.overallAllocatedAmount)}</strong></article><article className="panel welfare-kpi"><small>SPENT</small><strong>{money(report.overallSpentAmount)}</strong></article><article className="panel welfare-kpi"><small>REMAINING</small><strong>{money(report.overallRemainingAmount)}</strong></article></div>
      <section className="panel welfare-panel"><h2>Department utilization</h2>{report.departments.length ? <div className="table-scroll"><table><thead><tr><th>DEPARTMENT</th><th>ALLOCATED</th><th>SPENT</th><th>REMAINING</th><th>UTILIZATION</th><th>STATUS</th></tr></thead><tbody>{report.departments.map((item) => <tr key={item.department}><td><strong>{item.department}</strong></td><td>{money(item.allocatedAmount)}</td><td>{money(item.spentAmount)}</td><td>{money(item.remainingAmount)}</td><td><div className="welfare-progress"><span style={{ width: `${Math.min(100, Number(item.utilizationPercentage))}%` }} /></div>{item.utilizationPercentage}%</td><td><Status value={item.status} /></td></tr>)}</tbody></table></div> : <p className="welfare-muted">No budgets available for this fiscal year.</p>}</section>
    </>}
  </div>

  const renderContent = () => {
    if (screen === 'Scheme Management') return renderSchemes()
    if (screen === 'Eligibility Verification') return renderEligibility()
    if (screen === 'Beneficiary Management') return renderBeneficiaries()
    if (screen === 'Fund Disbursement') return renderDisbursements()
    if (screen === 'Budget Tracking') return renderBudgets()
    if (screen === 'Expense Tracking') return renderExpenses()
    if (screen === 'Utilization Monitoring') return renderUtilization()
    return renderDashboard()
  }

  return <div className="welfare-module">
    <nav className="welfare-tabs" aria-label="Welfare and budget modules">{screens.map((item) => <button key={item} className={screen === item ? 'selected' : ''} onClick={() => setScreen(item)}>{item}</button>)}</nav>
    {error && <div className="welfare-alert error" role="alert"><strong>Backend request failed:</strong> {error} <button onClick={loadData}>Retry</button></div>}
    {success && <div className="welfare-alert success" role="status">{success}<button aria-label="Dismiss success message" onClick={() => setSuccess('')}>×</button></div>}
    {loading ? <section className="panel welfare-panel" aria-live="polite">Loading real welfare and budget data…</section> : renderContent()}
  </div>
}

function FiscalYearControl({ fiscalYear, onChange }) {
  return <label className="welfare-year-control">Fiscal year<input aria-label="Fiscal year" value={fiscalYear} pattern="\d{4}-\d{2}" onChange={(event) => onChange(event.target.value)} placeholder="YYYY-YY" /></label>
}

function BudgetControl({ budgets, budgetId, onChange }) {
  return <label className="welfare-year-control">Department budget<select aria-label="Department budget" value={budgetId} onChange={(event) => onChange(event.target.value)}><option value="">Select budget</option>{budgets.map((item) => <option value={item.id} key={item.id}>{item.department} · {item.fiscalYear}</option>)}</select></label>
}
