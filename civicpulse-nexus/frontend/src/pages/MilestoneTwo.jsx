import { useMemo, useState } from 'react'
import { BadgeCheck, Building2, Download, Eye, FileCheck2, FolderCheck, Gavel, ScrollText, Search, ShieldCheck, Upload, XCircle } from 'lucide-react'
import { api } from '../api.js'

export const demoApplications = [{
  id: 'APP-2024-1247', applicantName: 'Priya Sharma', citizenId: 'CTZ-2026-1001',
  serviceType: 'Birth Certificate', applicationDate: '2026-05-15', department: 'Municipal Registry',
  status: 'Approved', workflowStage: 'Certificate/Permit Generation', childName: 'Aarav',
  childDateOfBirth: '2026-05-15', sample: true,
}]

export const demoCertificates = [{
  id: 1, applicationId: 'APP-2024-1247', certificateNumber: 'BC-2024-1247',
  certificateType: 'Birth Certificate', applicantName: 'Priya Sharma', childName: 'Aarav',
  childDateOfBirth: '2026-05-15', issueDate: '2026-06-15',
  issuingAuthority: 'Municipal Corporation Administration', digitalSignature: 'Signed',
  verificationCode: 'CPN-BC1247-2026', sample: true,
}]

export const demoPermits = [
  { id: 1, permitNumber: 'PMT-2026-3001', permitType: 'Building Permit', businessName: 'Civic Retail 1', applicantName: 'Anita Verma', status: 'Approved', expiryDate: '2027-06-01', sample: true },
  { id: 2, permitNumber: 'PMT-2026-3002', permitType: 'Trade Permit', businessName: 'Civic Retail 2', status: 'Submitted', sample: true },
]

export const demoLicenses = [
  { id: 1, licenseNumber: 'LIC-2026-4001', businessName: 'Sharma Enterprises 1', owner: 'Priya Sharma', licenseType: 'Trade License', issueDate: '2026-01-01', expiryDate: '2027-01-01', status: 'Active', sample: true },
  { id: 2, licenseNumber: 'LIC-2026-4003', businessName: 'Sharma Enterprises 3', owner: 'Priya Sharma', licenseType: 'Trade License', issueDate: '2026-03-01', expiryDate: '2027-03-01', status: 'Expiring Soon', sample: true },
]

function Toolbar({ title, subtitle, query, setQuery, action, actionLabel }) {
  return <div className="table-toolbar"><div><h2>{title}</h2><p>{subtitle}</p></div><div className="toolbar-controls"><label className="table-search"><Search size={15} /><input value={query} onChange={(e) => setQuery(e.target.value)} placeholder="Search records..." /></label>{action && <button className="button button-primary" onClick={action}>{actionLabel}</button>}</div></div>
}

function Status({ value }) {
  const tone = ['Approved','Active','Completed','Verified','Generated'].includes(value) ? 'badge-green' :
    ['Rejected','Expired','Suspended'].includes(value) ? 'badge-red' : 'badge-blue'
  return <span className={`badge ${tone}`}>{value}</span>
}

export function CertificateManagement({ certificates, onView, onGenerate, onDownload }) {
  const [query, setQuery] = useState('')
  const rows = certificates.filter((item) => `${item.certificateNumber} ${item.applicantName} ${item.certificateType}`.toLowerCase().includes(query.toLowerCase()))
  return <div className="page-enter"><div className="page-title-row"><div><div className="eyebrow">DOCUMENT ISSUANCE</div><h1>Certificate management</h1><p>Verify, approve and generate municipal certificates.</p></div></div>
    <section className="panel table-panel"><Toolbar title="Certificates" subtitle={`${rows.length} records in view`} query={query} setQuery={setQuery} /><div className="table-scroll"><table><thead><tr><th>CERTIFICATE</th><th>APPLICANT</th><th>CHILD / SUBJECT</th><th>ISSUE DATE</th><th>STATUS</th><th>ACTIONS</th></tr></thead><tbody>{rows.map((item) => <tr key={item.id || item.certificateNumber}><td><strong>{item.certificateNumber}</strong><small className="sub-cell">{item.certificateType} {item.sample && <i className="demo-tag">DEMO</i>}</small></td><td>{item.applicantName}</td><td>{item.childName || '—'}</td><td>{item.issueDate ? new Date(item.issueDate).toLocaleDateString() : '—'}</td><td><Status value={item.digitalSignature ? 'Approved' : 'Generated'} /></td><td><div className="row-actions"><button className="icon-button" title="View" onClick={() => onView(item)}><Eye size={15} /></button><button className="icon-button" title="Download PDF" onClick={() => onDownload(item)}><Download size={15} /></button></div></td></tr>)}</tbody></table></div></section>
  </div>
}

