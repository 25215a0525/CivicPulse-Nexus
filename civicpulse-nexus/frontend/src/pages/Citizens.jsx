import { Search, Plus, Pencil, Trash2, UsersRound, SlidersHorizontal, Mail, Phone } from 'lucide-react'
import { useMemo, useState } from 'react'

export default function Citizens({ citizens, onAdd, onEdit, onDelete, query, onQuery }) {
  const [ward, setWard] = useState('All wards')
  const filtered = useMemo(() => citizens.filter((c) => `${c.id} ${c.fullName} ${c.phoneNumber} ${c.email}`.toLowerCase().includes(query.toLowerCase()) && (ward === 'All wards' || String(c.wardNumber) === ward)), [citizens, query, ward])
  const wards = [...new Set(citizens.map((c) => String(c.wardNumber)))].sort((a, b) => Number(a) - Number(b))
  return <div className="page-enter">
    <div className="page-title-row"><div><div className="eyebrow">CITIZEN DIRECTORY</div><h1>Citizens</h1><p>One trusted record for every resident in your community.</p></div><button className="button button-primary" onClick={onAdd}><Plus size={16} /> Register citizen</button></div>
    <div className="mini-stats"><div><UsersRound size={17} /><span><strong>{citizens.length}</strong><small>Resident records</small></span></div><div><span className="mini-accent"><i /></span><span><strong>{wards.length}</strong><small>Wards represented</small></span></div><div><span className="mini-demo">DEMO</span><span><strong>{citizens.filter((c) => c.sample).length}</strong><small>Sample records</small></span></div></div>
    <section className="panel table-panel"><div className="table-toolbar"><div><h2>Resident records</h2><p>{filtered.length} results shown</p></div><div className="toolbar-controls"><label className="table-search"><Search size={15} /><input placeholder="Search residents..." value={query} onChange={(e) => onQuery(e.target.value)} /></label><label className="filter-select"><SlidersHorizontal size={14} /><select value={ward} onChange={(e) => setWard(e.target.value)}><option>All wards</option>{wards.map((w) => <option key={w} value={w}>Ward {w}</option>)}</select></label></div></div>
      <div className="table-scroll"><table><thead><tr><th>RESIDENT</th><th>CITIZEN ID</th><th>CONTACT</th><th>WARD</th><th>REGISTERED</th><th aria-label="Actions" /></tr></thead><tbody>
        {filtered.map((c) => <tr key={c.id}><td><div className="table-person"><div className="table-avatar">{c.fullName.split(' ').map((part) => part[0]).slice(0, 2).join('')}</div><span><strong>{c.fullName}</strong>{c.sample && <i className="demo-tag">DEMO</i>}<small>{c.gender || 'Not specified'}</small></span></div></td><td><span className="mono-id">{c.id}</span></td><td><div className="contact-lines"><span><Phone size={12} />{c.phoneNumber}</span><span><Mail size={12} />{c.email}</span></div></td><td><span className="ward-pill">Ward {c.wardNumber}</span></td><td>{c.createdAt ? new Date(c.createdAt).toLocaleDateString() : '—'}</td><td><div className="row-actions"><button className="icon-button" title="Edit citizen" onClick={() => onEdit(c)}><Pencil size={15} /></button><button className="icon-button danger-hover" title="Delete citizen" onClick={() => onDelete(c)}><Trash2 size={15} /></button></div></td></tr>)}
        {!filtered.length && <tr><td className="empty-table" colSpan="6"><UsersRound size={24} /><strong>No residents found</strong><span>Try changing your search or ward filter.</span></td></tr>}
      </tbody></table></div><div className="table-footer"><span>Showing <strong>{filtered.length}</strong> of <strong>{citizens.length}</strong> residents</span><span className="sample-legend"><i /> Demo records are clearly identified</span></div>
    </section>
  </div>
}
