import { useCallback, useEffect, useMemo, useState } from 'react'
import { AlertCircle, Check, ChevronRight, Download, X } from 'lucide-react'
import Sidebar from './components/Sidebar.jsx'
import Header from './components/Header.jsx'
import Modal from './components/Modal.jsx'
import Dashboard from './pages/Dashboard.jsx'
import Citizens from './pages/Citizens.jsx'
import Services from './pages/Services.jsx'
import Grievances from './pages/Grievances.jsx'
import ComplaintTracking from './pages/ComplaintTracking.jsx'
import Escalation from './pages/Escalation.jsx'
import SLAMonitoring from './pages/SLAMonitoring.jsx'
import WelfareBudget from './pages/WelfareBudget.jsx'
import {
  CertificateManagement, PermitManagement, LicenseTracking, ApprovalWorkflow, DocumentVerification,
  demoApplications, demoCertificates, demoPermits, demoLicenses,
} from './pages/MilestoneTwo.jsx'
import { api, demoCitizens, demoGrievance, serviceCatalog } from './api.js'
import { authHeaders } from './api.js'
import { getRoles, logout } from './auth.js'

const initialForm = { fullName: '', dateOfBirth: '', gender: '', phoneNumber: '', email: '', address: '', wardNumber: '' }
const grievanceForm = { citizenId: '', citizenName: '', category: 'Water Supply', description: '', location: '', severity: 'Medium', status: 'Submitted', assignedDepartment: '', slaDeadline: '', escalationLevel: 1, resolutionDetails: '' }

function Field({ label, name, value, onChange, required, type = 'text', options, placeholder, full = false, min, max, pattern }) {
  return <label className={`form-field ${full ? 'field-full' : ''}`}><span>{label}{required && <i> *</i>}</span>
    {options ? <select required={required} name={name} value={value ?? ''} onChange={onChange}><option value="">Select {label.toLowerCase()}</option>{options.map((option) => <option key={option} value={option}>{option}</option>)}</select> :
      type === 'textarea' ? <textarea required={required} name={name} value={value ?? ''} onChange={onChange} placeholder={placeholder} rows={3} /> :
        <input required={required} min={min} max={max} pattern={pattern} type={type} name={name} value={value ?? ''} onChange={onChange} placeholder={placeholder} />}
  </label>
}