export function PermitManagement({ permits, applications, onCreate, onApprove, onRenew, onView }) {
  const [query, setQuery] = useState('')
  const rows = permits.filter((item) => `${item.permitNumber} ${item.permitType} ${item.applicantName || ''} ${item.businessName || ''}`.toLowerCase().includes(query.toLowerCase()))
  return <div className="page-enter"><div className="page-title-row"><div><div className="eyebrow">LAND & BUSINESS SERVICES</div><h1>Permit management</h1><p>Register, verify and renew municipal permits.</p></div><button className="button button-primary" onClick={onCreate}><Building2 size={16} /> New permit</button></div>
    <section className="panel table-panel"><Toolbar title="Permit register" subtitle={`${rows.length} permits in view`} query={query} setQuery={setQuery} /><div className="table-scroll"><table><thead><tr><th>PERMIT</th><th>CATEGORY</th><th>APPLICANT / BUSINESS</th><th>VALID UNTIL</th><th>STATUS</th><th>ACTIONS</th></tr></thead><tbody>{rows.map((item) => <tr key={item.id || item.permitNumber}><td><strong>{item.permitNumber}</strong><small className="sub-cell">{item.applicationId || 'Stand-alone record'} {item.sample && <i className="demo-tag">DEMO</i>}</small></td><td>{item.permitType}</td><td>{item.applicantName || item.businessName || '—'}</td><td>{item.expiryDate ? new Date(item.expiryDate).toLocaleDateString() : '—'}</td><td><Status value={item.status} /></td><td><div className="row-actions"><button className="icon-button" title="View" onClick={() => onView(item)}><Eye size={15} /></button>{item.status !== 'Approved' && <button className="icon-button" title="Approve permit" onClick={() => onApprove(item)}><BadgeCheck size={15} /></button>}<button className="icon-button" title="Renew permit" onClick={() => onRenew(item)}><ShieldCheck size={15} /></button></div></td></tr>)}</tbody></table></div></section>
  </div>
}

export function LicenseTracking({ licenses, onRenew, onCreate, onView }) {
  const [query, setQuery] = useState('')
  const rows = licenses.filter((item) => `${item.licenseNumber} ${item.businessName} ${item.owner}`.toLowerCase().includes(query.toLowerCase()))
  return <div className="page-enter"><div className="page-title-row"><div><div className="eyebrow">BUSINESS COMPLIANCE</div><h1>License tracking</h1><p>Monitor municipal trade license validity and renewals.</p></div><button className="button button-primary" onClick={onCreate}><ScrollText size={16} /> Register license</button></div>
    <div className="mini-stats"><div><ScrollText size={17} /><span><strong>{licenses.length}</strong><small>Licensed businesses</small></span></div><div><span className="status-dot dot-green" /><span><strong>{licenses.filter((l) => l.status === 'Active').length}</strong><small>Active licenses</small></span></div><div><span className="status-dot dot-blue" /><span><strong>{licenses.filter((l) => l.status === 'Expiring Soon').length}</strong><small>Expiring soon</small></span></div></div>
    <section className="panel table-panel"><Toolbar title="License register" subtitle={`${rows.length} records in view`} query={query} setQuery={setQuery} /><div className="table-scroll"><table><thead><tr><th>LICENSE</th><th>BUSINESS</th><th>OWNER</th><th>ISSUE DATE</th><th>EXPIRY</th><th>STATUS</th><th>ACTIONS</th></tr></thead><tbody>{rows.map((item) => <tr key={item.id || item.licenseNumber}><td><strong>{item.licenseNumber}</strong><small className="sub-cell">{item.licenseType} {item.sample && <i className="demo-tag">DEMO</i>}</small></td><td>{item.businessName}</td><td>{item.owner}</td><td>{item.issueDate ? new Date(item.issueDate).toLocaleDateString() : '—'}</td><td>{item.expiryDate ? new Date(item.expiryDate).toLocaleDateString() : '—'}</td><td><Status value={item.status} /></td><td><div className="row-actions"><button className="icon-button" title="View" onClick={() => onView(item)}><Eye size={15} /></button><button className="icon-button" title="Renew license" onClick={() => onRenew(item)}><ShieldCheck size={15} /></button></div></td></tr>)}</tbody></table></div></section>
  </div>
}