export default function App() {
  const [active, setActive] = useState('Dashboard')
  const [collapsed, setCollapsed] = useState(false)
  const [menuOpen, setMenuOpen] = useState(false)
  const [citizens, setCitizens] = useState([])
  const [grievances, setGrievances] = useState([])
  const [applications, setApplications] = useState([])
  const [services, setServices] = useState(serviceCatalog)
  const [escalations, setEscalations] = useState([])
  const [applicationsV2, setApplicationsV2] = useState([])
  const [certificates, setCertificates] = useState([])
  const [permits, setPermits] = useState([])
  const [licenses, setLicenses] = useState([])
  const [documents, setDocuments] = useState([])
  const [history, setHistory] = useState([])
  const [selectedId, setSelectedId] = useState('')
  const [modal, setModal] = useState(null)
  const [editing, setEditing] = useState(null)
  const [form, setForm] = useState(initialForm)
  const [query, setQuery] = useState('')
  const [notice, setNotice] = useState(null)
  const [offline, setOffline] = useState(false)
  const [loading, setLoading] = useState(true)

  const notify = useCallback((message, type = 'success') => {
    setNotice({ message, type })
    window.setTimeout(() => setNotice(null), 4200)
  }, [])

  useEffect(() => {
    let activeEffect = true
    async function load() {
      setLoading(true)
      const certificateListAllowed = getRoles().some((role) => ['OFFICER', 'COMMISSIONER', 'ADMIN'].includes(role))
      const results = await Promise.allSettled([
        api('/citizens'), api('/grievances'), api('/services/applications'), api('/services'), api('/escalations'),
        api('/applications'), certificateListAllowed ? api('/certificates') : Promise.resolve([]),
        api('/permits'), api('/licenses'), api('/documents?applicationId=APP-2024-1247'),
      ])
      if (!activeEffect) return
      const failed = results.some((result) => result.status === 'rejected')
      if (!failed) {
        setCitizens(results[0].value)
        setGrievances(results[1].value)
        setApplications(results[2].value)
        setServices(results[3].value)
        setEscalations(results[4].value)
        setApplicationsV2(results[5].value)
        setCertificates(results[6].value)
        setPermits(results[7].value)
        setLicenses(results[8].value)
        setDocuments(results[9].value)
        if (results[1].value[0]) setSelectedId(results[1].value[0].id)
        setOffline(false)
      } else {
        setOffline(true)
        setCitizens([])
        setGrievances([])
        setApplications([])
        setApplicationsV2([])
        setCertificates([])
        setPermits([])
        setLicenses([])
        setDocuments([])
        setServices([])
        setEscalations([])
        setNotice({ message: 'Backend unavailable. No demo records are being shown.', type: 'error' })
      }
      setLoading(false)
    }
    load()
    return () => { activeEffect = false }
  }, [])

  const currentGrievance = useMemo(() => grievances.find((item) => item.id === selectedId) || grievances[0] || null, [grievances, selectedId])
  const activeGrievance = grievances.find((item) => item.id === selectedId)
  useEffect(() => {
    if (!activeGrievance || !activeGrievance.id) { setHistory([]); return }
    api(`/grievances/${encodeURIComponent(activeGrievance.id)}/history`).then((data) => setHistory(data || [])).catch(() => setHistory([]))
  }, [activeGrievance?.id, activeGrievance?.updatedAt])

  const request = async (path, method, body, fallbackMessage, applyLocal) => {
    if (offline) {
      notify('This change could not be saved because the backend is unavailable.', 'error')
      return null
    }
    try {
      const result = await api(path, { method, body })
      applyLocal(result)
      notify(fallbackMessage)
      return result
    } catch (error) {
      if (error instanceof TypeError) {
        setOffline(true)
        applyLocal()
        notify(`${fallbackMessage} Backend connection lost; this change is session-only.`, 'warning')
      } else {
        notify(error.message || 'The request could not be completed.', 'error')
      }
      return null
    }
  }

  const openCitizen = (citizen = null) => { setEditing(citizen); setForm(citizen ? { ...citizen } : { ...initialForm }); setModal('citizen') }
  const saveCitizen = (event) => {
    event.preventDefault()
    const body = { ...form, wardNumber: Number(form.wardNumber) }
    if (editing) request(`/citizens/${encodeURIComponent(editing.id)}`, 'PUT', body, 'Citizen updated.', (result) => setCitizens((old) => old.map((c) => c.id === editing.id ? { ...c, ...(result || body), id: editing.id } : c)))
    else request('/citizens', 'POST', body, 'Citizen registered.', (result) => setCitizens((old) => [{ ...body, ...(result || {}), id: result?.id || `CTZ-${new Date().getFullYear()}-${String(Date.now()).slice(-4)}` }, ...old]))
    setModal(null)
  }
  const removeCitizen = (citizen) => {
    if (!window.confirm(`Delete the record for ${citizen.fullName}? This cannot be undone.`)) return
    request(`/citizens/${encodeURIComponent(citizen.id)}`, 'DELETE', null, 'Citizen record deleted.', () => setCitizens((old) => old.filter((c) => c.id !== citizen.id)))
  }
  const openGrievance = (grievance = null) => {
    setEditing(grievance)
    setForm(grievance ? { ...grievance } : { ...grievanceForm, citizenId: citizens[0]?.id || '', citizenName: citizens[0]?.fullName || '', slaDeadline: new Date(Date.now() + 7 * 86400000).toISOString().slice(0, 10) })
    setModal('grievance')
  }
  const saveGrievance = (event) => {
    event.preventDefault()
    const citizen = citizens.find((item) => item.id === form.citizenId)
    const body = { ...form, citizenName: citizen?.fullName || form.citizenName, ward: citizen?.wardNumber || form.ward }
    if (editing) request(`/grievances/${encodeURIComponent(editing.id)}`, 'PUT', body, 'Grievance updated.', (result) => setGrievances((old) => old.map((g) => g.id === editing.id ? { ...g, ...body, ...(result || {}), id: editing.id, updatedAt: new Date().toISOString() } : g)))
    else request('/grievances', 'POST', body, 'Grievance submitted.', (result) => setGrievances((old) => [{ ...body, ...(result || {}), id: result?.id || `GRV-${new Date().getFullYear()}-${String(Date.now()).slice(-3)}`, createdAt: new Date().toISOString() }, ...old]))
    setModal(null)
  }
  const removeGrievance = (grievance) => {
    if (!window.confirm(`Delete grievance ${grievance.id}? This cannot be undone.`)) return
    request(`/grievances/${encodeURIComponent(grievance.id)}`, 'DELETE', null, 'Grievance deleted.', () => setGrievances((old) => old.filter((g) => g.id !== grievance.id)))
  }
  const assignGrievance = (grievance) => { setEditing(grievance); setForm({ assignedDepartment: grievance.assignedDepartment || '', status: grievance.status }); setModal('assign') }
  const saveAssignment = (event) => {
    event.preventDefault()
    const body = { ...editing, ...form }
    request(`/grievances/${encodeURIComponent(editing.id)}`, 'PUT', body, 'Department assignment saved.', (result) => setGrievances((old) => old.map((g) => g.id === editing.id ? { ...g, ...body, ...(result || {}), assignedAt: new Date().toISOString(), updatedAt: new Date().toISOString() } : g)))
    setModal(null)
  }
  const closeGrievance = (grievance) => {
    if (!window.confirm(`Close grievance ${grievance.id}? The case will be marked as closed.`)) return
    const body = { ...grievance, status: 'Closed' }
    request(`/grievances/${encodeURIComponent(grievance.id)}`, 'PUT', body, 'Grievance closed.', (result) => setGrievances((old) => old.map((g) => g.id === grievance.id ? { ...g, ...body, ...(result || {}), updatedAt: new Date().toISOString() } : g)))
  }
  const registerApplication = () => { setForm({ serviceName: '', citizenId: citizens[0]?.id || '', notes: '' }); setModal('application') }
  const saveApplication = (event) => {
    event.preventDefault()
    const citizen = citizens.find((item) => item.id === form.citizenId)
    const body = { ...form, citizenName: citizen?.fullName || '', status: 'Submitted' }
    request('/services/applications', 'POST', body, 'Service application submitted.', (result) => setApplications((old) => [{ ...body, ...(result || {}), id: result?.id || `APP-${new Date().getFullYear()}-${String(Date.now()).slice(-4)}`, createdAt: new Date().toISOString() }, ...old]))
    setModal(null)
  }
  const updateApplication = (application, status) => request(`/services/applications/${encodeURIComponent(application.id)}`, 'PUT', { ...application, status }, 'Application status updated.', (result) => setApplications((old) => old.map((item) => item.id === application.id ? { ...item, status, ...(result || {}) } : item)))
  const escalate = async (grievance, reason) => {
    const result = await request(`/grievances/${encodeURIComponent(grievance.id)}/escalate`, 'POST', { reason }, 'Grievance escalated.', (result) => {
      setGrievances((old) => old.map((g) => g.id === grievance.id ? { ...g, ...(result || {}), status: result?.status || 'Escalated', escalationLevel: result?.escalationLevel || Math.min((g.escalationLevel || 1) + 1, 3), updatedAt: new Date().toISOString() } : g))
      setEscalations((old) => [{ grievanceId: grievance.id, level: result?.escalationLevel || Math.min((grievance.escalationLevel || 1) + 1, 3), reason, responsibleOfficer: 'Next-level officer', escalatedAt: new Date().toISOString() }, ...old])
    })
    if (result && !offline) api('/escalations').then(setEscalations).catch((error) => notify(error.message, 'error'))
  }
  const viewGrievance = (g) => { setEditing(g); setModal('details') }

  const approveApplication = (application) => {
    if (!window.confirm(`Approve application ${application.id}? Required documents must already be verified.`)) return
    request(`/approvals/${encodeURIComponent(application.id)}/approve`, 'POST', { remarks: 'Approved by Municipal Admin.' }, 'Application approved.', (result) =>
      setApplicationsV2((old) => old.map((item) => item.id === application.id ? { ...item, ...((result && typeof result === 'object') ? result : {}), status: 'Approved', workflowStage: 'Administrator Approval' } : item)))
  }
  const rejectApplication = (application) => {
    const remarks = window.prompt(`Reject ${application.id}. Add administrator remarks:`)
    if (!remarks) return
    request(`/approvals/${encodeURIComponent(application.id)}/reject`, 'POST', { remarks }, 'Application rejected.', (result) =>
      setApplicationsV2((old) => old.map((item) => item.id === application.id ? { ...item, ...(result || {}), status: 'Rejected', workflowStage: 'Rejected' } : item)))
  }
  const generateCertificate = (certificate) => {
    const applicationId = certificate.applicationId
    if (!applicationId) return
    request(`/certificates/generate/${encodeURIComponent(applicationId)}`, 'POST', {}, 'Certificate generated.', (result) =>
      setCertificates((old) => old.map((item) => item.applicationId === applicationId ? { ...item, ...(result || {}) } : item)))
  }
  const downloadCertificate = async (certificate) => {
    if (offline) {
      window.alert(`Demo certificate ${certificate.certificateNumber} is available for preview. Connect the backend to download the generated PDF.`)
      return
    }
    try {
      const response = await fetch(`${import.meta.env.VITE_API_URL || 'http://localhost:8080/api'}/certificates/download/${certificate.id}`, {
        headers: await authHeaders(),
      })
      if (!response.ok) throw new Error('The certificate PDF could not be downloaded.')
      const blob = await response.blob()
      const url = URL.createObjectURL(blob)
      const anchor = document.createElement('a')
      anchor.href = url
      anchor.download = `${certificate.certificateNumber}.pdf`
      anchor.click()
      URL.revokeObjectURL(url)
    } catch (error) { notify(error.message, 'error') }
  }
  const openPermit = () => {
    setEditing(null)
    setForm({ applicationId: applicationsV2[0]?.id || '', permitType: 'Building Permit', businessName: '', status: 'Submitted', expiryDate: '' })
    setModal('permit')
  }
  const savePermitRecord = (event) => {
    event.preventDefault()
    const body = { ...form, expiryDate: form.expiryDate || null }
    request('/permits', 'POST', body, 'Permit application submitted.', (result) =>
      setPermits((old) => [{ ...body, ...(result || {}), permitNumber: result?.permitNumber || `PMT-${new Date().getFullYear()}-${String(Date.now()).slice(-4)}` }, ...old]))
    setModal(null)
  }
  const approvePermit = (permit) => {
    request(`/permits/${permit.id}/approve`, 'POST', {}, 'Permit approved.', (result) =>
      setPermits((old) => old.map((item) => item.id === permit.id ? { ...item, ...(result || {}) } : item)))
  }
  const renewPermit = (permit) => {
    if (!permit.id) return
    request(`/permits/${permit.id}/renew`, 'PUT', {}, 'Permit renewed.', (result) =>
      setPermits((old) => old.map((item) => item.id === permit.id ? { ...item, ...(result || {}), status: 'Approved' } : item)))
  }
  const openLicense = () => {
    setEditing(null)
    setForm({ businessName: '', ownerCitizenId: citizens[0]?.id || '', licenseType: 'Trade License', issueDate: new Date().toISOString().slice(0, 10), expiryDate: '', status: 'Pending' })
    setModal('license')
  }
  const saveLicense = (event) => {
    event.preventDefault()
    const body = { ...form, expiryDate: form.expiryDate || null, issueDate: form.issueDate || null }
    request('/licenses', 'POST', body, 'License registered.', (result) =>
      setLicenses((old) => [{ ...body, ...(result || {}), owner: citizens.find((c) => c.id === form.ownerCitizenId)?.fullName || 'Registered owner' }, ...old]))
    setModal(null)
  }
  const renewLicense = (license) => {
    request(`/licenses/${license.id}/renew`, 'PUT', {}, 'License renewed.', (result) =>
      setLicenses((old) => old.map((item) => item.id === license.id ? { ...item, ...(result || {}), status: 'Active' } : item)))
  }
  const verifyDocument = (document) => {
    request(`/documents/${document.id}/verify`, 'PUT', {}, 'Document verified.', (result) =>
      setDocuments((old) => old.map((item) => item.id === document.id ? { ...item, ...(result || {}), status: 'Verified' } : item)))
  }
  const rejectDocument = (document) => {
    const reason = window.prompt(`Reject ${document.documentType}. Enter a rejection reason:`)
    if (!reason) return
    request(`/documents/${document.id}/reject`, 'PUT', { reason }, 'Document rejected.', (result) =>
      setDocuments((old) => old.map((item) => item.id === document.id ? { ...item, ...(result || {}), status: 'Rejected', rejectionReason: reason } : item)))
  }
  const openDocumentUpload = (applicationId) => {
    setForm({ applicationId: applicationId || applicationsV2[0]?.id || '', documentType: 'Aadhaar Card', file: null })
    setModal('document')
  }
  const saveDocumentUpload = async (event) => {
    event.preventDefault()
    const fileInput = event.currentTarget.elements.file
    const file = fileInput?.files?.[0]
    if (!file) { notify('Choose a PDF, JPEG or PNG file.', 'error'); return }
    if (file.size > 5 * 1024 * 1024) { notify('Document size must not exceed 5 MB.', 'error'); return }
    if (!['application/pdf', 'image/jpeg', 'image/png'].includes(file.type)) { notify('Only PDF, JPEG and PNG files are allowed.', 'error'); return }
    if (offline) {
      notify('Document upload requires an available backend connection.', 'error')
    } else {
      const body = new FormData()
      body.append('applicationId', form.applicationId)
      body.append('documentType', form.documentType)
      body.append('file', file)
      try {
        const response = await fetch(`${import.meta.env.VITE_API_URL || 'http://localhost:8080/api'}/documents/upload`, {
          method: 'POST',
          body,
          headers: await authHeaders(),
        })
        if (!response.ok) throw new Error(await response.text())
        const result = await response.json()
        setDocuments((old) => [result, ...old])
        notify('Document uploaded.')
      } catch (error) { notify(error.message || 'Document upload failed.', 'error'); return }
    }
    setModal(null)
  }

  const renderPage = () => {
    if (active === 'Citizens') return <Citizens citizens={citizens} onAdd={() => openCitizen()} onEdit={openCitizen} onDelete={removeCitizen} query={query} onQuery={setQuery} />
    if (active === 'Services') return <Services services={services} applications={applications} onRegister={registerApplication} onUpdate={updateApplication} />
    if (active === 'Grievances') return <Grievances grievances={grievances} onAdd={() => openGrievance()} onEdit={openGrievance} onDelete={removeGrievance} onView={viewGrievance} onAssign={assignGrievance} query={query} onQuery={setQuery} />
    if (active === 'Complaint Tracking') return <ComplaintTracking grievances={grievances} onSelect={setSelectedId} selectedId={selectedId} history={history} />
    if (active === 'Escalation Workflow') return <Escalation grievances={grievances} escalations={escalations} onEscalate={escalate} />
    if (active === 'SLA Monitoring') return <SLAMonitoring grievances={grievances} />
    if (active === 'Welfare & Budget') return <WelfareBudget />
    if (active === 'Permits') return <PermitManagement permits={permits} applications={applicationsV2} onCreate={() => openPermit()} onApprove={approvePermit} onRenew={renewPermit} onView={(item) => { setEditing(item); setModal('permit-details') }} />
    if (active === 'Certificate Management') return <CertificateManagement certificates={certificates} onView={(item) => { setEditing(item); setModal('certificate-details') }} onGenerate={generateCertificate} onDownload={downloadCertificate} />
    if (active === 'License Tracking') return <LicenseTracking licenses={licenses} onCreate={() => openLicense()} onRenew={renewLicense} onView={(item) => { setEditing(item); setModal('license-details') }} />
    if (active === 'Approval Workflow') return <ApprovalWorkflow applications={applicationsV2} onView={(item) => { setEditing(item); setModal('application-details') }} onApprove={approveApplication} onReject={rejectApplication} />
    if (active === 'Document Verification') return <DocumentVerification applications={applicationsV2} documents={documents} onVerify={verifyDocument} onReject={rejectDocument} onUpload={openDocumentUpload} />
    return <Dashboard grievance={currentGrievance} grievances={grievances} citizens={citizens} onNavigate={setActive} onView={() => viewGrievance(currentGrievance)} onAssign={() => assignGrievance(currentGrievance)} onClose={() => closeGrievance(currentGrievance)} onAddGrievance={() => openGrievance()} onAddCitizen={() => openCitizen()} />
  }

  const globalQuery = (value) => {
    setQuery(value)
    if (value) setActive('Citizens')
  }

  return <div className="app-shell">
    <Sidebar active={active} onNavigate={(page) => { setActive(page); setQuery('') }} collapsed={collapsed} onCollapse={() => setCollapsed((v) => !v)} open={menuOpen} onClose={() => setMenuOpen(false)} />
    <div className={`main-shell ${collapsed ? 'main-wide' : ''}`}><Header onMenu={() => setMenuOpen(true)} onSearch={globalQuery} onLogout={logout} />
      <main className="main-content"><div className="page-context"><span>Operations</span><ChevronRight size={13} /><strong>{active}</strong></div>
        {loading && <div className="offline-banner"><AlertCircle size={16} /><span><strong>Loading</strong> — connecting to the CivicPulse API.</span></div>}
        {offline && <div className="offline-banner"><AlertCircle size={16} /><span><strong>Demo mode</strong> — API is not connected. Sample and edited records are held in memory only, not saved to the database.</span><button onClick={() => window.location.reload()}>Retry connection</button></div>}
        {renderPage()}
        <footer className="app-footer"><span>© 2026 CivicPulse Nexus</span><span>Built for better civic experiences <span className="footer-heart">♥</span></span><span>Milestones 1–3 · Citizen Services, Welfare &amp; Budget Operations</span></footer>
      </main>
    </div>
    {modal === 'citizen' && <Modal title={editing ? 'Edit citizen' : 'Register a citizen'} subtitle={editing ? `Update resident details for ${editing.id}` : 'Create a new resident record in the municipal directory.'} onClose={() => setModal(null)} onSubmit={saveCitizen} submitLabel={editing ? 'Save changes' : 'Register citizen'}>
      {!editing && <div className="generated-id"><span>GENERATED CITIZEN ID</span><strong>Assigned on save</strong></div>}
      <div className="form-grid"><Field label="Full name" name="fullName" value={form.fullName} onChange={(e) => setForm({ ...form, fullName: e.target.value })} required placeholder="e.g. Asha Sharma" /><Field label="Date of birth" name="dateOfBirth" type="date" value={form.dateOfBirth} onChange={(e) => setForm({ ...form, dateOfBirth: e.target.value })} max={new Date().toISOString().slice(0, 10)} /><Field label="Gender" name="gender" value={form.gender} onChange={(e) => setForm({ ...form, gender: e.target.value })} options={['Female', 'Male', 'Non-binary', 'Prefer not to say']} /><Field label="Phone number" name="phoneNumber" value={form.phoneNumber} onChange={(e) => setForm({ ...form, phoneNumber: e.target.value })} required type="tel" pattern="[0-9+() .-]{8,20}" placeholder="+91 98765 43210" /><Field label="Email address" name="email" type="email" value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} required placeholder="resident@example.com" /><Field label="Ward number" name="wardNumber" type="number" min="1" value={form.wardNumber} onChange={(e) => setForm({ ...form, wardNumber: e.target.value })} required placeholder="e.g. 12" /><Field label="Residential address" name="address" type="textarea" full value={form.address} onChange={(e) => setForm({ ...form, address: e.target.value })} required placeholder="House number, street, locality..." /></div>
    </Modal>}
    {modal === 'grievance' && <Modal title={editing ? 'Edit grievance' : 'Register grievance'} subtitle="Record the issue and route it to the right municipal team." onClose={() => setModal(null)} onSubmit={saveGrievance} submitLabel={editing ? 'Save changes' : 'Submit grievance'} wide>
      <div className="form-grid"><Field label="Citizen" name="citizenId" value={form.citizenId} onChange={(e) => { const citizen = citizens.find((c) => c.id === e.target.value); setForm({ ...form, citizenId: e.target.value, citizenName: citizen?.fullName || '' }) }} options={citizens.map((c) => c.id)} required /><Field label="Category" name="category" value={form.category} onChange={(e) => setForm({ ...form, category: e.target.value })} options={['Water Supply', 'Electricity', 'Roads', 'Sanitation', 'Drainage', 'Public Safety']} required /><Field label="Severity" name="severity" value={form.severity} onChange={(e) => setForm({ ...form, severity: e.target.value })} options={['Low', 'Medium', 'High', 'Critical']} required /><Field label="Status" name="status" value={form.status} onChange={(e) => setForm({ ...form, status: e.target.value })} options={['Submitted', 'In Progress', 'Escalated', 'Resolved', 'Closed']} required /><Field label="Location" name="location" value={form.location} onChange={(e) => setForm({ ...form, location: e.target.value })} required placeholder="Street, sector or landmark" /><Field label="Assigned department" name="assignedDepartment" value={form.assignedDepartment} onChange={(e) => setForm({ ...form, assignedDepartment: e.target.value })} options={['Water Dept', 'Electricity Dept', 'Roads & Infrastructure', 'Sanitation Dept', 'Drainage Dept', 'Public Safety Dept']} /><Field label="SLA deadline" name="slaDeadline" type="date" value={form.slaDeadline} onChange={(e) => setForm({ ...form, slaDeadline: e.target.value })} required /><Field label="Escalation level" name="escalationLevel" type="number" min="1" max="3" value={form.escalationLevel} onChange={(e) => setForm({ ...form, escalationLevel: Number(e.target.value) })} /><Field label="Description" name="description" type="textarea" full value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} required placeholder="Describe the issue reported by the citizen..." /><Field label="Resolution details" name="resolutionDetails" type="textarea" full value={form.resolutionDetails} onChange={(e) => setForm({ ...form, resolutionDetails: e.target.value })} placeholder="Add resolution progress or outcome..." /></div>
    </Modal>}
    {modal === 'assign' && <Modal title="Assign department" subtitle={`Set ownership and update the status for ${editing?.id}.`} onClose={() => setModal(null)} onSubmit={saveAssignment} submitLabel="Save assignment"><div className="form-grid"><Field label="Department" name="assignedDepartment" value={form.assignedDepartment} onChange={(e) => setForm({ ...form, assignedDepartment: e.target.value })} options={['Water Dept', 'Electricity Dept', 'Roads & Infrastructure', 'Sanitation Dept', 'Drainage Dept', 'Public Safety Dept']} required /><Field label="Status" name="status" value={form.status} onChange={(e) => setForm({ ...form, status: e.target.value })} options={['Submitted', 'In Progress', 'Escalated', 'Resolved', 'Closed']} required /></div></Modal>}
    {modal === 'application' && <Modal title="New service application" subtitle="Submit a request for a municipal citizen service." onClose={() => setModal(null)} onSubmit={saveApplication}><div className="form-grid"><Field label="Service" name="serviceName" value={form.serviceName} onChange={(e) => setForm({ ...form, serviceName: e.target.value })} options={serviceCatalog.map((s) => s.name)} required /><Field label="Citizen" name="citizenId" value={form.citizenId} onChange={(e) => setForm({ ...form, citizenId: e.target.value })} options={citizens.map((c) => c.id)} required /><Field label="Notes for processing" name="notes" type="textarea" full value={form.notes} onChange={(e) => setForm({ ...form, notes: e.target.value })} placeholder="Add any relevant details..." /></div></Modal>}
    {modal === 'details' && editing && <Modal title="Grievance details" subtitle={`${editing.id} · ${editing.sample ? 'Demonstration record' : 'Citizen-submitted case'}`} onClose={() => setModal(null)}><div className="detail-grid"><div><small>CITIZEN</small><strong>{editing.citizenName}</strong><span>{editing.citizenId} · Ward {editing.ward || '—'}</span></div><div><small>CATEGORY &amp; PRIORITY</small><strong>{editing.category} · {editing.severity}</strong><span>{editing.status}</span></div><div><small>LOCATION</small><strong>{editing.location}</strong><span>Department: {editing.assignedDepartment || 'Unassigned'}</span></div><div><small>SLA DEADLINE</small><strong>{editing.slaDeadline ? new Date(editing.slaDeadline).toLocaleDateString() : 'Not set'}</strong><span>Escalation level {editing.escalationLevel || 1}</span></div><div className="detail-full"><small>DESCRIPTION</small><p>{editing.description}</p></div><div className="detail-full"><small>RESOLUTION UPDATE</small><p>{editing.resolutionDetails || 'No resolution details yet.'}</p></div></div><div className="modal-footer details-actions"><button className="button button-outline" onClick={() => assignGrievance(editing)}>Assign department</button><button className="button button-primary" onClick={() => { setModal(null); closeGrievance(editing) }}><Check size={15} /> Close case</button></div></Modal>}
    {modal === 'permit' && <Modal title="Register permit" subtitle="Create a permit application linked to a citizen application." onClose={() => setModal(null)} onSubmit={savePermitRecord} submitLabel="Submit permit"><div className="form-grid"><Field label="Application" name="applicationId" value={form.applicationId} onChange={(e) => setForm({ ...form, applicationId: e.target.value })} options={applicationsV2.map((item) => item.id)} required /><Field label="Permit type" name="permitType" value={form.permitType} onChange={(e) => setForm({ ...form, permitType: e.target.value })} options={['Building Permit','Trade Permit','Business Establishment Permit','Road Occupancy Permit','Event Permit']} required /><Field label="Business name" name="businessName" value={form.businessName} onChange={(e) => setForm({ ...form, businessName: e.target.value })} placeholder="Optional business name" /><Field label="Status" name="status" value={form.status} onChange={(e) => setForm({ ...form, status: e.target.value })} options={['Draft','Submitted','Under Verification','Pending Approval','Approved','Rejected','Renewal Required']} /><Field label="Expiry date" name="expiryDate" type="date" value={form.expiryDate} onChange={(e) => setForm({ ...form, expiryDate: e.target.value })} /></div></Modal>}
    {modal === 'license' && <Modal title="Register trade license" subtitle="Link the license to a citizen-owned business." onClose={() => setModal(null)} onSubmit={saveLicense} submitLabel="Register license"><div className="form-grid"><Field label="Business name" name="businessName" value={form.businessName} onChange={(e) => setForm({ ...form, businessName: e.target.value })} required placeholder="Registered business name" /><Field label="Owner citizen" name="ownerCitizenId" value={form.ownerCitizenId} onChange={(e) => setForm({ ...form, ownerCitizenId: e.target.value })} options={citizens.map((item) => item.id)} required /><Field label="License type" name="licenseType" value={form.licenseType} onChange={(e) => setForm({ ...form, licenseType: e.target.value })} options={['Trade License','Food Establishment License','Commercial Establishment License']} required /><Field label="Status" name="status" value={form.status} onChange={(e) => setForm({ ...form, status: e.target.value })} options={['Pending','Active','Expiring Soon','Expired','Renewal Pending','Suspended']} /><Field label="Issue date" name="issueDate" type="date" value={form.issueDate} onChange={(e) => setForm({ ...form, issueDate: e.target.value })} /><Field label="Expiry date" name="expiryDate" type="date" value={form.expiryDate} onChange={(e) => setForm({ ...form, expiryDate: e.target.value })} /></div></Modal>}
    {modal === 'document' && <Modal title="Upload supporting document" subtitle={`Application ${form.applicationId}`} onClose={() => setModal(null)} onSubmit={saveDocumentUpload} submitLabel="Upload document"><div className="form-grid"><Field label="Document type" name="documentType" value={form.documentType} onChange={(e) => setForm({ ...form, documentType: e.target.value })} options={['Aadhaar Card','Hospital Record','Birth Record','Death Record','Income Proof','Address Proof','Property Documents','Business Registration Documents','Other Supporting Documents']} required /><label className="form-field field-full"><span>Document file *</span><input name="file" type="file" accept=".pdf,.jpg,.jpeg,.png,application/pdf,image/jpeg,image/png" required /></label><p className="field-full upload-hint">PDF, JPEG or PNG only · Maximum 5 MB</p></div></Modal>}
    {modal === 'certificate-details' && editing && <Modal title="Certificate preview" subtitle={`${editing.certificateNumber} · ${editing.sample ? 'Demonstration certificate' : 'Generated record'}`} onClose={() => setModal(null)}><div className="detail-grid"><div><small>CERTIFICATE ID</small><strong>{editing.certificateNumber}</strong></div><div><small>STATUS</small><strong>{editing.digitalSignature ? 'Signed & Approved' : 'Generated'}</strong></div><div><small>APPLICANT</small><strong>{editing.applicantName}</strong></div><div><small>SUBJECT</small><strong>{editing.childName || 'Certificate holder'}</strong></div><div><small>ISSUE DATE</small><strong>{editing.issueDate ? new Date(editing.issueDate).toLocaleDateString() : 'Not issued'}</strong></div><div><small>VERIFICATION CODE</small><strong>{editing.verificationCode || 'Pending'}</strong></div><div className="detail-full"><small>DIGITAL SIGNATURE</small><p>{editing.digitalSignature || 'Signature pending'}</p></div></div><div className="modal-footer details-actions"><button className="button button-primary" onClick={() => downloadCertificate(editing)}><Download size={15} /> Download certificate</button></div></Modal>}
    {modal === 'application-details' && editing && <Modal title="Application details" subtitle={`${editing.id} · ${editing.sample ? 'Demonstration record' : 'Citizen application'}`} onClose={() => setModal(null)}><div className="detail-grid"><div><small>APPLICANT</small><strong>{editing.applicantName}</strong></div><div><small>SERVICE</small><strong>{editing.serviceType}</strong></div><div><small>CURRENT STAGE</small><strong>{editing.workflowStage}</strong></div><div><small>STATUS</small><strong>{editing.status}</strong></div><div><small>APPLICATION DATE</small><strong>{editing.applicationDate ? new Date(editing.applicationDate).toLocaleDateString() : 'Not set'}</strong></div><div><small>DEPARTMENT</small><strong>{editing.department || 'Unassigned'}</strong></div><div className="detail-full"><small>DESCRIPTION</small><p>{editing.description || 'No application description provided.'}</p></div></div></Modal>}
    {modal === 'permit-details' && editing && <Modal title="Permit details" subtitle={`${editing.permitNumber}`} onClose={() => setModal(null)}><div className="detail-grid"><div><small>PERMIT TYPE</small><strong>{editing.permitType}</strong></div><div><small>STATUS</small><strong>{editing.status}</strong></div><div><small>BUSINESS / APPLICANT</small><strong>{editing.businessName || editing.applicantName || 'Not specified'}</strong></div><div><small>VALID UNTIL</small><strong>{editing.expiryDate ? new Date(editing.expiryDate).toLocaleDateString() : 'Not set'}</strong></div></div></Modal>}
    {modal === 'license-details' && editing && <Modal title="License details" subtitle={`${editing.licenseNumber}`} onClose={() => setModal(null)}><div className="detail-grid"><div><small>BUSINESS</small><strong>{editing.businessName}</strong></div><div><small>OWNER</small><strong>{editing.owner}</strong></div><div><small>LICENSE TYPE</small><strong>{editing.licenseType}</strong></div><div><small>STATUS</small><strong>{editing.status}</strong></div><div><small>ISSUE DATE</small><strong>{editing.issueDate ? new Date(editing.issueDate).toLocaleDateString() : 'Not set'}</strong></div><div><small>EXPIRY DATE</small><strong>{editing.expiryDate ? new Date(editing.expiryDate).toLocaleDateString() : 'Not set'}</strong></div></div></Modal>}
    {notice && <div className={`toast toast-${notice.type}`} role="status">{notice.type === 'error' || notice.type === 'warning' ? <AlertCircle size={17} /> : <Check size={17} />}<span>{notice.message}</span><button onClick={() => setNotice(null)} aria-label="Dismiss notification"><X size={15} /></button></div>}
  </div>
}