export function ApprovalWorkflow({ applications, onView, onApprove, onReject }) {
  const [query, setQuery] = useState('')
  const rows = applications.filter((item) => `${item.id} ${item.applicantName} ${item.serviceType}`.toLowerCase().includes(query.toLowerCase()))
  return <div className="page-enter"><div className="page-title-row"><div><div className="eyebrow">CONTROLLED DECISION FLOW</div><h1>Approval workflow</h1><p>Review applications through a timestamped approval process.</p></div></div>
    <div className="workflow-strip workflow-admin"><div className="workflow-step step-done"><span>1</span><small>Submitted</small></div><div className="workflow-step step-done"><span>2</span><small>Initial review</small></div><div className="workflow-step step-active"><span>3</span><small>Document verification</small></div><div className="workflow-step"><span>4</span><small>Department review</small></div><div className="workflow-step"><span>5</span><small>Administrator approval</small></div><div className="workflow-step"><span>6</span><small>Generation</small></div><div className="workflow-step"><span>7</span><small>Completed</small></div></div>
    <section className="panel table-panel"><Toolbar title="Application decisions" subtitle={`${rows.length} applications in view`} query={query} setQuery={setQuery} /><div className="table-scroll"><table><thead><tr><th>APPLICATION</th><th>APPLICANT</th><th>SERVICE</th><th>STAGE</th><th>STATUS</th><th>ACTIONS</th></tr></thead><tbody>{rows.map((item) => <tr key={item.id}><td><strong>{item.id}</strong>{item.sample && <i className="demo-tag">DEMO</i>}</td><td>{item.applicantName}</td><td>{item.serviceType}</td><td>{item.workflowStage}</td><td><Status value={item.status} /></td><td><div className="row-actions"><button className="icon-button" title="View application" onClick={() => onView(item)}><Eye size={15} /></button>{item.status !== 'Approved' && item.status !== 'Rejected' && item.status !== 'Completed' && <><button className="icon-button" title="Approve" onClick={() => onApprove(item)}><BadgeCheck size={15} /></button><button className="icon-button danger-hover" title="Reject" onClick={() => onReject(item)}><XCircle size={15} /></button></>}</div></td></tr>)}</tbody></table></div></section>
  </div>
}

export function DocumentVerification({ applications, documents, onVerify, onReject, onUpload }) {
  const [applicationId, setApplicationId] = useState(applications[0]?.id || '')
  const [query, setQuery] = useState('')
  const rows = documents.filter((item) => (!applicationId || item.applicationId === applicationId) && `${item.documentType} ${item.fileName || ''}`.toLowerCase().includes(query.toLowerCase()))
  return <div className="page-enter"><div className="page-title-row"><div><div className="eyebrow">MANDATORY CHECKS</div><h1>Document verification</h1><p>Validate supporting evidence before final approval.</p></div></div>
    <div className="tracking-layout document-layout"><section className="panel table-panel"><Toolbar title="Applications" subtitle="Select an application" query={query} setQuery={setQuery} /><div className="case-list document-case-list">{applications.filter((a) => `${a.id} ${a.applicantName}`.toLowerCase().includes(query.toLowerCase())).map((app) => <button key={app.id} className={`case-option ${app.id === applicationId ? 'chosen' : ''}`} onClick={() => setApplicationId(app.id)}><span className="case-status-mark mark-blue" /><span><strong>{app.applicantName}</strong><small>{app.id} · {app.serviceType}</small></span></button>)}</div></section>
      <section className="panel table-panel"><div className="table-toolbar"><div><h2>Supporting documents</h2><p>{applicationId || 'No application selected'}</p></div><button className="button button-outline" onClick={() => onUpload(applicationId)} disabled={!applicationId}><Upload size={15} /> Upload document</button></div><div className="table-scroll"><table><thead><tr><th>DOCUMENT</th><th>FILE</th><th>STATUS</th><th>ACTIONS</th></tr></thead><tbody>{rows.map((item) => <tr key={item.id}><td><strong>{item.documentType}</strong></td><td>{item.fileName || 'Not uploaded'}</td><td><Status value={item.status} /></td><td><div className="row-actions">{item.status !== 'Verified' && <button className="icon-button" title="Verify" onClick={() => onVerify(item)}><FileCheck2 size={15} /></button>}{item.status !== 'Rejected' && <button className="icon-button danger-hover" title="Reject" onClick={() => onReject(item)}><XCircle size={15} /></button>}</div></td></tr>)}</tbody></table></div>{!rows.length && <div className="empty-history">No document records found for this application.</div>}</section></div>
  </div>
}
